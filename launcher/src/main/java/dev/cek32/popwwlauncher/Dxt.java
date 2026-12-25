package dev.cek32.popwwlauncher;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Packs pictures as graphics cards read them: DXT1 (half a byte per pixel) and DXT5 (one, with soft opacity). */
final class Dxt {

    private Dxt() {}

    /** @param pixels alpha, red, green, blue, row by row; both sides are multiples of 4 */
    static byte[] pack(int[] pixels, int width, int height, boolean dxt5) {
        ByteBuffer result = ByteBuffer.allocate(width * height / (dxt5 ? 1 : 2)).order(ByteOrder.LITTLE_ENDIAN);
        int[] block = new int[16];
        for (int y = 0; y < height; y += 4) {
            for (int x = 0; x < width; x += 4) {
                for (int i = 0; i < 16; i++) {
                    block[i] = pixels[(y + i / 4) * width + x + i % 4];
                }
                if (dxt5) {
                    alpha(block, result);
                }
                color(block, result, !dxt5);
            }
        }
        return result.array();
    }

    private static void alpha(int[] block, ByteBuffer result) {
        int low = 255;
        int high = 0;
        int lowInside = 255;
        int highInside = 0;
        for (int pixel : block) {
            int value = pixel >>> 24;
            low = Math.min(low, value);
            high = Math.max(high, value);
            if (value > 0 && value < 255) {
                lowInside = Math.min(lowInside, value);
                highInside = Math.max(highInside, value);
            }
        }
        // Eight steps between two values, or six steps with fully clear and fully solid besides.
        int[] eight = {high, low, 0, 0, 0, 0, 0, 0};
        for (int i = 1; i < 7; i++) {
            eight[i + 1] = ((7 - i) * high + i * low) / 7;
        }
        if (lowInside > highInside) {
            lowInside = highInside = 0;
        }
        int[] six = {lowInside, highInside, 0, 0, 0, 0, 0, 255};
        for (int i = 1; i < 5; i++) {
            six[i + 1] = ((5 - i) * lowInside + i * highInside) / 5;
        }
        long[] first = alphaIndexes(block, eight);
        long[] second = alphaIndexes(block, six);
        boolean useEight = high > low && first[0] <= second[0];
        int[] values = useEight ? eight : six;
        long bits = (useEight ? first : second)[1];
        result.put((byte) values[0]).put((byte) values[1]);
        for (int i = 0; i < 6; i++) {
            result.put((byte) (bits >>> 8 * i));
        }
    }

    /** The error, and three bits for each pixel. */
    private static long[] alphaIndexes(int[] block, int[] values) {
        long error = 0;
        long bits = 0;
        for (int i = 0; i < 16; i++) {
            int best = 0;
            int distance = Integer.MAX_VALUE;
            for (int k = 0; k < 8; k++) {
                int d = values[k] - (block[i] >>> 24);
                if (d * d < distance) {
                    distance = d * d;
                    best = k;
                }
            }
            error += distance;
            bits |= (long) best << 3 * i;
        }
        return new long[] {error, bits};
    }

    private static void color(int[] block, ByteBuffer result, boolean holes) {
        boolean[] clear = new boolean[16];
        int solid = 0;
        double[] mean = new double[3];
        for (int i = 0; i < 16; i++) {
            clear[i] = holes && block[i] >>> 24 < 128;
            if (!clear[i]) {
                solid++;
                for (int c = 0; c < 3; c++) {
                    mean[c] += part(block[i], c);
                }
            }
        }
        if (solid == 0) {
            result.putShort((short) 0).putShort((short) 0).putInt(-1);
            return;
        }
        double[] axis = axis(block, clear, mean, solid);
        double low = 0;
        double high = 0;
        for (int i = 0; i < 16; i++) {
            if (!clear[i]) {
                double at = 0;
                for (int c = 0; c < 3; c++) {
                    at += axis[c] * (part(block[i], c) - mean[c]);
                }
                low = Math.min(low, at);
                high = Math.max(high, at);
            }
        }
        double[][] ends = new double[2][3];
        for (int c = 0; c < 3; c++) {
            ends[0][c] = mean[c] + high * axis[c];
            ends[1][c] = mean[c] + low * axis[c];
        }
        boolean three = solid < 16;
        int[] best = null;
        for (int round = 0; round < 3; round++) {
            int[] tried = indexes(block, clear, round(ends[0]), round(ends[1]), three);
            if (best != null && tried[0] >= best[0]) {
                break;
            }
            best = tried;
            if (!refine(block, clear, tried, three, ends)) {
                break;
            }
        }
        result.putShort((short) best[1]).putShort((short) best[2]).putInt(best[3]);
    }

    /** The direction in which the colors of a block differ most; leaves the average in mean. */
    private static double[] axis(int[] block, boolean[] clear, double[] mean, int solid) {
        double[][] spread = new double[3][3];
        for (int c = 0; c < 3; c++) {
            mean[c] /= solid;
        }
        for (int i = 0; i < 16; i++) {
            for (int a = 0; a < 3 && !clear[i]; a++) {
                for (int b = 0; b < 3; b++) {
                    spread[a][b] += (part(block[i], a) - mean[a]) * (part(block[i], b) - mean[b]);
                }
            }
        }
        int widest = 0;
        for (int c = 1; c < 3; c++) {
            widest = spread[c][c] > spread[widest][widest] ? c : widest;
        }
        double[] axis = spread[widest].clone();
        for (int round = 0; round < 8; round++) {
            double[] next = new double[3];
            for (int a = 0; a < 3; a++) {
                for (int b = 0; b < 3; b++) {
                    next[a] += spread[a][b] * axis[b];
                }
            }
            double length = Math.sqrt(next[0] * next[0] + next[1] * next[1] + next[2] * next[2]);
            if (length < 1e-9) {
                return new double[3];
            }
            for (int c = 0; c < 3; c++) {
                axis[c] = next[c] / length;
            }
        }
        return axis;
    }

