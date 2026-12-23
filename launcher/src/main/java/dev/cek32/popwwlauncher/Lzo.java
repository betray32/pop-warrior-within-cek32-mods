package dev.cek32.popwwlauncher;

/** Unpacks the LZO1X blocks of the game's archive. */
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
}
