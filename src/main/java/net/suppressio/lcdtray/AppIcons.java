package net.suppressio.lcdtray;

import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * The LCDtray icon, shipped as PNGs rendered from the SVG sources in the same
 * resource folder (SWT does not load SVG reliably). Two variants: a detailed
 * one for the window, taskbar and menus, and a simplified one that stays
 * readable at tray size.
 */
final class AppIcons {

    static final int[] APP_SIZES = {16, 22, 32, 48, 64, 128, 256};
    static final int TRAY_SIZE = 22;

    /** Where the autostart entry (and a hand-made menu entry) find the icon. */
    static final Path USER_ICON = Paths.get(System.getProperty("user.home"),
            ".local", "share", "icons", "hicolor", "256x256", "apps", "lcdtray.png");

    private static final String DIR = "/net/suppressio/lcdtray/icons/";

    private AppIcons() {}

    static String appResource(int size) {
        return DIR + "lcdtray-" + size + ".png";
    }

    static String trayResource() {
        return DIR + "lcdtray-tray-" + TRAY_SIZE + ".png";
    }

    /** All sizes of the app icon, for {@code Shell.setImages}. The caller disposes them. */
    static Image[] loadAppImages(Display display) {
        Image[] images = new Image[APP_SIZES.length];
        for (int i = 0; i < APP_SIZES.length; i++) {
            images[i] = load(display, appResource(APP_SIZES[i]));
        }
        return images;
    }

    /** The tray variant. The caller disposes it. */
    static Image loadTrayImage(Display display) {
        return load(display, trayResource());
    }

    /** Copies the 256 px app icon to {@code target}, creating its folders. */
    static void installUserIcon(Path target) throws IOException {
        Files.createDirectories(target.getParent());
        try (InputStream in = open(appResource(256))) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static Image load(Display display, String resource) {
        try (InputStream in = open(resource)) {
            return new Image(display, in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read icon " + resource, e);
        }
    }

    private static InputStream open(String resource) throws IOException {
        InputStream in = AppIcons.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IOException("Missing icon resource " + resource);
        }
        return in;
    }
}
