package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutostartManagerTest {

    @Test
    void buildDesktopEntry_includesRequiredXdgFieldsAndExecLine() {
        String entry = AutostartManager.buildDesktopEntry("java -jar /opt/lcdtray/lcdtray.jar", "/home/u/lcdtray.png");

        assertTrue(entry.startsWith("[Desktop Entry]\n"));
        assertTrue(entry.contains("Type=Application\n"));
        assertTrue(entry.contains("Name=LCDtray\n"));
        assertTrue(entry.contains("Exec=java -jar /opt/lcdtray/lcdtray.jar\n"));
        assertTrue(entry.contains("Icon=/home/u/lcdtray.png\n"));
        assertTrue(entry.contains("X-GNOME-Autostart-enabled=true\n"));
    }

    @Test
    void desktopFile_isLcdtrayInXdgAutostartDir() {
        assertEquals("lcdtray.desktop", AutostartManager.DESKTOP_FILE.getFileName().toString());
        assertTrue(AutostartManager.DESKTOP_FILE.getParent().endsWith(".config/autostart"));
    }
}
