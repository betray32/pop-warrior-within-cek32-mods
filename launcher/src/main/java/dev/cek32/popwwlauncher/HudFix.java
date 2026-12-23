package dev.cek32.popwwlauncher;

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
        int lock = Bytes.find(library, LOCK);
        int unlock = Bytes.find(library, UNLOCK);
        if (lock < 0 || unlock < 0) {
            return library;
        }
        byte[] fixed = library.clone();
        System.arraycopy(LOCK_FIXED, 0, fixed, lock, LOCK_FIXED.length);
        System.arraycopy(UNLOCK_FIXED, 0, fixed, unlock, UNLOCK_FIXED.length);
        return fixed;
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }
}
