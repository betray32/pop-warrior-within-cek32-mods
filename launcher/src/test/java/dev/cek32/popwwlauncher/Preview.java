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
 * main fix off, "about", "busy", "new" for a game without a profile, "spinner", "confirm", "error", "folder-searching", "folder" or
 * "folder-none" for the question about the game's folder.
 * -Dlanguage=pt shows it in Portuguese, -Dpad=XBOX with that pad chosen.
 */
public final class Preview {

    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Language.use(Language.of(System.getProperty("language", "en")));
        Resolution desktop = new Resolution(2560, 1440);
        Path art = Path.of(args[1].equals("-") ? "missing" : args[1]);
        boolean off = args.length > 3 && args[3].equals("off");
        Map<GameOption, Integer> options = new EnumMap<>(GameOption.class);
        if (args.length < 4 || off || args[3].equals("delete") || args[3].equals("spinner")) {
            for (GameOption option : GameOption.values()) {
                options.put(option, option.isPercentage() ? 100 : option.items.get(0).value());
            }
        }
        EnumSet<GameMod> mods = off
                ? EnumSet.complementOf(EnumSet.of(GameMod.REVENANT)) : EnumSet.complementOf(EnumSet.of(GameMod.FIRST_BOSS_VIDEO, GameMod.INVERT_CAMERA, GameMod.LESS_HAZE));
        Path game = java.nio.file.Files.createTempDirectory("preview");
        if (args.length < 4 || off || args[3].equals("delete") || args[3].equals("spinner")) {
            java.nio.file.Files.write(java.nio.file.Files.createDirectories(game.resolve("POPWWProfiles/Prince"))
                    .resolve("Profile.DAT"), new byte[1]);
        }
        SaveGames saves = new SaveGames(game, game.resolve("backups"));
        PadChoice pad = PadChoice.valueOf(System.getProperty("pad", "AUTOMATIC"));
        java.util.concurrent.atomic.AtomicReference<LauncherWindow> made = new java.util.concurrent.atomic.AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> made.set(new LauncherWindow(new LauncherWindow.Setup(
                    List.of(desktop, new Resolution(1920, 1080)), desktop, desktop, ScreenStyle.BORDERLESS,
                    true, mods, options, saves, pad,
                    choice -> ControllersPage.status(choice, "HID\\VID_054C&PID_0CE6&MI_03", true, false),
                    new ConfigBackup(game.resolve("popww.ini"), new GameProfiles(game), game.resolve("backups/config"),
                            desktop),
                    Path.of("D:\\SteamLibrary\\steamapps\\common\\Prince of Persia The Warrior Within"), true,
                    language -> {}), CoverArt.load(art, Optional.of(art)))));
        java.util.concurrent.atomic.AtomicReference<GameFolderDialog> folder = new java.util.concurrent.atomic.AtomicReference<>();
        if (args.length > 3 && args[3].startsWith("folder")) {
            SwingUtilities.invokeAndWait(() -> folder.set(new GameFolderDialog(Optional.empty(), found -> {
                if (args[3].equals("folder")) {
                    found.accept(Path.of("D:\\SteamLibrary\\steamapps\\common\\Prince of Persia The Warrior Within"));
                }
            })));
            folder.get().searchNow();
        }
        Thread.sleep(500); // The pad is looked up in the background.
        SwingUtilities.invokeAndWait(() -> {
            LauncherWindow window = made.get();
            window.dialog().validate();
            window.show(args[2]);
            Component content = window.dialog().getContentPane();
            if (args.length > 3 && args[3].equals("delete")) {
                content = new DeleteDialog(window.dialog(), "Prince").dialog().getContentPane();
            }
            if (args.length > 3 && args[3].equals("confirm")) {
                content = new MessageDialog(window.dialog(), "Restore the configuration?",
                        Language.tr("Your mods, screen settings and the game's options will be replaced.") + "\n"
                                + Language.tr("The current ones are copied to the backups folder first."),
                        "Restore").dialog().getContentPane();
            } else if (args.length > 3 && args[3].equals("about")) {
                content = new AboutDialog(window.dialog()).dialog().getContentPane();
            } else if (args.length > 3 && args[3].equals("busy")) {
                Spinner spinner = new Spinner(Language.tr("Preparing the game…"));
                spinner.at(400, 1);
                content = Busy.window(spinner).getRootPane();
            } else if (args.length > 3 && args[3].equals("error")) {
                content = new MessageDialog(window.dialog(), "Could not restore",
                        Language.tr("That file is damaged."), null).dialog().getContentPane();
            }
            if (folder.get() != null) {
                content = folder.get().dialog().getContentPane();
                if (args[3].equals("folder-searching")) {
                    folder.get().searching();
                }
                folder.get().dialog().validate();
            }
            BufferedImage image = new BufferedImage(content.getWidth(), content.getHeight(),
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            content.printAll(g);
            if (args.length > 3 && args[3].equals("spinner")) {
                Spinner spinner = new Spinner(Language.tr("Changing the language…"));
                spinner.setSize(content.getSize());
                spinner.at(400, 1);
                spinner.paint(g);
            }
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
