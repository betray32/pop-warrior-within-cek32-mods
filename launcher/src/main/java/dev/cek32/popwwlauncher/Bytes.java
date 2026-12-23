package dev.cek32.popwwlauncher;

import java.util.Arrays;

final class Bytes {

    private Bytes() {}

    /** Position of the only match, or -1 when there is none or more than one. */
    static int find(byte[] data, byte[] pattern) {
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
}
