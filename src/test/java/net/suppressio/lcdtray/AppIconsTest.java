package net.suppressio.lcdtray;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppIconsTest {

    @Test
    void everyDeclaredIconIsOnTheClasspathAtItsSize() throws IOException {
        for (int size : AppIcons.APP_SIZES) {
            assertPng(AppIcons.appResource(size), size);
        }
        assertPng(AppIcons.trayResource(), AppIcons.TRAY_SIZE);
    }

    @Test
    void appSizesCoverWindowTaskbarAndMenu() {
        assertArrayEquals(new int[] {16, 22, 32, 48, 64, 128, 256}, AppIcons.APP_SIZES);
    }

    @Test
    void userIcon_isInTheUserHicolorTheme() {
        assertTrue(AppIcons.USER_ICON.endsWith(".local/share/icons/hicolor/256x256/apps/lcdtray.png"));
    }

    @Test
    void installUserIcon_writesThe256pxIcon(@TempDir Path dir) throws IOException {
        Path target = dir.resolve("icons/hicolor/256x256/apps/lcdtray.png");

        AppIcons.installUserIcon(target);

        try (InputStream in = AppIcons.class.getResourceAsStream(AppIcons.appResource(256))) {
            assertArrayEquals(in.readAllBytes(), Files.readAllBytes(target));
        }
    }

    private static void assertPng(String resource, int size) throws IOException {
        try (InputStream in = AppIcons.class.getResourceAsStream(resource)) {
            assertNotNull(in, resource + " missing");
            BufferedImage image = ImageIO.read(in);
            assertNotNull(image, resource + " is not a readable image");
            assertEquals(size, image.getWidth(), resource);
            assertEquals(size, image.getHeight(), resource);
        }
    }
}
