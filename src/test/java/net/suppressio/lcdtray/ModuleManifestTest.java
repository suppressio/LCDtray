package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModuleManifestTest {

    private static final Path DIR = Paths.get("/home/u/.local/share/lcdtray/modules/clock");

    @Test
    void parse_readsNameExecAndSettingsInOrder() {
        List<String> lines = Arrays.asList(
                "# a comment",
                "[Module]",
                "Name = Clock",
                "Exec=./clock --big",
                "",
                "[Setting FORMAT]",
                "Label=Time format",
                "Type=string",
                "Default=%H:%M",
                "",
                "[Setting SECONDS]",
                "Label=Show seconds",
                "Type=bool",
                "Default=true");

        ModuleManifest m = ModuleManifest.parse("clock", DIR, lines);

        assertEquals("clock", m.id);
        assertEquals(DIR, m.dir);
        assertEquals("Clock", m.name);
        assertEquals("./clock --big", m.exec);
        assertEquals(2, m.settings.size());
        ModuleManifest.Setting format = m.settings.get(0);
        assertEquals("FORMAT", format.key);
        assertEquals("Time format", format.label);
        assertEquals(ModuleManifest.Type.STRING, format.type);
        assertEquals("%H:%M", format.defaultValue);
        assertEquals(ModuleManifest.Type.BOOL, m.settings.get(1).type);
    }

    @Test
    void parse_fillsMissingNameLabelTypeAndDefault() {
        List<String> lines = Arrays.asList(
                "[Module]",
                "Exec=/usr/bin/true",
                "[Setting PORT]",
                "Type=nonsense");

        ModuleManifest m = ModuleManifest.parse("clock", DIR, lines);

        assertEquals("clock", m.name);
        ModuleManifest.Setting port = m.settings.get(0);
        assertEquals("PORT", port.label);
        assertEquals(ModuleManifest.Type.STRING, port.type);
        assertEquals("", port.defaultValue);
    }

    @Test
    void parse_intType() {
        List<String> lines = Arrays.asList("[Module]", "Exec=x", "[Setting N]", "Type=int");

        assertEquals(ModuleManifest.Type.INT, ModuleManifest.parse("m", DIR, lines).settings.get(0).type);
    }

    @Test
    void parse_rejectsMissingExec() {
        List<String> lines = Arrays.asList("[Module]", "Name=Clock");

        assertThrows(IllegalArgumentException.class, () -> ModuleManifest.parse("clock", DIR, lines));
    }

    @Test
    void parse_rejectsIdThatIsNotAValidUnitNamePart() {
        List<String> lines = Arrays.asList("[Module]", "Exec=x");

        assertThrows(IllegalArgumentException.class, () -> ModuleManifest.parse("my clock", DIR, lines));
        assertThrows(IllegalArgumentException.class, () -> ModuleManifest.parse("-clock", DIR, lines));
        assertThrows(IllegalArgumentException.class, () -> ModuleManifest.parse("", DIR, lines));
    }

    @Test
    void parse_rejectsSettingKeyThatIsNotAPlainName() {
        List<String> lines = Arrays.asList("[Module]", "Exec=x", "[Setting my key]");

        assertThrows(IllegalArgumentException.class, () -> ModuleManifest.parse("clock", DIR, lines));
    }

    @Test
    void parse_ignoresSettingKeysOutsideKnownSections() {
        List<String> lines = Arrays.asList("Exec=wrong", "[Other]", "Exec=wrong", "[Module]", "Exec=right");

        assertEquals("right", ModuleManifest.parse("clock", DIR, lines).exec);
    }
}
