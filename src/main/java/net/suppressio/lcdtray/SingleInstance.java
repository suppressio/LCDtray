package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;

import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;

/**
 * Keeps LCDtray to one instance per user. The first launch holds a file lock;
 * a later launch (autostart and KDE session restore both start one at login,
 * or the user opens it again) finds the lock taken, touches a "show" file and
 * exits, and the first instance brings its window to the front.
 * Plain file APIs only, so it works on Java 8+ (no Unix domain sockets).
 */
final class SingleInstance implements AutoCloseable {

    private static final String LOCK = "lock";
    private static final String SHOW = "show";

    private final FileChannel channel;
    private final FileLock lock;
    private final Path dir;
    private WatchService watcher;

    private SingleInstance(Path dir, FileChannel channel, FileLock lock) {
        this.dir = dir;
        this.channel = channel;
        this.lock = lock;
    }

    /** $XDG_RUNTIME_DIR/lcdtray (per user, cleared at logout), else ~/.cache/lcdtray. */
    static Path defaultDir() {
        String runtime = System.getenv("XDG_RUNTIME_DIR");
        Path base = runtime != null && !runtime.isEmpty()
                ? Paths.get(runtime)
                : Paths.get(System.getProperty("user.home"), ".cache");
        return base.resolve("lcdtray");
    }

    /** The lock if this is the first instance, null if another one holds it. */
    static SingleInstance tryAcquire(Path dir) throws IOException {
        Files.createDirectories(dir);
        FileChannel channel = FileChannel.open(dir.resolve(LOCK),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock lock;
        try {
            lock = channel.tryLock();
        } catch (OverlappingFileLockException e) {
            lock = null; // held by this same JVM
        } catch (IOException e) {
            channel.close();
            throw e;
        }
        if (lock == null) {
            channel.close();
            return null;
        }
        return new SingleInstance(dir, channel, lock);
    }

    /**
     * Asks the running instance to show its window. Rewrites the file instead
     * of deleting and recreating it, so two launches at once cannot fail.
     */
    static void requestShow(Path dir) throws IOException {
        Files.write(dir.resolve(SHOW),
                Long.toString(System.nanoTime()).getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
    }

    /** Runs the callback (on a background thread) for each show request. */
    void onShowRequest(Runnable callback) throws IOException {
        watcher = dir.getFileSystem().newWatchService();
        dir.register(watcher, ENTRY_CREATE, ENTRY_MODIFY);
        Thread t = new Thread(() -> {
            try {
                while (true) {
                    WatchKey key = watcher.take();
                    for (WatchEvent<?> event : key.pollEvents()) {
                        if (SHOW.equals(String.valueOf(event.context()))) {
                            callback.run();
                        }
                    }
                    key.reset();
                }
            } catch (InterruptedException | ClosedWatchServiceException e) {
                // closing
            }
        }, "lcdtray-single-instance");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void close() throws IOException {
        if (watcher != null) {
            watcher.close();
        }
        lock.release();
        channel.close();
    }
}
