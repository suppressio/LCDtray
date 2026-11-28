package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleSettingsDialogTest {

    private static final ModuleManifest MANIFEST = ModuleManifest.parse("m", Paths.get("/m"), Arrays.asList(
            "[Module]", "Exec=x",
            "[Setting PORT]", "Label=Port", "Type=int",
            "[Setting NAME]", "Type=string",
            "[Setting ON]", "Type=bool"));

    @Test
    void invalidLabels_listsIntSettingsThatAreNotWholeNumbers() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("PORT", "80a");
        values.put("NAME", "anything");
        values.put("ON", "true");

        assertEquals(Collections.singletonList("Port"), ModuleSettingsDialog.invalidLabels(MANIFEST, values));
    }

    @Test
    void invalidLabels_acceptsNegativeAndSpacedInts() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("PORT", " -3 ");

        assertTrue(ModuleSettingsDialog.invalidLabels(MANIFEST, values).isEmpty());
    }

    @Test
    void isTrue_readsBoolSettingsLeniently() {
        assertTrue(ModuleSettingsDialog.isTrue("true"));
        assertTrue(ModuleSettingsDialog.isTrue(" TRUE "));
        assertFalse(ModuleSettingsDialog.isTrue("yes"));
        assertFalse(ModuleSettingsDialog.isTrue(""));
    }
}
