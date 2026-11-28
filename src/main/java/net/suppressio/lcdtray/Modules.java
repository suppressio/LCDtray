package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the installed modules. Folders follow the XDG Base Directory
 * Specification: the user's $XDG_DATA_HOME/lcdtray/modules/&lt;id&gt;/ first,
 * then each $XDG_DATA_DIRS entry (where a .deb installs them). With the same
 * id the first one found wins, so a user copy overrides an installed module.
 */
final class Modules {

    private static final String SUBDIR = "lcdtray/modules";

    private Modules() {
    }

    static List<ModuleManifest> discover() {
        return discover(roots(System.getenv(), System.getProperty("user.home")));
    }

    static ModuleService service(ModuleManifest manifest) {
        return new ModuleService(manifest, configFile(System.getenv(), System.getProperty("user.home"), manifest.id));
    }

    /**
     * Reads every &lt;root&gt;/&lt;id&gt;/module.conf, roots in precedence order.
     * Missing roots, folders without module.conf and invalid manifests are
     * skipped (an invalid one is reported on stderr). Sorted by name.
     */
    static List<ModuleManifest> discover(List<Path> roots) {
        Map<String, ModuleManifest> byId = new LinkedHashMap<>();
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (DirectoryStream<Path> dirs = Files.newDirectoryStream(root, Files::isDirectory)) {
                for (Path dir : dirs) {
                    String id = dir.getFileName().toString();
                    Path manifest = dir.resolve(ModuleManifest.FILE_NAME);
                    if (byId.containsKey(id) || !Files.isRegularFile(manifest)) {
                        continue;
                    }
                    try {
                        byId.put(id, ModuleManifest.parse(id, dir,
                                Files.readAllLines(manifest, StandardCharsets.UTF_8)));
                    } catch (IOException | IllegalArgumentException e) {
                        System.err.println("LCDtray: skipping module " + dir + ": " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                System.err.println("LCDtray: cannot read modules in " + root + ": " + e.getMessage());
            }
        }
        List<ModuleManifest> modules = new ArrayList<>(byId.values());
        modules.sort(Comparator.comparing((ModuleManifest m) -> m.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(m -> m.id));
        return modules;
    }

    /** The module roots, user first. Package-private: pure logic, tested directly. */
    static List<Path> roots(Map<String, String> env, String home) {
        List<Path> roots = new ArrayList<>();
        roots.add(Paths.get(dataHome(env, home), SUBDIR));
        String dirs = env.get("XDG_DATA_DIRS");
        if (dirs == null || dirs.isEmpty()) {
            dirs = "/usr/local/share:/usr/share";
        }
        for (String dir : dirs.split(":")) {
            if (!dir.isEmpty()) {
                roots.add(Paths.get(dir, SUBDIR));
            }
        }
        return roots;
    }

    /** $XDG_CONFIG_HOME/lcdtray/modules/&lt;id&gt;.conf, the module's own settings file. */
    static Path configFile(Map<String, String> env, String home, String id) {
        String config = env.get("XDG_CONFIG_HOME");
        if (config == null || config.isEmpty()) {
            config = Paths.get(home, ".config").toString();
        }
        return Paths.get(config, SUBDIR, id + ".conf");
    }

    private static String dataHome(Map<String, String> env, String home) {
        String data = env.get("XDG_DATA_HOME");
        return data == null || data.isEmpty() ? Paths.get(home, ".local", "share").toString() : data;
    }
}
