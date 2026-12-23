package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/**
 * Selects the Spanish text that the Steam release already ships in prince.bf but never offers.
 *
 * <p>POPData.BF names the language. The engine also looks for the voices in a folder with that name, and
 * Steam installs only the voices of the language chosen there, so their entries in the sound index are
 * renamed to match. Both names have the same length: no offset moves, and choosing the first language again
 * restores the original bytes.
 */
public final class TextLanguage {

    public static final String ENGLISH = "english";
    public static final String SPANISH = "spanish";

    private final Path data;
    private final Path voices;

    public TextLanguage(Path gameDir) {
        this.data = gameDir.resolve("POPData.BF");
        this.voices = gameDir.resolve("Sound").resolve("soundlocal.fat");
    }

    /** False for files we do not recognise, which are then left alone. */
    public boolean isSupported() throws IOException {
        if (!Files.isRegularFile(data) || !Files.isRegularFile(voices)) {
            return false;
        }
        byte[] text = Files.readAllBytes(data);
        byte[] index = Files.readAllBytes(voices);
        return count(text, setting(ENGLISH)) + count(text, setting(SPANISH)) == 1
                && count(index, folder(ENGLISH)) + count(index, folder(SPANISH)) > 0;
    }

    public String current() throws IOException {
        return count(Files.readAllBytes(data), setting(SPANISH)) == 1 ? SPANISH : ENGLISH;
    }

    public void apply(String language) throws IOException {
        String other = language.equals(SPANISH) ? ENGLISH : SPANISH;
        // Voices first: if the second write fails, choosing a language again repairs both.
        replace(voices, folder(other), folder(language));
        replace(data, setting(other), setting(language));
    }

    private static byte[] setting(String language) {
        String name = language.equals(SPANISH) ? "Spanish" : "English";
        return ("Language = " + name + "\r\n").getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] folder(String language) {
        return ("sound/" + language + "/").getBytes(StandardCharsets.US_ASCII);
    }

    private static void replace(Path file, byte[] from, byte[] to) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (count(bytes, from) == 0) {
            return;
        }
        for (int i = indexOf(bytes, from, 0); i >= 0; i = indexOf(bytes, from, i + from.length)) {
            System.arraycopy(to, 0, bytes, i, to.length);
        }
        // Written beside the original and then swapped, so the game never sees half a file.
        Path temporary = file.resolveSibling(file.getFileName() + ".new");
        Files.write(temporary, bytes);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static int count(byte[] bytes, byte[] wanted) {
        int count = 0;
        for (int i = indexOf(bytes, wanted, 0); i >= 0; i = indexOf(bytes, wanted, i + wanted.length)) {
            count++;
        }
        return count;
    }

    private static int indexOf(byte[] bytes, byte[] wanted, int from) {
        for (int i = from; i <= bytes.length - wanted.length; i++) {
            if (Arrays.equals(bytes, i, i + wanted.length, wanted, 0, wanted.length)) {
                return i;
            }
        }
        return -1;
    }
}
