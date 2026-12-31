package dev.cek32.popwwlauncher;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.DisplayMode;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static dev.cek32.popwwlauncher.Language.tr;

public final class Main {

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception e) {
            MessageDialog.show(null, "Something went wrong", MessageDialog.reason(e));
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run(String[] args) throws Exception {
        CommandRunner runner = CommandRunner.system();
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Path stateDir = stateDir();
        Path settingsFile = stateDir.resolve("launcher.properties");
        Properties settings = load(settingsFile);
        Language.use(Language.of(settings.getProperty("language")));

        Optional<Path> steamDir = SteamInstall.steamDir(runner);
        Path launcherDir = launcherDir();
        GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        Resolution desktop = resolution(screen.getDisplayMode());
        List<Resolution> choices = Stream.concat(Stream.of(desktop),
                        Arrays.stream(screen.getDisplayModes()).map(Main::resolution))
                .distinct()
                .filter(r -> r.width() >= 640 && r.height() >= 480)
                .sorted(Comparator.comparingInt(Resolution::width).thenComparingInt(Resolution::height).reversed())
                .toList();

        Optional<Path> remembered = Optional.ofNullable(settings.getProperty("game")).map(Main::folder)
                .filter(GameLocator::isGame);
        boolean ask = remembered.isEmpty();
        // What the player had set in the window before going to choose another folder.
        Optional<LauncherWindow.Choice> unsaved = Optional.empty();
        while (true) {
            if (ask) {
                Optional<Path> likely = remembered.isPresent() || args.length == 0 ? remembered
                        : Optional.ofNullable(Path.of(args[0]).toAbsolutePath().getParent());
                Optional<Path> chosen = askForFolder(likely, steamDir);
                if (chosen.isEmpty() && remembered.isEmpty()) {
                    return;
                }
                ask = chosen.isPresent();
                remembered = chosen.isPresent() ? chosen : remembered;
            }
            GameCommand game = GameCommand.from(args, remembered.get());
            if (ask || !installation().equals(settings.getProperty("installation"))) {
                // The fixes go in right away, so that the game is ready even before the first PLAY.
                Revenant revenant = new Revenant(launcherDir, game.gameDir());
                try {
                    FixSettings chosen = FixSettings.read(revenant.settings(), desktop);
                    boolean fixed = !"off".equals(settings.getProperty("fix"));
                    Busy.during(Language.tr("Preparing the game…"), () -> patch(runner, revenant, game.gameDir(),
                            steamDir, launcherDir.resolve("textures"), stateDir, chosen, fixed, desktop));
                    settings.setProperty("game", remembered.get().toString());
                    settings.setProperty("installation", installation());
                    save(settings, settingsFile);
                } catch (IOException e) {
                    if (ask) {
                        throw e;
                    }
                    // Nobody asked for this now; PLAY does it again and reports what is wrong.
                    System.err.println("Could not update the fixes: " + e);
                }
            }
            AtomicReference<LauncherWindow.Choice> kept = new AtomicReference<>();
            LauncherWindow.Next next = session(runner, game, steamDir, launcherDir, stateDir, settings, settingsFile,
                    screen, desktop, choices, unsaved, left -> kept.set(left));
            unsaved = next == LauncherWindow.Next.CHOOSE_FOLDER ? Optional.ofNullable(kept.get()) : Optional.empty();
            if (next == LauncherWindow.Next.FIX_ON || next == LauncherWindow.Next.FIX_OFF) {
                settings.setProperty("fix", next == LauncherWindow.Next.FIX_ON ? "on" : "off");
                save(settings, settingsFile);
            } else if (next != LauncherWindow.Next.CHOOSE_FOLDER) {
                return;
            }
            ask = next == LauncherWindow.Next.CHOOSE_FOLDER;
        }
    }

    /** Shows the window once and, on PLAY, sets the game up and waits until it ends. */
    private static LauncherWindow.Next session(CommandRunner runner, GameCommand game, Optional<Path> steamDir,
            Path launcherDir, Path stateDir, Properties settings, Path settingsFile, GraphicsDevice screen,
            Resolution desktop, List<Resolution> choices, Optional<LauncherWindow.Choice> unsaved,
            Consumer<LauncherWindow.Choice> left) throws Exception {
        Revenant revenant = new Revenant(launcherDir, game.gameDir());
        FixSettings saved = unsaved.isPresent()
                ? new FixSettings(unsaved.get().resolution(), unsaved.get().style(), unsaved.get().mods(),
                        unsaved.get().pad())
                : FixSettings.read(revenant.settings(), desktop);

        boolean available = revenant.canToggle();
        Set<GameMod> mods = EnumSet.noneOf(GameMod.class);
        mods.addAll(saved.parts());
        // Offered switched on the first time, because the game barely starts on a modern PC without it.
        if (available && unsaved.isEmpty() && !"off".equals(settings.getProperty("fix"))) {
            mods.add(GameMod.REVENANT);
        }
        GameProfiles profiles = new GameProfiles(game.gameDir());
        profiles.moveOldBackups();
        Map<GameOption, Integer> options = profiles.read();
        SaveGames saves = new SaveGames(game.gameDir(), saves(stateDir));
        backUp(saves::backUp);
        ConfigBackup config = new ConfigBackup(revenant.settings(), profiles, stateDir.resolve("backups/config"),
                desktop);
        LauncherWindow.Setup setup = new LauncherWindow.Setup(choices,
                choices.contains(saved.resolution()) ? saved.resolution() : desktop, desktop, saved.style(),
                available, mods, options, saves,
                saved.pad(), choice -> ControllersPage.status(choice, PadBrand.devices(runner), steamInput(steamDir),
                        steamDir.isPresent() && SteamLayout.sendsKeys(steamDir.get(), SteamLayout.entry(System.getenv()))),
                config, game.gameDir(), TexturePack.exists(launcherDir.resolve("textures")), language -> {
                    settings.setProperty("language", language.code);
                    try {
                        save(settings, settingsFile);
                    } catch (IOException e) {
                        System.err.println("Could not remember the language: " + e);
                    }
                });
        Optional<BufferedImage> cover = CoverArt.load(launcherDir, steamDir);
        AtomicReference<LauncherWindow> shown = new AtomicReference<>();
        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            shown.set(new LauncherWindow(setup, cover));
            answer.set(shown.get().ask());
        });
        if (answer.get().isEmpty()) {
            left.accept(shown.get().collect());
            return shown.get().next();
        }
        LauncherWindow.Choice choice = answer.get().get();

        boolean fixed = available && choice.mods().contains(GameMod.REVENANT);
        if (available) {
            FixSettings chosen =
                    new FixSettings(choice.resolution(), choice.style(), choice.mods(), choice.pad());
            Busy.during(Language.tr("Preparing the game…"), () -> patch(runner, revenant, game.gameDir(), steamDir,
                    launcherDir.resolve("textures"), stateDir, chosen, fixed, desktop));
            settings.setProperty("fix", fixed ? "on" : "off");
            save(settings, settingsFile);
        }

        // After the pad correction, which works on the same files.
        profiles.write(choice.changedOptions());
        backUp(() -> config.backUp(choice));

        ProcessBuilder start = new ProcessBuilder(fixed ? game.through(revenant.starter()) : game.command())
                .directory(game.gameDir().toFile())
                .inheritIO();
        double scale = screen.getDefaultConfiguration().getDefaultTransform().getScaleX();
        if (fixed && choice.style() != ScreenStyle.FULLSCREEN && scale > 1) {
            // The game does not know about display scaling; Windows would enlarge and blur its window.
            start.environment().put("__COMPAT_LAYER", "HighDpiAware");
        }
        Process running = start.start();
        if (fixed && choice.style() == ScreenStyle.BORDERLESS) {
            Borderless.start(stateDir, game.gameDir());
        }
        // Wait for the game so Steam keeps counting play time.
        running.waitFor();
        backUp(saves::backUp);
        return LauncherWindow.Next.PLAY;
    }

    /** Puts the chosen fixes into the game's files, or takes them all out again. */
    static void patch(CommandRunner runner, Revenant revenant, Path gameDir, Optional<Path> steamDir,
            Path textures, Path stateDir, FixSettings chosen, boolean fixed, Resolution desktop) throws Exception {
        if (!revenant.canToggle()) {
            return;
        }
        String devices = PadBrand.devices(runner);
        boolean icons = new ButtonIcons(gameDir).show(
                fixed ? chosen.pad().brand(devices) : null,
                fixed && chosen.parts().contains(GameMod.SHARP),
                fixed && chosen.parts().contains(GameMod.TEXTURES) ? TexturePack.open(textures).orElse(null) : null);
        revenant.setEnabled(fixed, icons);
        new ImportFix(gameDir).setEnabled(fixed);
        new MemoryFix(gameDir).setEnabled(fixed);
        new FilterFix(gameDir).setEnabled(fixed && chosen.parts().contains(GameMod.SHARP));
        new HazeFix(gameDir).setEnabled(fixed && chosen.parts().contains(GameMod.LESS_HAZE));
        new CinematicFix(gameDir).setEnabled(fixed && !chosen.parts().contains(GameMod.FIRST_BOSS_VIDEO));
        GamepadFix gamepads = new GamepadFix(gameDir);
        gamepads.setEnabled(fixed);
        if (fixed) {
            boolean steamInput = steamInput(steamDir);
            Optional<PadBrand.Id> pad = PadBrand.seenByGame(devices, steamInput);
            if (pad.isPresent()) {
                gamepads.follow(pad.get());
            }
            gamepads.turnCamera(chosen.parts().contains(GameMod.INVERT_CAMERA));
            log(stateDir.resolve("pad.log"), "Steam Input: " + steamInput + ", pad for the game: "
                    + pad.map(Object::toString).orElse("none"));
            chosen.write(revenant.settings(), desktop);
        }
    }

    /** Earlier versions kept the saves in another folder; they are moved beside the configuration. */
    private static Path saves(Path stateDir) throws IOException {
        Path old = stateDir.resolve("saves");
        Path now = stateDir.resolve("backups/saves");
        if (Files.isDirectory(old) && !Files.exists(now)) {
            Files.createDirectories(now.getParent());
            Files.move(old, now);
        }
        return now;
    }

    /** Whether the game gets Steam's virtual pad instead of the real one. */
    private static boolean steamInput(Optional<Path> steamDir) {
        return PadBrand.steamInput(System.getenv()) && !(steamDir.isPresent()
                && SteamLayout.off(steamDir.get(), SteamLayout.entry(System.getenv())));
    }

    /** What was found about the pad at the last PLAY, to look at when it does not work. */
    private static void log(Path file, String line) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, line + System.lineSeparator());
        } catch (IOException e) {
            System.err.println("Could not write " + file + ": " + e);
        }
    }

    private interface Backup {
        void make() throws IOException;
    }

    /** A failed backup must not keep anyone from playing. */
    private static void backUp(Backup backup) {
        try {
            backup.make();
        } catch (IOException e) {
            System.err.println("Could not make a backup: " + e);
        }
    }

    private static Resolution resolution(DisplayMode mode) {
        return new Resolution(mode.getWidth(), mode.getHeight());
    }

    private static Optional<Path> askForFolder(Optional<Path> likely, Optional<Path> steamDir) throws Exception {
        List<Path> libraries = steamDir.isPresent() ? SteamInstall.libraries(steamDir.get()) : List.of();
        AtomicReference<Optional<Path>> answer = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> answer.set(new GameFolderDialog(likely, found ->
                new GameLocator(10_000).search(libraries, FileSystems.getDefault().getRootDirectories(), found))
                .ask()));
        return answer.get();
    }

    /** Earlier versions remembered POP2.EXE itself. */
    private static Path folder(String remembered) {
        try {
            Path path = Path.of(remembered);
            return Files.isRegularFile(path) ? path.getParent() : path;
        } catch (InvalidPathException e) {
            return Path.of("");
        }
    }

    /** Different for every copy and version of the launcher. */
    private static String installation() throws IOException {
        try {
            Path program = Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return program + " " + Files.getLastModifiedTime(program).toMillis();
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
    }

    private static Path launcherDir() {
        String exe = System.getProperty("jpackage.app-path");
        return exe != null ? Path.of(exe).getParent() : Path.of("").toAbsolutePath();
    }

    private static Path stateDir() {
        String local = System.getenv("LOCALAPPDATA");
        Path base = local != null ? Path.of(local) : Path.of(System.getProperty("user.home"));
        return base.resolve("PoPWWLauncher");
    }

    private static Properties load(Path file) throws IOException {
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    private static void save(Properties properties, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, null);
        }
    }
}
