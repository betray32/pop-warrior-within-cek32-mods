package dev.cek32.popwwlauncher;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Draws the window to an image without showing it. Not a test.
 * Arguments: output.png, folder with a cover.jpg (or Steam's folder, or "-"), tab name, and "off" to switch the
 * main fix off or "new" for a game without a profile.
 */
public final class Preview {

    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Resolution desktop = new Resolution(2560, 1440);
        Path art = Path.of(args[1].equals("-") ? "missing" : args[1]);
        boolean off = args.length > 3 && args[3].equals("off");
        Map<GameOption, Integer> options = new EnumMap<>(GameOption.class);
        if (args.length < 4 || off) {
            for (GameOption option : GameOption.values()) {
                options.put(option, option.isPercentage() ? 100 : option.items.get(0).value());
            }
        }
        EnumSet<GameMod> mods = off
                ? EnumSet.complementOf(EnumSet.of(GameMod.REVENANT)) : EnumSet.allOf(GameMod.class);
        Path game = java.nio.file.Files.createTempDirectory("preview");
        if (args.length < 4 || off) {
            java.nio.file.Files.write(java.nio.file.Files.createDirectories(game.resolve("POPWWProfiles/Prince"))
                    .resolve("Profile.DAT"), new byte[1]);
        }
        SaveGames saves = new SaveGames(game, game.resolve("backups"));
        SwingUtilities.invokeAndWait(() -> {
            LauncherWindow window = new LauncherWindow(new LauncherWindow.Setup(
                    List.of(desktop, new Resolution(1920, 1080)), desktop, desktop, ScreenStyle.BORDERLESS,
                    List.of(new LauncherWindow.Language("english", "English"),
                            new LauncherWindow.Language("spanish", "Español")),
                    "spanish", true, mods, options, saves), CoverArt.load(art, Optional.of(art)));
            window.show(args[2]);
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
