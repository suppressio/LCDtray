package net.suppressio.lcdtray;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * LCDtray's own preferences, in $XDG_CONFIG_HOME/lcdtray/lcdtray.properties:
 * what the GUI remembers between runs. Not the LCDd or lcdproc configuration.
 */
final class AppSettings {

    /** Whether the "lcdproc client" tab is enabled (Status → Active modules). */
    static final String LCDPROC_TAB = "tab.lcdproc.enabled";
    /** Whether the "Custom Client" tab is enabled (Status → Active modules). */
    static final String CUSTOM_TAB = "tab.custom.enabled";

    private AppSettings() {
    }

    static Path file() {
        return Xdg.lcdtrayConfigDir().resolve("lcdtray.properties");
    }

    static boolean get(String key, boolean defaultValue) {
        return get(file(), key, defaultValue);
    }

    static void set(String key, boolean value) throws IOException {
        set(file(), key, value);
    }

    /** The saved value, or defaultValue when the file, the key or a true/false value is missing. */
    static boolean get(Path file, String key, boolean defaultValue) {
        String value = load(file).getProperty(key, "").trim();
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        return defaultValue;
    }

    static void set(Path file, String key, boolean value) throws IOException {
        Properties props = load(file);
        props.setProperty(key, String.valueOf(value));
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(tmp)) {
                props.store(out, "LCDtray preferences");
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static Properties load(Path file) {
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                System.err.println("LCDtray: cannot read " + file + ": " + e.getMessage());
            }
        }
        return props;
    }
}
