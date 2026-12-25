package dev.cek32.popwwlauncher;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * Enlarges the picture with the game's letters. Capitals are 31 pixels high in it and nearly as high on a screen
 * of 1440 lines, where mixing neighboring pixels blurs their thin strokes. With twice the pixels the mixing
 * reaches half as far. The outline is found between the pixels and drawn again at the new size.
 */
final class SharpLetters {

    static final int SCALE = 2;
    /** Points looked at for each new pixel, in each direction. */
    private static final int POINTS = 4;
    /** How quickly an edge goes from clear to solid; 1 would keep it as soft as it was. */
    private static final double EDGE = 2.6;
    /** Below one half, so that thin strokes keep their weight. */
    private static final double MIDDLE = 0.46;

    /** White, because the game mixes the color of clear pixels into the edges. */
    private static final int CLEAR = 0x00ffffff;

    private SharpLetters() {}

    static BufferedImage enlarge(BufferedImage from) {
        int width = from.getWidth();
        int height = from.getHeight();
        // Clear pixels have a color too; weighting by opacity keeps it out of the edges.
        double[][] layers = new double[4][width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = from.getRGB(x, y);
                double opacity = (color >>> 24) / 255.0;
                layers[0][y * width + x] = opacity;
                for (int i = 1; i < 4; i++) {
                    layers[i][y * width + x] = opacity * (color >> 8 * (3 - i) & 0xff);
                }
            }
        }
        BufferedImage result = new BufferedImage(SCALE * width, SCALE * height, BufferedImage.TYPE_INT_ARGB);
        int steps = SCALE * POINTS;
        double[][] weights = new double[steps][];
        int[] starts = new int[steps];
        for (int i = 0; i < steps; i++) {
            double at = (i + 0.5) / steps - 0.5;
            starts[i] = (int) Math.floor(at) - 1;
            weights[i] = cubic(at - Math.floor(at));
        }
        IntStream.range(0, SCALE * height).parallel().forEach(y -> {
            double[] sum = new double[4];
            for (int x = 0; x < SCALE * width; x++) {
                if (clear(layers[0], x / SCALE, y / SCALE, width, height)) {
                    result.setRGB(x, y, CLEAR);
                    continue;
                }
                Arrays.fill(sum, 0);
                double solid = 0;
                for (int v = 0; v < POINTS; v++) {
                    int row = y % SCALE * POINTS + v;
                    for (int u = 0; u < POINTS; u++) {
                        int column = x % SCALE * POINTS + u;
                        double opacity = 0;
                        for (int j = 0; j < 4; j++) {
                            int line = clamp(y / SCALE + starts[row] + j, height) * width;
                            for (int i = 0; i < 4; i++) {
                                int pixel = line + clamp(x / SCALE + starts[column] + i, width);
                                double weight = weights[row][j] * weights[column][i];
                                opacity += weight * layers[0][pixel];
                                for (int c = 1; c < 4; c++) {
                                    sum[c] += weight * layers[c][pixel];
                                }
                            }
                        }
                        sum[0] += opacity;
                        solid += Math.max(0, Math.min(1, (opacity - MIDDLE) * EDGE + 0.5));
                    }
                }
                int color = (int) Math.round(255 * solid / (POINTS * POINTS)) << 24;
                for (int c = 1; c < 4; c++) {
                    long part = sum[0] < 0.01 ? 255 : Math.round(sum[c] / sum[0]);
                    color |= (int) Math.max(0, Math.min(255, part)) << 8 * (3 - c);
                }
                result.setRGB(x, y, color);
            }
        });
        return result;
    }

    /** Whether all the pixels that count for this one are clear. */
    private static boolean clear(double[] opacity, int x, int y, int width, int height) {
        for (int j = -2; j <= 2; j++) {
            for (int i = -2; i <= 2; i++) {
                if (opacity[clamp(y + j, height) * width + clamp(x + i, width)] > 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int clamp(int value, int size) {
        return Math.max(0, Math.min(size - 1, value));
    }

    /** Catmull-Rom weights of the four pixels around a point. */
    private static double[] cubic(double t) {
        return new double[] {((2 - t) * t - 1) * t / 2, (t * t * (3 * t - 5) + 2) / 2,
                ((4 - 3 * t) * t + 1) * t / 2, (t - 1) * t * t / 2};
    }
}
