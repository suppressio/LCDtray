package net.suppressio.lcdtray;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Runs one module as the systemd user service lcdtray-module-&lt;id&gt;.service,
 * with the same restart rules as the lcdproc client: a module is an LCDproc
 * client too, and LCDd may not be up yet at login.
 */
final class ModuleService {

    static final String CONFIG_ENV = "LCDTRAY_MODULE_CONFIG";

    final ModuleManifest manifest;
    final Path configFile;
    private final UserUnit unit;

    ModuleService(ModuleManifest manifest, Path configFile) {
        this.manifest = manifest;
        this.configFile = configFile;
        this.unit = new UserUnit(unitName(manifest.id));
    }

    static String unitName(String id) {
        return "lcdtray-module-" + id + ".service";
    }

    /**
     * The unit file content. Exec's first word, when it starts with ./ or
     * ../, is resolved against the module folder; any other command is left
     * to systemd (absolute path, or a name it looks up). The module runs in
     * its folder and finds its settings file in LCDTRAY_MODULE_CONFIG.
     * Package-private: pure logic, tested directly.
     */
    static String buildUnit(ModuleManifest manifest, Path configFile) {
        return "[Unit]\n"
                + "Description=LCDtray module: " + escapeSpecifiers(manifest.name) + "\n"
                + "StartLimitIntervalSec=0\n"
                + "\n"
                + "[Service]\n"
                + "ExecStart=" + escapeSpecifiers(execStart(manifest)) + "\n"
                + "WorkingDirectory=" + escapeSpecifiers(manifest.dir.toString()) + "\n"
                + "Environment=" + quote(escapeSpecifiers(CONFIG_ENV + "=" + configFile)) + "\n"
                + "Restart=always\n"
                + "RestartSec=5\n"
                + "\n"
                + "[Install]\n"
                + "WantedBy=default.target\n";
    }

    private static String execStart(ModuleManifest manifest) {
        String exec = manifest.exec;
        int space = indexOfWhitespace(exec);
        String command = space < 0 ? exec : exec.substring(0, space);
        String args = space < 0 ? "" : exec.substring(space);
        if (!command.startsWith("./") && !command.startsWith("../")) {
            return exec;
        }
        String path = manifest.dir.resolve(command).normalize().toString();
        return (path.matches(".*[\\s\"\\\\].*") ? quote(path) : path) + args;
    }

    private static int indexOfWhitespace(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isWhitespace(s.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    /** systemd expands %x specifiers in these settings: a literal % is %%. */
    private static String escapeSpecifiers(String s) {
        return s.replace("%", "%%");
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /** ACTIVE, WAITING (retrying until LCDd is up, or stopping) or STOPPED. */
    LcdProcClientService.State queryState() {
        return LcdProcClientService.state(unit.activeState(), false);
    }

    boolean isEnabled() {
        return unit.isEnabled();
    }

    void start() throws IOException, InterruptedException {
        ensureInstalled();
        unit.start();
    }

    void stop() throws IOException, InterruptedException {
        unit.stop();
    }

    void restart() throws IOException, InterruptedException {
        ensureInstalled();
        unit.restart();
    }

    /** Starts the module at every login (enable) or not (disable). */
    void setEnabled(boolean enabled) throws IOException, InterruptedException {
        ensureInstalled();
        unit.setEnabled(enabled);
    }

    Map<String, String> readSettings() throws IOException {
        return ModuleConfigFile.read(manifest, configFile);
    }

    /** Writes the declared settings; the caller restarts the module to apply them. */
    void writeSettings(Map<String, String> values) throws IOException {
        ModuleConfigFile.write(manifest, configFile, values);
    }

    /**
     * Writes the unit, and the settings file with the defaults of any declared
     * key it lacks, so a module always finds every setting it declares.
     */
    private void ensureInstalled() throws IOException, InterruptedException {
        ModuleConfigFile.ensureDefaults(manifest, configFile);
        unit.install(buildUnit(manifest, configFile));
    }
}
