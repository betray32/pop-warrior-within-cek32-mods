package dev.cek32.popwwlauncher;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.DisplayMode;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
import java.util.stream.Stream;

public final class Main {

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "CEK32 Launcher", JOptionPane.ERROR_MESSAGE);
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

        Optional<Path> steamDir = SteamInstall.steamDir(runner);
        Optional<Path> installed = Optional.empty();
        if (args.length == 0) {
            Optional<Path> detected = steamDir.isPresent()
                    ? SteamInstall.findGame(steamDir.get())
                    : Optional.empty();
            installed = GameLocator.locate(settings.getProperty("game"), detected, Main::askForGame);
            if (installed.isEmpty()) {
                return;
            }
            settings.setProperty("game", installed.get().toString());
            save(settings, settingsFile);
        }
        GameCommand game = GameCommand.from(args, installed.orElse(null));
        if (!Files.isRegularFile(game.executable())) {
            throw new IOException("Game not found at:\n" + game.executable()
                    + "\n\nCheck the Steam launch options.");
        }

        Path launcherDir = launcherDir();
        Revenant revenant = new Revenant(launcherDir, game.gameDir());
        TextLanguage language = new TextLanguage(game.gameDir());
        GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        Resolution desktop = resolution(screen.getDisplayMode());
        List<Resolution> choices = Stream.concat(Stream.of(desktop),
                        Arrays.stream(screen.getDisplayModes()).map(Main::resolution))
                .distinct()
                .filter(r -> r.width() >= 640 && r.height() >= 480)
                .sorted(Comparator.comparingInt(Resolution::width).thenComparingInt(Resolution::height).reversed())
                .toList();
        FixSettings saved = FixSettings.read(revenant.settings(), desktop);

        boolean spanish = language.isSupported();
        // Other languages come from Steam and are left as they are.
        List<LauncherWindow.Language> languages = spanish
                ? List.of(new LauncherWindow.Language(TextLanguage.ENGLISH, "English"),
                        new LauncherWindow.Language(TextLanguage.SPANISH, "Español"))
                : List.of(new LauncherWindow.Language(TextLanguage.ENGLISH, "As set in Steam"));

        boolean available = revenant.canToggle();
        Set<GameMod> mods = EnumSet.noneOf(GameMod.class);
        mods.addAll(saved.parts());
        // Offered switched on the first time, because the game barely starts on a modern PC without it.
        if (available && !"off".equals(settings.getProperty("fix"))) {
            mods.add(GameMod.REVENANT);
        }
        GameProfiles profiles = new GameProfiles(game.gameDir());
        Map<GameOption, Integer> options = profiles.read();
        SaveGames saves = new SaveGames(game.gameDir(), stateDir.resolve("saves"));
        backUp(saves);
        LauncherWindow.Setup setup = new LauncherWindow.Setup(choices,
                choices.contains(saved.resolution()) ? saved.resolution() : desktop, desktop, saved.style(),
                languages, spanish ? language.current() : TextLanguage.ENGLISH, available, mods, options, saves);
        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> answer.set(
                new LauncherWindow(setup, CoverArt.load(launcherDir, steamDir)).ask()));
        if (answer.get().isEmpty()) {
            return;
        }
        LauncherWindow.Choice choice = answer.get().get();

        if (spanish) {
            language.apply(choice.language());
        }
        boolean fixed = available && choice.mods().contains(GameMod.REVENANT);
        if (available) {
            // The library may only use the signs once the buttons are in the font.
            boolean icons = new ButtonIcons(game.gameDir()).show(
                    fixed && choice.mods().contains(GameMod.BUTTON_ICONS) ? PadBrand.connected(runner) : null);
            revenant.setEnabled(fixed, icons);
            new ImportFix(game.gameDir()).setEnabled(fixed);
            new GamepadFix(game.gameDir()).setEnabled(fixed);
            if (fixed) {
                new FixSettings(choice.resolution(), choice.style(), choice.mods())
                        .write(revenant.settings(), desktop);
            }
            settings.setProperty("fix", fixed ? "on" : "off");
            save(settings, settingsFile);
        }

        // After the pad correction, which works on the same files.
        profiles.write(choice.changedOptions());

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
        backUp(saves);
    }

    /** A failed backup must not keep anyone from playing. */
    private static void backUp(SaveGames saves) {
        try {
            saves.backUp();
        } catch (IOException e) {
            System.err.println("Could not back up the saved games: " + e);
        }
    }

    private static Resolution resolution(DisplayMode mode) {
        return new Resolution(mode.getWidth(), mode.getHeight());
    }

    private static Optional<Path> askForGame() {
        JOptionPane.showMessageDialog(null,
                "Warrior Within was not found. Select POP2.EXE in the game folder.",
                "CEK32 Launcher", JOptionPane.INFORMATION_MESSAGE);
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select POP2.EXE");
        chooser.setFileFilter(new FileNameExtensionFilter("Warrior Within (POP2.EXE)", "exe"));
        return chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile().toPath())
                : Optional.empty();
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
