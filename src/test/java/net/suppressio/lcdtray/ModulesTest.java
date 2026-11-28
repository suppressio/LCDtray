package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModulesTest {

    @TempDir
    Path tmp;

    private Path module(Path root, String id, String name) throws IOException {
        Path dir = root.resolve(id);
        Files.createDirectories(dir);
        Files.write(dir.resolve("module.conf"),
                ("[Module]\nName=" + name + "\nExec=./run\n").getBytes(StandardCharsets.UTF_8));
        return dir;
    }

    @Test
    void discover_userModuleWinsOverSystemModuleWithSameId() throws IOException {
        Path user = tmp.resolve("user");
        Path system = tmp.resolve("system");
        Path userClock = module(user, "clock", "User clock");
        module(system, "clock", "System clock");
        module(system, "weather", "Weather");

        List<ModuleManifest> found = Modules.discover(Arrays.asList(user, system));

        assertEquals(2, found.size());
        assertEquals("User clock", found.get(0).name);
        assertEquals(userClock, found.get(0).dir);
        assertEquals("Weather", found.get(1).name);
    }

    @Test
    void discover_sortsByNameAndSkipsMissingRootsInvalidManifestsAndPlainFolders() throws IOException {
        Path root = tmp.resolve("root");
        module(root, "b", "Beta");
        module(root, "a", "Alpha");
        Files.createDirectories(root.resolve("empty"));
        Path broken = Files.createDirectories(root.resolve("broken"));
        Files.write(broken.resolve("module.conf"), "[Module]\nName=No exec\n".getBytes(StandardCharsets.UTF_8));
        Files.write(root.resolve("stray-file"), new byte[0]);

        List<ModuleManifest> found = Modules.discover(Arrays.asList(tmp.resolve("missing"), root));

        assertEquals(2, found.size());
        assertEquals("Alpha", found.get(0).name);
        assertEquals("Beta", found.get(1).name);
    }

    @Test
    void roots_followXdgBaseDirectorySpec() {
        Map<String, String> env = new HashMap<>();
        env.put("XDG_DATA_HOME", "/xdg/data");
        env.put("XDG_DATA_DIRS", "/opt/share:/usr/share");

        assertEquals(Arrays.asList(
                        Paths.get("/xdg/data/lcdtray/modules"),
                        Paths.get("/opt/share/lcdtray/modules"),
                        Paths.get("/usr/share/lcdtray/modules")),
                Modules.roots(env, "/home/u"));
    }

    @Test
    void roots_defaultsWhenXdgVariablesAreUnsetOrEmpty() {
        Map<String, String> env = new HashMap<>();
        env.put("XDG_DATA_HOME", "");

        assertEquals(Arrays.asList(
                        Paths.get("/home/u/.local/share/lcdtray/modules"),
                        Paths.get("/usr/local/share/lcdtray/modules"),
                        Paths.get("/usr/share/lcdtray/modules")),
                Modules.roots(env, "/home/u"));
    }

    @Test
    void configFile_isPerModuleUnderXdgConfigHome() {
        Map<String, String> env = new HashMap<>();
        assertEquals(Paths.get("/home/u/.config/lcdtray/modules/clock.conf"),
                Modules.configFile(env, "/home/u", "clock"));

        env.put("XDG_CONFIG_HOME", "/xdg/config");
        assertEquals(Paths.get("/xdg/config/lcdtray/modules/clock.conf"),
                Modules.configFile(env, "/home/u", "clock"));
    }
}