    /** The error, both ends in the order that says how many steps there are, and two bits for each pixel. */
    private static int[] indexes(int[] block, boolean[] clear, int from, int to, boolean three) {
        if (three ? from > to : from < to) {
            int swap = from;
            from = to;
            to = swap;
        }
        // Two equal ends always mean three steps, and then the last index is a hole.
        int count = three || from == to ? 3 : 4;
        int[][] colors = new int[count][3];
        for (int c = 0; c < 3; c++) {
            int a = part(wide(from), c);
            int b = part(wide(to), c);
            colors[0][c] = a;
            colors[1][c] = b;
            colors[2][c] = count == 3 ? (a + b) / 2 : (2 * a + b) / 3;
            if (count == 4) {
                colors[3][c] = (a + 2 * b) / 3;
            }
        }
        int error = 0;
        int bits = 0;
        for (int i = 0; i < 16; i++) {
            int best = 3;
            if (!clear[i]) {
                int distance = Integer.MAX_VALUE;
                for (int k = 0; k < count; k++) {
                    int sum = 0;
                    for (int c = 0; c < 3; c++) {
                        int d = colors[k][c] - part(block[i], c);
                        sum += d * d;
                    }
                    if (sum < distance) {
                        distance = sum;
                        best = k;
                    }
                }
                error += distance;
            }
            bits |= best << 2 * i;
        }
        return new int[] {error, from, to, bits};
    }

    /** The two ends that fit these indexes best, or false when all pixels use the same one. */
    private static boolean refine(int[] block, boolean[] clear, int[] tried, boolean three, double[][] ends) {
        double[] weights = three || tried[1] == tried[2] ? new double[] {1, 0, 0.5, 0}
                : new double[] {1, 0, 2 / 3.0, 1 / 3.0};
        double aa = 0;
        double ab = 0;
        double bb = 0;
        double[] a = new double[3];
        double[] b = new double[3];
        for (int i = 0; i < 16; i++) {
            if (clear[i]) {
                continue;
            }
            double weight = weights[tried[3] >>> 2 * i & 3];
            aa += weight * weight;
            ab += weight * (1 - weight);
            bb += (1 - weight) * (1 - weight);
            for (int c = 0; c < 3; c++) {
                a[c] += weight * part(block[i], c);
                b[c] += (1 - weight) * part(block[i], c);
            }
        }
        double determinant = aa * bb - ab * ab;
        if (determinant < 1e-6) {
            return false;
        }
        for (int c = 0; c < 3; c++) {
            ends[0][c] = (a[c] * bb - b[c] * ab) / determinant;
            ends[1][c] = (b[c] * aa - a[c] * ab) / determinant;
        }
        return true;
    }

    /** Red, green or blue. */
    private static int part(int color, int index) {
        return color >> 16 - 8 * index & 0xff;
    }

    /** To 5, 6 and 5 bits. */
    private static int round(double[] color) {
        return step(color[0], 31) << 11 | step(color[1], 63) << 5 | step(color[2], 31);
    }

    private static int step(double value, int steps) {
        return (int) Math.max(0, Math.min(steps, Math.round(value * steps / 255)));
    }

    private static int wide(int color) {
        int red = color >> 11 & 31;
        int green = color >> 5 & 63;
        int blue = color & 31;
        return (red << 3 | red >> 2) << 16 | (green << 2 | green >> 4) << 8 | blue << 3 | blue >> 2;
    }

    /** Back to pixels, alpha, red, green, blue. */
    static int[] unpack(ByteBuffer data, int width, int height, boolean dxt5) {
        int[] pixels = new int[width * height];
        int at = data.position();
        for (int y = 0; y < height; y += 4) {
            for (int x = 0; x < width; x += 4) {
                long alphaBits = 0;
                int[] alphas = new int[8];
                if (dxt5) {
                    int a = data.get(at) & 0xff;
                    int b = data.get(at + 1) & 0xff;
                    alphaBits = data.getLong(at) >>> 16;
                    alphas[0] = a;
                    alphas[1] = b;
                    alphas[7] = 255;
                    for (int i = 1; i < (a > b ? 7 : 5); i++) {
                        alphas[i + 1] = a > b ? ((7 - i) * a + i * b) / 7 : ((5 - i) * a + i * b) / 5;
                    }
                    at += 8;
                }
                int from = data.getShort(at) & 0xffff;
                int to = data.getShort(at + 2) & 0xffff;
                int bits = data.getInt(at + 4);
                at += 8;
                boolean three = !dxt5 && from <= to;
                for (int i = 0; i < 16; i++) {
                    int index = bits >>> 2 * i & 3;
                    int color = 0;
                    for (int c = 0; c < 3; c++) {
                        int a = part(wide(from), c);
                        int b = part(wide(to), c);
                        int value = switch (index) {
                            case 0 -> a;
                            case 1 -> b;
                            case 2 -> three ? (a + b) / 2 : (2 * a + b) / 3;
                            default -> three ? 0 : (a + 2 * b) / 3;
                        };
                        color = color << 8 | value;
                    }
                    int alpha = dxt5 ? alphas[(int) (alphaBits >>> 3 * i & 7)] : three && index == 3 ? 0 : 255;
                    pixels[(y + i / 4) * width + x + i % 4] = alpha << 24 | color;
                }
            }
        }
        return pixels;
    }
}
