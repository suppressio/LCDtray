package net.suppressio.lcdtray;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** XDG Base Directory Specification paths, with the spec's defaults. */
final class Xdg {

    private Xdg() {
    }

    static Path configHome(Map<String, String> env, String home) {
        return orDefault(env.get("XDG_CONFIG_HOME"), Paths.get(home, ".config"));
    }

    static Path dataHome(Map<String, String> env, String home) {
        return orDefault(env.get("XDG_DATA_HOME"), Paths.get(home, ".local", "share"));
    }

    static List<Path> dataDirs(Map<String, String> env) {
        String dirs = env.get("XDG_DATA_DIRS");
        if (dirs == null || dirs.isEmpty()) {
            dirs = "/usr/local/share:/usr/share";
        }
        List<Path> result = new ArrayList<>();
        for (String dir : dirs.split(":")) {
            if (!dir.isEmpty()) {
                result.add(Paths.get(dir));
            }
        }
        return result;
    }

    /** $XDG_CONFIG_HOME/lcdtray for the running user. */
    static Path lcdtrayConfigDir() {
        return configHome(System.getenv(), System.getProperty("user.home")).resolve("lcdtray");
    }

    private static Path orDefault(String value, Path fallback) {
        return value == null || value.isEmpty() ? fallback : Paths.get(value);
    }
}
