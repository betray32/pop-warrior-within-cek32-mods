package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Takes away the soft veil over the picture. The game shrinks each finished frame to a quarter, blurs it and lays
 * it over the sharp one at 41%; its files call this SmartBlur. The fog of each place is another thing and stays.
 *
 * <p>The game still does all of it, but lays the blurred picture on fully transparent. Leaving the step out
 * was tried first, and the world stayed black.
 */
final class HazeFix {

    /** Position in the file of "push 0x68ffffff", the color of the blurred picture, and the next instructions. */
    static final int CODE = 0x35bbf0;
    static final byte[] ORIGINAL = HexFormat.of().parseHex("68ffffff68518b4e045253");
    private static final int OPACITY = 4;

    private final Path gameDir;

    HazeFix(Path gameDir) {
        this.gameDir = gameDir;
    }

    void setEnabled(boolean enabled) throws IOException {
        FilterFix.rewrite(gameDir, bytes -> change(bytes, enabled));
    }

    /** Only when the code around it is as expected; otherwise it is another version of the game. */
    static boolean change(byte[] bytes, boolean enabled) {
        byte[] ours = ORIGINAL.clone();
        ours[OPACITY] = 0;
        byte[] before = enabled ? ORIGINAL : ours;
        if (CODE + before.length > bytes.length
                || !Arrays.equals(bytes, CODE, CODE + before.length, before, 0, before.length)) {
            return false;
        }
        System.arraycopy(enabled ? ours : ORIGINAL, 0, bytes, CODE, before.length);
        return true;
    }
}
