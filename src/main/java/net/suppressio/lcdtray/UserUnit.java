package net.suppressio.lcdtray;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * A systemd user unit that LCDtray writes to ~/.config/systemd/user and
 * controls with "systemctl --user", without root. Used by the lcdproc client
 * service and by every module service.
 */
final class UserUnit {

    static final Path DIR = Paths.get(System.getProperty("user.home"), ".config", "systemd", "user");

    final String name;
    final Path file;

    UserUnit(String name) {
        this.name = name;
        this.file = DIR.resolve(name);
    }

    /** The unit's ActiveState ("active", "activating", "inactive", ...), "" if unknown. */
    String activeState() {
        return runCapture("systemctl", "--user", "show", "-p", "ActiveState", "--value", name).trim();
    }

    boolean isEnabled() {
        return runQuiet("systemctl", "--user", "is-enabled", "--quiet", name) == 0;
    }

    /** Writes the unit file when missing or different, then reloads the user manager. */
    void install(String content) throws IOException, InterruptedException {
        if (Files.exists(file)
                && new String(Files.readAllBytes(file), StandardCharsets.UTF_8).equals(content)) {
            return;
        }
        Files.createDirectories(file.getParent());
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        try {
            check("daemon-reload", run("systemctl", "--user", "daemon-reload"), "--user");
        } catch (IOException | InterruptedException e) {
            // Remove it so the next call writes it again and retries the reload.
            Files.deleteIfExists(file);
            throw e;
        }
    }

    void start() throws IOException, InterruptedException {
        systemctl("start");
    }

    void stop() throws IOException, InterruptedException {
        systemctl("stop");
    }

    void restart() throws IOException, InterruptedException {
        systemctl("restart");
    }

    /** Starts the unit at every login (enable) or not (disable). */
    void setEnabled(boolean enabled) throws IOException, InterruptedException {
        systemctl(enabled ? "enable" : "disable");
    }

    private void systemctl(String action) throws IOException, InterruptedException {
        check(action, run("systemctl", "--user", action, name), name);
    }

    private static void check(String action, int code, String target) throws IOException {
        if (code != 0) {
            throw new IOException(Messages.get("service.error.exitCode", action, target, code));
        }
    }

    static int run(String... cmd) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        pb.redirectOutput(new File("/dev/null"));
        Process p = pb.start();
        if (!p.waitFor(30, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            return -1;
        }
        return p.exitValue();
    }

    static String runCapture(String... cmd) {
        return runCapture(10_000, cmd);
    }

    /**
     * The command's output, or "" when it fails or does not end within the
     * timeout. Output goes to a temp file, not a pipe, so a command that hangs
     * cannot block the read past the timeout.
     */
    static String runCapture(long timeoutMillis, String... cmd) {
        Path out = null;
        try {
            out = Files.createTempFile("lcdtray-", ".out");
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(out.toFile()).start();
            if (!p.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)) {
                p.destroyForcibly();
                return "";
            }
            return new String(Files.readAllBytes(out), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        } finally {
            if (out != null) {
                try {
                    Files.deleteIfExists(out);
                } catch (IOException ignored) {
                    // a leftover temp file is harmless
                }
            }
        }
    }

    static int runQuiet(String... cmd) {
        try {
            return run(cmd);
        } catch (Exception e) {
            return -1;
        }
    }
}
