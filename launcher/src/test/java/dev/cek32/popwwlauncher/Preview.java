package dev.cek32.popwwlauncher;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Draws the window to an image without showing it. Not a test.
 * Arguments: output.png, Steam folder or "-", and "off" to switch the main fix off.
 */
public final class Preview {

    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Resolution desktop = new Resolution(2560, 1440);
        Optional<Path> steam = args[1].equals("-") ? Optional.empty() : Optional.of(Path.of(args[1]));
        boolean off = args.length > 2;
        EnumSet<GameMod> mods = off
                ? EnumSet.complementOf(EnumSet.of(GameMod.REVENANT)) : EnumSet.allOf(GameMod.class);
        SwingUtilities.invokeAndWait(() -> {
            LauncherWindow window = new LauncherWindow(new LauncherWindow.Setup(
                    List.of(desktop, new Resolution(1920, 1080)), desktop, desktop, ScreenStyle.FULLSCREEN,
                    List.of(new LauncherWindow.Language("english", "English"),
                            new LauncherWindow.Language("spanish", "Español")),
                    "spanish", true, mods), CoverArt.load(Path.of("missing"), steam));
            Component content = window.dialog().getContentPane();
            BufferedImage image = new BufferedImage(content.getWidth(), content.getHeight(),
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            content.printAll(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", Path.of(args[0]).toFile());
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
        System.exit(0);
    }
}
