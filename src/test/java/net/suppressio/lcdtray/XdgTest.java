package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XdgTest {

    @Test
    void defaultsWhenUnsetOrEmpty() {
        Map<String, String> env = new HashMap<>();
        env.put("XDG_CONFIG_HOME", "");

        assertEquals(Paths.get("/home/u/.config"), Xdg.configHome(env, "/home/u"));
        assertEquals(Paths.get("/home/u/.local/share"), Xdg.dataHome(env, "/home/u"));
        assertEquals(Arrays.asList(Paths.get("/usr/local/share"), Paths.get("/usr/share")), Xdg.dataDirs(env));
    }

    @Test
    void followsTheVariables() {
        Map<String, String> env = new HashMap<>();
        env.put("XDG_CONFIG_HOME", "/c");
        env.put("XDG_DATA_HOME", "/d");
        env.put("XDG_DATA_DIRS", "/a::/b");

        assertEquals(Paths.get("/c"), Xdg.configHome(env, "/home/u"));
        assertEquals(Paths.get("/d"), Xdg.dataHome(env, "/home/u"));
        assertEquals(Arrays.asList(Paths.get("/a"), Paths.get("/b")), Xdg.dataDirs(env));
    }
}
