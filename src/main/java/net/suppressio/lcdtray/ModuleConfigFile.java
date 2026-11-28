package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;

/**
 * A module's own settings file, ~/.config/lcdtray/modules/&lt;id&gt;.conf, in INI
 * format. LCDtray reads and writes only the keys the manifest declares, in the
 * [Settings] section; everything else in the file belongs to the module and is
 * kept as it is.
 */
final class ModuleConfigFile {

    static final String SECTION = "Settings";

    private ModuleConfigFile() {
    }

    static Map<String, String> read(ModuleManifest manifest, Path file) throws IOException {
        return parseValues(manifest, readLines(file));
    }

    static void write(ModuleManifest manifest, Path file, Map<String, String> values) throws IOException {
        writeLines(file, applyValues(manifest, readLines(file), values));
    }

    static void ensureDefaults(ModuleManifest manifest, Path file) throws IOException {
        List<String> lines = readLines(file);
        List<String> updated = withDefaults(manifest, lines);
        if (!updated.equals(lines) || !Files.exists(file)) {
            writeLines(file, updated);
        }
    }

    /**
     * Each declared key's value from [Settings], or its default when absent.
     * Package-private: pure logic, tested directly.
     */
    static Map<String, String> parseValues(ModuleManifest manifest, List<String> lines) {
        Map<String, String> values = new LinkedHashMap<>();
        for (ModuleManifest.Setting s : manifest.settings) {
            values.put(s.key, s.defaultValue);
        }
        Map<String, String> found = present(lines);
        for (String key : values.keySet()) {
            if (found.containsKey(key)) {
                values.put(key, found.get(key));
            }
        }
        return values;
    }

    /**
     * Returns the file with each declared key in values set in [Settings]:
     * existing lines rewritten in place, missing ones inserted right after the
     * section header (the section is added at the end when absent). Keys the
     * manifest does not declare are ignored. Package-private: pure logic.
     */
    static List<String> applyValues(ModuleManifest manifest, List<String> lines, Map<String, String> values) {
        Map<String, String> declared = new LinkedHashMap<>();
        for (ModuleManifest.Setting s : manifest.settings) {
            if (values.containsKey(s.key)) {
                String value = values.get(s.key);
                if (value == null || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
                    throw new IllegalArgumentException("invalid value for " + s.key);
                }
                declared.put(s.key, value);
            }
        }

        Set<String> pending = new LinkedHashSet<>(declared.keySet());
        List<String> result = new ArrayList<>(lines.size() + pending.size() + 1);
        boolean inSection = false;
        for (String line : lines) {
            Matcher sm = ModuleManifest.SECTION.matcher(line);
            if (sm.matches()) {
                inSection = SECTION.equals(sm.group(1).trim());
            } else if (inSection) {
                Matcher km = ModuleManifest.KEY_VALUE.matcher(line);
                if (km.matches() && declared.containsKey(km.group(1)) && pending.remove(km.group(1))) {
                    result.add(km.group(1) + "=" + declared.get(km.group(1)));
                    continue;
                }
            }
            result.add(line);
        }
        if (pending.isEmpty()) {
            return result;
        }

        List<String> withInserts = new ArrayList<>(result.size() + pending.size() + 1);
        boolean inserted = false;
        for (String line : result) {
            withInserts.add(line);
            Matcher sm = ModuleManifest.SECTION.matcher(line);
            if (!inserted && sm.matches() && SECTION.equals(sm.group(1).trim())) {
                for (String key : pending) {
                    withInserts.add(key + "=" + declared.get(key));
                }
                inserted = true;
            }
        }
        if (!inserted) {
            withInserts.add("[" + SECTION + "]");
            for (String key : pending) {
                withInserts.add(key + "=" + declared.get(key));
            }
        }
        return withInserts;
    }

    /** The file with the default of every declared key it lacks. Package-private: pure logic. */
    static List<String> withDefaults(ModuleManifest manifest, List<String> lines) {
        Map<String, String> found = present(lines);
        Map<String, String> missing = new LinkedHashMap<>();
        for (ModuleManifest.Setting s : manifest.settings) {
            if (!found.containsKey(s.key)) {
                missing.put(s.key, s.defaultValue);
            }
        }
        return missing.isEmpty() ? lines : applyValues(manifest, lines, missing);
    }

    /** The KEY=value pairs in [Settings], first occurrence wins. */
    private static Map<String, String> present(List<String> lines) {
        Map<String, String> found = new LinkedHashMap<>();
        boolean inSection = false;
        for (String line : lines) {
            Matcher sm = ModuleManifest.SECTION.matcher(line);
            if (sm.matches()) {
                inSection = SECTION.equals(sm.group(1).trim());
                continue;
            }
            Matcher km = ModuleManifest.KEY_VALUE.matcher(line);
            if (inSection && km.matches()) {
                found.putIfAbsent(km.group(1), km.group(2).trim());
            }
        }
        return found;
    }

    private static List<String> readLines(Path file) throws IOException {
        return Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : Collections.emptyList();
    }

    /** Writes through a temp file in the same folder, so a module never reads half a file. */
    private static void writeLines(Path file, List<String> lines) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
