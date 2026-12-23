package dev.cek32.popwwlauncher;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.IntStream;

/** The launcher's own icon: an hourglass running out of sand. Drawn in code, no game artwork. */
public final class AppIcon {

    static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private AppIcon() {}

    public static List<Image> images() {
        return IntStream.of(SIZES).<Image>mapToObj(AppIcon::draw).toList();
    }

    public static BufferedImage draw(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 256.0, size / 256.0);

        g.setPaint(new GradientPaint(0, 0, new Color(52, 24, 18), 0, 256, new Color(18, 12, 10)));
        g.fill(new RoundRectangle2D.Double(0, 0, 256, 256, 56, 56));

        Path2D glass = new Path2D.Double();
        glass.moveTo(70, 56);
        glass.curveTo(70, 104, 118, 112, 118, 128);
        glass.curveTo(118, 144, 70, 152, 70, 200);
        glass.lineTo(186, 200);
        glass.curveTo(186, 152, 138, 144, 138, 128);
        glass.curveTo(138, 112, 186, 104, 186, 56);
        glass.closePath();
        g.setColor(new Color(92, 62, 44));
        g.fill(glass);

        g.setClip(glass);
        g.setPaint(new GradientPaint(0, 80, new Color(255, 214, 128), 0, 200, new Color(214, 140, 52)));
        g.fillRect(60, 84, 136, 44);
        g.fillRect(122, 120, 12, 80);
        Path2D heap = new Path2D.Double();
        heap.moveTo(60, 204);
        heap.quadTo(128, 112, 196, 204);
        heap.closePath();
        g.fill(heap);
        g.setClip(null);

        // Small sizes need a heavier outline to stay readable.
        g.setStroke(new BasicStroke(size <= 32 ? 14 : 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(240, 232, 220));
        g.draw(glass);
        g.fill(new RoundRectangle2D.Double(50, 34, 156, 24, 16, 16));
        g.fill(new RoundRectangle2D.Double(50, 198, 156, 24, 16, 16));
        g.dispose();
        return image;
    }
}
