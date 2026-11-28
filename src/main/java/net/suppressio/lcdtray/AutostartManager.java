package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Enables/disables launching LCDtray automatically at login, via a standard
 * XDG autostart .desktop entry in ~/.config/autostart. The Exec= line reuses
 * the command line this very process was started with, so it works whether
 * LCDtray is run as a jar, via Maven, or as an installed native launcher.
 */
public class AutostartManager {

    private static final Path AUTOSTART_DIR =
            Paths.get(System.getProperty("user.home"), ".config", "autostart");
    static final Path DESKTOP_FILE = AUTOSTART_DIR.resolve("lcdtray.desktop");

    public static boolean isEnabled() {
        return Files.exists(DESKTOP_FILE);
    }

    public static void enable() throws IOException {
        Files.createDirectories(AUTOSTART_DIR);
        AppIcons.installUserIcon(AppIcons.USER_ICON);
        Files.write(DESKTOP_FILE, buildDesktopEntry(currentCommandLine(), AppIcons.USER_ICON.toString())
                .getBytes(StandardCharsets.UTF_8));
    }

    public static void disable() throws IOException {
        Files.deleteIfExists(DESKTOP_FILE);
    }

    /**
     * Builds the .desktop entry content for the given Exec= command line and Icon= path.
     * Package-private: pure logic, exercised directly by tests.
     */
    static String buildDesktopEntry(String execLine, String iconPath) {
        return "[Desktop Entry]\n"
                + "Type=Application\n"
                + "Name=LCDtray\n"
                + "Comment=" + Messages.get("autostart.desktop.comment") + "\n"
                + "Exec=" + execLine + "\n"
                + "Icon=" + iconPath + "\n"
                + "X-GNOME-Autostart-enabled=true\n";
    }

    private static String currentCommandLine() {
        ProcessHandle.Info info = ProcessHandle.current().info();
        return info.commandLine().orElseGet(() -> {
            String cmd = info.command().orElse("java");
            String[] args = info.arguments().orElse(new String[0]);
            return args.length == 0 ? cmd : cmd + " " + String.join(" ", args);
        });
    }
}
