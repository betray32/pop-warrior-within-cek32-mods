package dev.cek32.popwwlauncher;

import java.util.Arrays;

/**
 * Corrects how popww.dll v0.1 follows the health bar and sand tanks. The package stays unmodified; only the
 * copy in the game folder changes.
 *
 * <p>The library gives the game a private buffer that starts out as zeros, then copies the whole locked range
 * over the real one. Vertices the game did not write again become zero, and the HUD tears into long triangles.
 * With this change the game writes to the real buffer, and the library copies from it, only to measure the HUD.
 */
final class HudFix {

    /** Lock: "mov [ecx], edi" hands out the private buffer. */
    private static final byte[] LOCK = bytes(0x8b, 0x4d, 0x14, 0x03, 0x78, 0xf8, 0x89, 0x39, 0x8d, 0x4d, 0xec, 0xe8);
    private static final byte[] LOCK_FIXED = bytes(0x8b, 0x4d, 0x14, 0x03, 0x78, 0xf8, 0x90, 0x90, 0x8d, 0x4d, 0xec, 0xe8);
    /** Unlock: "push edx; push ecx" are the source and target of the copy. */
    private static final byte[] UNLOCK = bytes(0x29, 0xd6, 0x03, 0x50, 0x14, 0x56, 0x52, 0x51, 0xe8);
    private static final byte[] UNLOCK_FIXED = bytes(0x29, 0xd6, 0x03, 0x50, 0x14, 0x56, 0x51, 0x52, 0xe8);

    private HudFix() {}

    /** The corrected library, or the same bytes when this is not the version we know. */
    static byte[] apply(byte[] library) {
        int lock = find(library, LOCK);
        int unlock = find(library, UNLOCK);
        if (lock < 0 || unlock < 0) {
            return library;
        }
        byte[] fixed = library.clone();
        System.arraycopy(LOCK_FIXED, 0, fixed, lock, LOCK_FIXED.length);
        System.arraycopy(UNLOCK_FIXED, 0, fixed, unlock, UNLOCK_FIXED.length);
        return fixed;
    }

    /** Position of the only match, or -1 when there is none or more than one. */
    private static int find(byte[] data, byte[] pattern) {
        int found = -1;
        for (int i = 0; i <= data.length - pattern.length; i++) {
            if (data[i] == pattern[0] && Arrays.equals(data, i, i + pattern.length, pattern, 0, pattern.length)) {
                if (found >= 0) {
                    return -1;
                }
                found = i;
            }
        }
        return found;
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }
}
