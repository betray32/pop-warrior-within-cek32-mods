package dev.cek32.popwwlauncher;

/** Packs and unpacks the LZO1X blocks of the game's archive. */
final class Lzo {

    private Lzo() {}

    /**
     * @param size length of the unpacked block
     * @throws RuntimeException when the data is not a valid block
     */
    static byte[] unpack(byte[] in, int size) {
        byte[] out = new byte[size];
        int i = 0;
        int o = 0;
        int literals = 0; // copied just before the next instruction; 4 after a long run
        if ((in[0] & 255) > 17) {
            int run = (in[i++] & 255) - 17;
            System.arraycopy(in, i, out, o, run);
            i += run;
            o += run;
            literals = Math.min(run, 4);
        }
        while (true) {
            int code = in[i++] & 255;
            int length;
            int distance;
            if (code < 16 && literals == 0) {
                length = code;
                if (length == 0) {
                    for (; in[i] == 0; i++) {
                        length += 255;
                    }
                    length += 15 + (in[i++] & 255);
                }
                length += 3;
                System.arraycopy(in, i, out, o, length);
                i += length;
                o += length;
                literals = 4;
                continue;
            }
            if (code < 16) {
                length = literals == 4 ? 3 : 2;
                distance = ((in[i++] & 255) << 2) + (code >> 2) + (literals == 4 ? 2049 : 1);
                literals = code & 3;
            } else if (code < 64) {
                int mask = code < 32 ? 7 : 31;
                length = code & mask;
                if (length == 0) {
                    for (; in[i] == 0; i++) {
                        length += 255;
                    }
                    length += mask + (in[i++] & 255);
                }
                length += 2;
                int word = in[i] & 255 | (in[i + 1] & 255) << 8;
                i += 2;
                distance = word >> 2;
                literals = word & 3;
                if (code >= 32) {
                    distance++;
                } else {
                    distance += (code & 8) << 11;
                    if (distance == 0) {
                        if (o != size) {
                            throw new IllegalArgumentException("Unexpected end of block");
                        }
                        return out;
                    }
                    distance += 0x4000;
                }
            } else {
                length = (code >> 5) + 1;
                distance = ((in[i++] & 255) << 3) + (code >> 2 & 7) + 1;
                literals = code & 3;
            }
            for (int from = o - distance; length > 0; length--) {
                out[o++] = out[from++];
            }
            for (int k = 0; k < literals; k++) {
                out[o++] = in[i++];
            }
        }
    }

    private static final int NEAR = 0x800;
    private static final int MIDDLE = 0x4000;
    private static final int FAR = 0xbfff;
    private static final int HASH_BITS = 15;

    /** The packed block. It may be longer than the data when that has no repetitions. */
    static byte[] pack(byte[] in, int from, int size) {
        byte[] out = new byte[size + size / 16 + 64];
        int[] last = new int[1 << HASH_BITS];
        java.util.Arrays.fill(last, -1);
        int end = from + size;
        int o = 0;
        int literals = from; // the first byte not written yet
        int i = from;
        while (i + 4 <= end) {
            int word = in[i] & 255 | (in[i + 1] & 255) << 8 | (in[i + 2] & 255) << 16 | in[i + 3] << 24;
            int hash = word * 0x9e3779b1 >>> 32 - HASH_BITS;
            int match = last[hash];
            last[hash] = i;
            if (match < 0 || i - match > FAR || in[match] != in[i] || in[match + 1] != in[i + 1]
                    || in[match + 2] != in[i + 2] || in[match + 3] != in[i + 3]) {
                i++;
                continue;
            }
            int length = 4;
            while (i + length < end && in[match + length] == in[i + length]) {
                length++;
            }
            o = literals(in, literals, i - literals, out, o, literals == from);
            o = match(out, o, length, i - match);
            i += length;
            literals = i;
        }
        o = literals(in, literals, end - literals, out, o, literals == from);
        out[o++] = 17;
        o += 2;
        return java.util.Arrays.copyOf(out, o);
    }

    private static int literals(byte[] in, int at, int count, byte[] out, int o, boolean first) {
        if (count == 0) {
            return o;
        }
        if (first && count <= 238) {
            out[o++] = (byte) (17 + count);
        } else if (count <= 3 && !first) {
            out[o - 2] |= (byte) count; // room for this in the match before
        } else if (count <= 18) {
            out[o++] = (byte) (count - 3);
        } else {
            out[o++] = 0;
            o = rest(out, o, count - 18);
        }
        System.arraycopy(in, at, out, o, count);
        return o + count;
    }

    private static int match(byte[] out, int o, int length, int distance) {
        if (length <= 8 && distance <= NEAR) {
            out[o++] = (byte) (length - 1 << 5 | (distance - 1 & 7) << 2);
            out[o++] = (byte) (distance - 1 >> 3);
            return o;
        }
        int word;
        int code;
        int most;
        if (distance <= MIDDLE) {
            word = distance - 1;
            code = 32;
            most = 33;
        } else {
            word = distance - MIDDLE;
            code = 16 | word >> 11 & 8;
            most = 9;
        }
        if (length <= most) {
            out[o++] = (byte) (code | length - 2);
        } else {
            out[o++] = (byte) code;
            o = rest(out, o, length - most);
        }
        out[o++] = (byte) (word << 2);
        out[o++] = (byte) (word >> 6);
        return o;
    }

    /** A number above 0: zeros count 255 each. */
    private static int rest(byte[] out, int o, int count) {
        for (; count > 255; count -= 255) {
            out[o++] = 0;
        }
        out[o++] = (byte) count;
        return o;
    }
}
