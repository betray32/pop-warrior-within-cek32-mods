package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Backs up and restores the launcher's configuration: the mods, popww.ini and the game's options. A backup is
 * one readable file. The game's folder is left out, since it belongs to this computer.
 */
final class ConfigBackup {

    static final int KEPT = 10;
    private static final String FORMAT = "cek32-popww-config";
    private static final String INI = "popww.ini";
    private static final String OPTION = "option.";
    private static final int LIMIT = 256 * 1024;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS");

    private final Path ini;
    private final Path backups;
    private final GameProfiles profiles;
    private final Resolution desktop;

    ConfigBackup(Path ini, GameProfiles profiles, Path backups, Resolution desktop) {
        this.ini = ini;
        this.profiles = profiles;
        this.backups = backups;
        this.desktop = desktop;
    }

    /** Where the automatic copies go. */
    Path backups() {
        return backups;
    }

    /** Writes what the window shows, also when PLAY was not pressed yet. */
    void export(LauncherWindow.Choice choice, Path file) throws IOException {
        write(content(choice), file);
    }

    /** Keeps a copy when something changed since the last one, and only the newest copies. */
    void backUp(LauncherWindow.Choice choice) throws IOException {
        Properties now = content(choice);
        List<Path> copies = copies();
        if (!copies.isEmpty()) {
            try {
                if (read(copies.get(copies.size() - 1)).equals(now)) {
                    return;
                }
            } catch (IOException e) {
                // A damaged copy; make a new one.
            }
        }
        write(now, backups.resolve("auto-" + STAMP.format(LocalDateTime.now()) + ".properties"));
        copies = copies();
        for (int i = 0; i < copies.size() - KEPT; i++) {
            Files.delete(copies.get(i));
        }
    }

    /**
     * Puts a backup in place. What the window shows now is copied to the backups folder first.
     *
     * @return whether the main fix is on in the backup
     */
    boolean restore(Path file, LauncherWindow.Choice now) throws IOException {
        Properties saved = read(file);
        Map<GameOption, Integer> options = new EnumMap<>(GameOption.class);
        for (GameOption option : GameOption.values()) {
            String value = saved.getProperty(OPTION + option.name());
            if (value != null && valid(option, value)) {
                options.put(option, Integer.parseInt(value));
            }
        }
        export(now, backups.resolve("before-restore-" + STAMP.format(LocalDateTime.now()) + ".properties"));
        Path temporary = ini.resolveSibling(INI + ".new");
        Files.writeString(temporary, saved.getProperty(INI), StandardCharsets.ISO_8859_1);
        Files.move(temporary, ini, StandardCopyOption.REPLACE_EXISTING);
        Map<GameOption, Integer> current = profiles.read();
        options.entrySet().removeIf(o -> o.getValue().equals(current.get(o.getKey())));
        profiles.write(options);
        return !"off".equals(saved.getProperty("fix"));
    }

    private Properties content(LauncherWindow.Choice choice) throws IOException {
        // The choices are written to a copy, so that comments and other settings of the file come along.
        Path copy = Files.createTempFile("popww", ".ini");
        Properties content = new Properties();
        try {
            if (Files.isRegularFile(ini)) {
                Files.copy(ini, copy, StandardCopyOption.REPLACE_EXISTING);
            }
            new FixSettings(choice.resolution(), choice.style(), choice.mods(), choice.pad()).write(copy, desktop);
            content.setProperty(INI, Files.readString(copy, StandardCharsets.ISO_8859_1));
        } finally {
            Files.deleteIfExists(copy);
        }
        content.setProperty("format", FORMAT);
        content.setProperty("fix", choice.mods().contains(GameMod.REVENANT) ? "on" : "off");
        Map<GameOption, Integer> options = new EnumMap<>(GameOption.class);
        options.putAll(profiles.read());
        options.putAll(choice.changedOptions());
        options.forEach((option, value) -> content.setProperty(OPTION + option.name(), value.toString()));
        return content;
    }

    private static boolean valid(GameOption option, String text) {
        try {
            int value = Integer.parseInt(text);
            return option.isPercentage() ? value >= option.min && value <= option.max
                    : option.items.stream().anyMatch(item -> item.value() == value);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private List<Path> copies() throws IOException {
        if (!Files.isDirectory(backups)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(backups)) {
            return files.filter(f -> f.getFileName().toString().matches("auto-[0-9_-]+\\.properties"))
                    .sorted().toList();
        }
    }

    private static void write(Properties content, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".new");
        try (Writer out = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            content.store(out, "Configuration of the CEK32 Launcher for Warrior Within");
        }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Properties read(Path file) throws IOException {
        Properties content = new Properties();
        if (Files.size(file) <= LIMIT) {
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                content.load(in);
            } catch (IllegalArgumentException | java.nio.charset.CharacterCodingException e) {
                throw new IOException("That file is damaged.", e);
            }
        }
        if (!FORMAT.equals(content.getProperty("format")) || content.getProperty(INI) == null) {
            throw new IOException("That file is not a configuration of this launcher.");
        }
        return content;
    }
}
