package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads, and never changes, which controller layout Steam last loaded for the game. Some layouts turn the pad
 * into keyboard keys, and then the game has no pad at all.
 */
final class SteamLayout {

    private static final long GAME = 13500;

    private SteamLayout() {}

    /**
     * The entry of the library we were started from: the game, or one the player added for the launcher, which
     * has its own controller settings.
     */
    static long entry(Map<String, String> environment) {
        try {
            long id = Long.parseUnsignedLong(environment.getOrDefault("SteamGameId", "").trim());
            // An added entry has its number in the upper half.
            return id >>> 32 != 0 ? id >>> 32 : id != 0 ? id : GAME;
        } catch (NumberFormatException e) {
            return GAME;
        }
    }

    static boolean sendsKeys(Path steamDir, long entry) {
        Path layout = last(steamDir, entry);
        try {
            return layout != null && keys(new String(Files.readAllBytes(layout), StandardCharsets.ISO_8859_1));
        } catch (IOException e) {
            return false; // Nothing we can tell.
        }
    }

    /** Whether Steam Input is off for the game: Steam then loads an empty layout. */
    static boolean off(Path steamDir, long entry) {
        Path layout = last(steamDir, entry);
        return layout != null && layout.endsWith("empty.vdf");
    }

    private static Path last(Path steamDir, long entry) {
        try {
            String log = new String(Files.readAllBytes(steamDir.resolve("logs/controller_ui.txt")),
                    StandardCharsets.ISO_8859_1);
            Matcher matcher = Pattern.compile("Loaded Config for .* App ID " + entry + ", Controller \\d+: (.+)")
                    .matcher(log);
            String last = null;
            while (matcher.find()) {
                last = matcher.group(1).trim();
            }
            return last == null ? null : Path.of(last);
        } catch (IOException | InvalidPathException e) {
            return null;
        }
    }

    /** Whether a layout walks with the W key. */
    static boolean keys(String layout) {
        return Pattern.compile("key_press W\\b").matcher(layout).find();
    }
}
