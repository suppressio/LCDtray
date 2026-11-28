package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.file.Path;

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
    static final Path UNIT_FILE = UserUnit.DIR.resolve(UNIT);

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

    private static final UserUnit SERVICE = new UserUnit(UNIT);

    public static State queryState() {
        return state(SERVICE.activeState(), UserUnit.runQuiet("pgrep", "-x", "-u", USER, "lcdproc") == 0);
    }

    public static boolean isEnabled() {
        return SERVICE.isEnabled();
    }

    /**
     * Starts the client through the unit. An lcdproc already running outside
     * the unit (started by hand, or orphaned by an old LCDtray) is stopped
     * first, so the LCD never gets two clients and this window takes control.
     */
    public static void start() throws IOException, InterruptedException {
        ensureInstalled();
        if (!queryState().controlledByUnit()) {
            UserUnit.runQuiet("pkill", "-x", "-u", USER, "lcdproc");
        }
        SERVICE.start();
    }

    public static void stop() throws IOException, InterruptedException {
        SERVICE.stop();
    }

    public static void restart() throws IOException, InterruptedException {
        ensureInstalled();
        SERVICE.restart();
    }

    /** Starts the client at every login (enable) or not (disable). */
    public static void setEnabled(boolean enabled) throws IOException, InterruptedException {
        ensureInstalled();
        SERVICE.setEnabled(enabled);
    }

    static void ensureInstalled() throws IOException, InterruptedException {
        SERVICE.install(buildUnit(BIN));
    }
}
