package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModuleConfigFileTest {

    private static final ModuleManifest MANIFEST = ModuleManifest.parse("clock", Paths.get("/m/clock"), Arrays.asList(
            "[Module]", "Exec=./clock",
            "[Setting FORMAT]", "Default=%H:%M",
            "[Setting SECONDS]", "Type=bool", "Default=false"));

    @Test
    void parseValues_readsDeclaredKeysFromSettingsSectionAndFallsBackToDefaults() {
        List<String> lines = Arrays.asList(
                "FORMAT=outside a section is ignored",
                "[Settings]",
                "FORMAT = %H:%M:%S",
                "OTHER=not declared",
                "[Cities]",
                "SECONDS=true");

        Map<String, String> values = ModuleConfigFile.parseValues(MANIFEST, lines);

        assertEquals(2, values.size());
        assertEquals("%H:%M:%S", values.get("FORMAT"));
        assertEquals("false", values.get("SECONDS"));
    }

    @Test
    void applyValues_rewritesDeclaredKeysOnlyAndKeepsTheRestOfTheFile() {
        List<String> lines = Arrays.asList(
                "# my notes",
                "[Settings]",
                "FORMAT=%H",
                "OTHER=kept",
                "",
                "[Cities]",
                "FORMAT=kept too",
                "Rome");
        Map<String, String> values = new LinkedHashMap<>();
        values.put("FORMAT", "%H:%M");
        values.put("SECONDS", "true");
        values.put("UNDECLARED", "dropped");

        assertEquals(Arrays.asList(
                "# my notes",
                "[Settings]",
                "SECONDS=true",
                "FORMAT=%H:%M",
                "OTHER=kept",
                "",
                "[Cities]",
                "FORMAT=kept too",
                "Rome"), ModuleConfigFile.applyValues(MANIFEST, lines, values));
    }

    @Test
    void applyValues_addsSettingsSectionToANewFile() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("FORMAT", "%H:%M");
        values.put("SECONDS", "false");

        assertEquals(Arrays.asList("[Settings]", "FORMAT=%H:%M", "SECONDS=false"),
                ModuleConfigFile.applyValues(MANIFEST, Collections.emptyList(), values));
    }

    @Test
    void applyValues_rejectsValuesThatWouldBreakTheFile() {
        Map<String, String> values = Collections.singletonMap("FORMAT", "a\nSECONDS=true");

        assertThrows(IllegalArgumentException.class,
                () -> ModuleConfigFile.applyValues(MANIFEST, Collections.emptyList(), values));
    }

    @Test
    void withDefaults_fillsOnlyKeysMissingFromTheFile() {
        List<String> lines = Arrays.asList("[Settings]", "FORMAT=%S");

        assertEquals(Arrays.asList("[Settings]", "SECONDS=false", "FORMAT=%S"),
                ModuleConfigFile.withDefaults(MANIFEST, lines));
    }
}
