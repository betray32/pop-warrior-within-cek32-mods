package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Reads and changes the options the game keeps in its player profiles. The format was documented by Swyter
 * in poptools: sections of type, length, checksum and data. SafeProfile.DAT is never changed.
 */
public final class GameProfiles {

    static final int FIRST_SECTION = 26;
    private static final int MAGIC = 0x34504f50; // "POP4"

    private final Path folder;

    public GameProfiles(Path gameDir) {
        this.folder = gameDir.resolve("POPWWProfiles");
    }

    /** The options of the profile played last; empty when no profile exists yet. */
    public Map<GameOption, Integer> read() throws IOException {
        List<Path> profiles = players();
        if (profiles.isEmpty()) {
            return Map.of();
        }
        profiles.sort(Comparator.comparing(GameProfiles::modified).reversed());
        return options(Files.readAllBytes(profiles.get(0)));
    }

    /** Changes these options in every profile, and in the copy the game reads before one is chosen. */
    public void write(Map<GameOption, Integer> changes) throws IOException {
        if (changes.isEmpty()) {
            return;
        }
        List<Path> files = players();
        files.add(folder.resolve("DefaultProfile.DAT"));
        for (Path file : files) {
            if (!Files.isRegularFile(file)) {
                continue;
            }
            byte[] before = Files.readAllBytes(file);
            byte[] after = changed(before, changes);
            if (after != before) {
                replace(file, after);
            }
        }
    }

    /**
     * Moves the backups that earlier versions left inside a player's folder, where they stopped the game from
     * deleting the profile. A folder left with nothing else is removed.
     */
    public void moveOldBackups() throws IOException {
        if (!Files.isDirectory(folder)) {
            return;
        }
        List<Path> players;
        try (Stream<Path> files = Files.list(folder)) {
            players = files.filter(Files::isDirectory).toList();
        }
        for (Path player : players) {
            Path old = player.resolve("Profile.cek32-backup");
            if (!Files.isRegularFile(old)) {
                continue;
            }
            Path moved = backup(player.resolve("Profile.DAT"));
            if (Files.exists(moved)) {
                Files.delete(old);
            } else {
                Files.move(old, moved);
            }
            try (Stream<Path> left = Files.list(player)) {
                if (left.findAny().isPresent()) {
                    continue;
                }
            }
            Files.delete(player);
        }
    }

    /**
     * Where the copy of a profile goes. A player's folder holds only what the game put there, or the game
     * cannot delete it, so a player's copy goes one level up, under the player's name.
     */
    private static Path backup(Path profile) {
        String name = profile.getFileName().toString();
        String copy = name.substring(0, name.lastIndexOf('.')) + ".cek32-backup";
        Path parent = profile.getParent();
        return name.equals("Profile.DAT")
                ? parent.resolveSibling(parent.getFileName() + "." + copy)
                : profile.resolveSibling(copy);
    }

    /** Swaps in new content. The first version the launcher found is kept. */
    static void replace(Path profile, byte[] content) throws IOException {
        String name = profile.getFileName().toString();
        Path backup = backup(profile);
        if (!Files.exists(backup)) {
            Files.copy(profile, backup);
        }
        Path temporary = profile.resolveSibling(name + ".new");
        Files.write(temporary, content);
        Files.move(temporary, profile, StandardCopyOption.REPLACE_EXISTING);
    }

    List<Path> players() throws IOException {
        List<Path> found = new ArrayList<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> folders = Files.list(folder)) {
                folders.map(f -> f.resolve("Profile.DAT")).filter(Files::isRegularFile).forEach(found::add);
            }
        }
        return found;
    }

    static Map<GameOption, Integer> options(byte[] profile) {
        ByteBuffer data = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
        Map<GameOption, Integer> values = new EnumMap<>(GameOption.class);
        for (GameOption option : GameOption.values()) {
            int at = position(profile, option);
            if (at < 0) {
                continue;
            }
            int value = option.fraction ? Math.round(data.getFloat(at) * 100) : data.getInt(at);
            if (value >= option.min && value <= option.max) {
                values.put(option, value);
            }
        }
        return values;
    }

    /** A changed copy, or the same array when nothing in it had to change. */
    static byte[] changed(byte[] profile, Map<GameOption, Integer> changes) {
        byte[] result = profile.clone();
        ByteBuffer data = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
        Map<GameOption, Integer> current = options(profile);
        boolean different = false;
        for (Map.Entry<GameOption, Integer> change : changes.entrySet()) {
            GameOption option = change.getKey();
            // An option with a value we do not know is not ours to change.
            if (!current.containsKey(option) || current.get(option).equals(change.getValue())) {
                continue;
            }
            int at = position(profile, option);
            if (option.fraction) {
                data.putFloat(at, change.getValue() / 100f);
            } else {
                data.putInt(at, change.getValue());
            }
            int section = section(profile, option.section);
            data.putInt(section + 8, GamepadFix.checksum(result, section + 12, data.getInt(section + 4)));
            different = true;
        }
        return different ? result : profile;
    }

    private static int position(byte[] profile, GameOption option) {
        int section = section(profile, option.section);
        if (section < 0) {
            return -1;
        }
        ByteBuffer data = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
        int length = data.getInt(section + 4);
        int offset = option.offset < 0 ? length + option.offset : option.offset;
        return length >= 2 && data.getShort(section + 12) == option.version && offset >= 2 && offset + 4 <= length
                ? section + 12 + offset : -1;
    }

    /** Where a section starts, or -1 when the file is damaged or has no such section. */
    private static int section(byte[] profile, int type) {
        ByteBuffer data = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
        if (profile.length < FIRST_SECTION || data.getInt(0) != MAGIC) {
            return -1;
        }
        int at = FIRST_SECTION;
        while (at + 12 <= profile.length) {
            int length = data.getInt(at + 4);
            if (length < 0 || length > profile.length - at - 12) {
                return -1;
            }
            if (data.getInt(at) == type) {
                return data.getInt(at + 8) == GamepadFix.checksum(profile, at + 12, length) ? at : -1;
            }
            at += 12 + length;
        }
        return -1;
    }

    private static FileTime modified(Path file) {
        try {
            return Files.getLastModifiedTime(file);
        } catch (IOException e) {
            return FileTime.fromMillis(0);
        }
    }
}
