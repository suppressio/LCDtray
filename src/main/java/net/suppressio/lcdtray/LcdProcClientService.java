package net.suppressio.lcdtray;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Runs the "lcdproc" client (the sysinfo client that draws CPU/Memory/etc.
 * screens on the LCD) as a systemd user service, so it starts at login on its
 * own, survives this GUI being closed, and any LCDtray window controls the
 * same process. No root needed: everything goes through "systemctl --user".
 */
public class LcdProcClientService {

    public static final String UNIT = "lcdtray-client.service";
    static final String BIN = "/usr/bin/lcdproc";
    private static final String USER = System.getProperty("user.name");
    static final Path UNIT_FILE =
            Paths.get(System.getProperty("user.home"), ".config", "systemd", "user", UNIT);

    /**
     * ACTIVE: our unit runs lcdproc. WAITING: our unit is retrying (LCDd not up
     * yet) or stopping. STRAY: an lcdproc of this user runs outside the unit.
     * STOPPED: none.
     */
    public enum State {
        ACTIVE, WAITING, STRAY, STOPPED;

        /** The unit owns the client: Stop applies, Start would do nothing. */
        public boolean controlledByUnit() {
            return this == ACTIVE || this == WAITING;
        }
    }

    /**
     * The unit file content. lcdproc exits with 1 when LCDd is not up yet
     * (e.g. right after boot), so it is restarted every few seconds without a
     * start limit instead of giving up.
     */
    static String buildUnit(String bin) {
        return "[Unit]\n"
                + "Description=lcdproc client (LCDtray)\n"
                + "StartLimitIntervalSec=0\n"
                + "\n"
                + "[Service]\n"
                + "ExecStart=" + bin + " -f\n"
                + "Restart=always\n"
                + "RestartSec=5\n"
                + "\n"
                + "[Install]\n"
                + "WantedBy=default.target\n";
    }

    /** Maps the unit's ActiveState and whether any lcdproc of this user runs. */
    static State state(String unitActiveState, boolean lcdprocRunning) {
        switch (unitActiveState) {
            case "active":
            case "reloading":
                return State.ACTIVE;
            case "activating":
            case "deactivating":
                return State.WAITING;
            default:
                return lcdprocRunning ? State.STRAY : State.STOPPED;
        }
    }

    public static State queryState() {
        String activeState = runCapture("systemctl", "--user", "show", "-p", "ActiveState", "--value", UNIT).trim();
        return state(activeState, runQuiet("pgrep", "-x", "-u", USER, "lcdproc") == 0);
    }

    public static boolean isEnabled() {
        return runQuiet("systemctl", "--user", "is-enabled", "--quiet", UNIT) == 0;
    }

    /**
     * Starts the client through the unit. An lcdproc already running outside
     * the unit (started by hand, or orphaned by an old LCDtray) is stopped
     * first, so the LCD never gets two clients and this window takes control.
     */
    public static void start() throws IOException, InterruptedException {
        ensureInstalled();
        if (!queryState().controlledByUnit()) {
            runQuiet("pkill", "-x", "-u", USER, "lcdproc");
        }
        systemctl("start");
    }

    public static void stop() throws IOException, InterruptedException {
        systemctl("stop");
    }

    public static void restart() throws IOException, InterruptedException {
        ensureInstalled();
        systemctl("restart");
    }

    /** Starts the client at every login (enable) or not (disable). */
    public static void setEnabled(boolean enabled) throws IOException, InterruptedException {
        ensureInstalled();
        systemctl(enabled ? "enable" : "disable");
    }

    /** Writes the unit file when missing or different, then reloads the user manager. */
    static void ensureInstalled() throws IOException, InterruptedException {
        String content = buildUnit(BIN);
        if (Files.exists(UNIT_FILE)
                && new String(Files.readAllBytes(UNIT_FILE), StandardCharsets.UTF_8).equals(content)) {
            return;
        }
        Files.createDirectories(UNIT_FILE.getParent());
        Files.write(UNIT_FILE, content.getBytes(StandardCharsets.UTF_8));
        try {
            systemctlNoUnit("daemon-reload");
        } catch (IOException | InterruptedException e) {
            // Remove it so the next call writes it again and retries the reload.
            Files.deleteIfExists(UNIT_FILE);
            throw e;
        }
    }

    private static void systemctl(String action) throws IOException, InterruptedException {
        int code = run("systemctl", "--user", action, UNIT);
        if (code != 0) {
            throw new IOException(Messages.get("service.error.exitCode", action, UNIT, code));
        }
    }

    private static void systemctlNoUnit(String action) throws IOException, InterruptedException {
        int code = run("systemctl", "--user", action);
        if (code != 0) {
            throw new IOException(Messages.get("service.error.exitCode", action, "--user", code));
        }
    }

    private static int run(String... cmd) throws IOException, InterruptedException {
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

    private static String runCapture(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(10, TimeUnit.SECONDS);
            return out;
        } catch (Exception e) {
            return "";
        }
    }

    private static int runQuiet(String... cmd) {
        try {
            return run(cmd);
        } catch (Exception e) {
            return -1;
        }
    }
}
