package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppSettingsTest {

    @TempDir
    Path tmp;

    @Test
    void get_returnsTheDefaultWhenTheFileOrKeyIsMissing() {
        Path file = tmp.resolve("lcdtray/lcdtray.properties");

        assertTrue(AppSettings.get(file, AppSettings.LCDPROC_TAB, true));
        assertFalse(AppSettings.get(file, AppSettings.CUSTOM_TAB, false));
    }

    @Test
    void set_isReadBackAndKeepsTheOtherKeys() throws IOException {
        Path file = tmp.resolve("lcdtray/lcdtray.properties");

        AppSettings.set(file, AppSettings.CUSTOM_TAB, true);
        AppSettings.set(file, AppSettings.LCDPROC_TAB, false);

        assertTrue(AppSettings.get(file, AppSettings.CUSTOM_TAB, false));
        assertFalse(AppSettings.get(file, AppSettings.LCDPROC_TAB, true));
    }

    @Test
    void get_returnsTheDefaultForAnUnreadableValue() throws IOException {
        Path file = tmp.resolve("lcdtray.properties");
        Files.write(file, (AppSettings.CUSTOM_TAB + "=maybe\n").getBytes(StandardCharsets.UTF_8));

        assertTrue(AppSettings.get(file, AppSettings.CUSTOM_TAB, true));
    }
}
