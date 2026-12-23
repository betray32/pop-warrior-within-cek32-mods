package dev.cek32.popwwlauncher;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/** The launcher's own icon: two crossed curved daggers, from icon.png. Not game artwork. */
public final class AppIcon {

    static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private AppIcon() {}

    public static List<Image> images() {
        return IntStream.of(SIZES).<Image>mapToObj(AppIcon::draw).toList();
    }

    public static BufferedImage draw(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // Averaging, so that the thin blades do not break up at small sizes.
        g.drawImage(source().getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        g.dispose();
        return image;
    }

    private static BufferedImage source() {
        try (InputStream in = AppIcon.class.getResourceAsStream("icon.png")) {
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
