package net.suppressio.lcdtray;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A module's module.conf: an INI file with a [Module] section (Name, Exec)
 * and one [Setting KEY] section per setting LCDtray shows (Label, Type,
 * Default). A module is a separate LCDproc client: LCDtray only runs it as a
 * user service and edits its settings file.
 */
final class ModuleManifest {

    static final String FILE_NAME = "module.conf";

    /** Becomes part of a unit name and a file name, so no spaces or slashes. */
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]*");
    /** Setting keys are written as KEY=value lines: plain names only. */
    static final Pattern KEY = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    static final Pattern SECTION = Pattern.compile("^\\s*\\[([^\\]]+)\\]\\s*$");
    static final Pattern KEY_VALUE = Pattern.compile("^\\s*([A-Za-z0-9_]+)\\s*=(.*)$");
    private static final String SETTING_PREFIX = "Setting ";

    enum Type { STRING, BOOL, INT }

    static final class Setting {
        final String key;
        String label;
        Type type = Type.STRING;
        String defaultValue = "";

        Setting(String key) {
            this.key = key;
            this.label = key;
        }
    }

    final String id;
    final Path dir;
    final String name;
    final String exec;
    final List<Setting> settings;

    private ModuleManifest(String id, Path dir, String name, String exec, List<Setting> settings) {
        this.id = id;
        this.dir = dir;
        this.name = name;
        this.exec = exec;
        this.settings = Collections.unmodifiableList(settings);
    }

    /**
     * Parses module.conf. The id is the module's folder name. Throws
     * IllegalArgumentException when the id or a setting key is not usable, or
     * when Exec is missing. Package-private: pure logic, tested directly.
     */
    static ModuleManifest parse(String id, Path dir, List<String> lines) {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("invalid module id: '" + id + "'");
        }
        String name = null;
        String exec = null;
        List<Setting> settings = new ArrayList<>();
        Setting current = null;
        boolean inModule = false;
        for (String line : lines) {
            Matcher sm = SECTION.matcher(line);
            if (sm.matches()) {
                String section = sm.group(1).trim();
                inModule = section.equals("Module");
                current = null;
                if (section.startsWith(SETTING_PREFIX)) {
                    String key = section.substring(SETTING_PREFIX.length()).trim();
                    if (!KEY.matcher(key).matches()) {
                        throw new IllegalArgumentException("invalid setting key: '" + key + "'");
                    }
                    current = new Setting(key);
                    settings.add(current);
                }
                continue;
            }
            Matcher km = KEY_VALUE.matcher(line);
            if (!km.matches()) {
                continue;
            }
            String key = km.group(1);
            String value = km.group(2).trim();
            if (inModule) {
                if (key.equals("Name")) {
                    name = value;
                } else if (key.equals("Exec")) {
                    exec = value;
                }
            } else if (current != null) {
                if (key.equals("Label")) {
                    current.label = value;
                } else if (key.equals("Type")) {
                    current.type = parseType(value);
                } else if (key.equals("Default")) {
                    current.defaultValue = value;
                }
            }
        }
        if (exec == null || exec.isEmpty()) {
            throw new IllegalArgumentException("module '" + id + "' has no Exec in [Module]");
        }
        return new ModuleManifest(id, dir, name == null || name.isEmpty() ? id : name, exec, settings);
    }

    /** Unknown types fall back to string: the value is still kept as text. */
    private static Type parseType(String value) {
        try {
            return Type.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Type.STRING;
        }
    }
}
