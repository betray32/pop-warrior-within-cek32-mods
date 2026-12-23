package dev.cek32.popwwlauncher;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.IntStream;

/** The launcher's own icon: two crossed curved daggers. Drawn in code, no game artwork. */
public final class AppIcon {

    static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private static final Color GOLD = new Color(222, 180, 110);
    private static final Color STEEL = new Color(236, 238, 242);
    private static final Color SHADE = new Color(146, 152, 166);
    private static final Color LEATHER = new Color(104, 46, 32);
    private static final Color DARK = new Color(16, 12, 14);

    private AppIcon() {}

    public static List<Image> images() {
        return IntStream.of(SIZES).<Image>mapToObj(AppIcon::draw).toList();
    }

    public static BufferedImage draw(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(size / 512.0, size / 512.0);

        g.setPaint(new RadialGradientPaint(256, 200, 360, new float[] {0, 0.55f, 1},
                new Color[] {new Color(150, 36, 30), new Color(70, 16, 18), DARK}));
        g.fill(new RoundRectangle2D.Double(0, 0, 512, 512, 112, 112));
        // Small sizes get a thicker frame, or it disappears.
        g.setStroke(new BasicStroke(size <= 32 ? 24 : 12));
        g.setColor(GOLD);
        g.draw(new RoundRectangle2D.Double(16, 16, 480, 480, 98, 98));

        dagger(g, -1, size);
        dagger(g, 1, size);
        g.dispose();
        return image;
    }

    /**
     * A curved dagger in the manner of a Middle Eastern khanjar, leaning to one side.
     *
     * @param side 1 leans right, -1 is its mirror image
     */
    private static void dagger(Graphics2D graphics, int side, int size) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(256, 262);
        // Leaves room for the points inside the frame.
        g.scale(side * 0.93, 0.93);
        g.rotate(Math.toRadians(46));

        // Wide at the guard, then sweeping inwards to a thin point. The hilt stays as it is.
        AffineTransform hilt = g.getTransform();
        g.scale(-1, 1);
        Path2D blade = new Path2D.Double();
        blade.moveTo(-38, 62);
        blade.curveTo(-52, -40, -40, -176, 108, -214);
        blade.curveTo(44, -146, 30, -60, 40, 62);
        blade.closePath();
        outlined(g, blade, STEEL);
        Path2D lower = new Path2D.Double();
        lower.moveTo(0, 62);
        lower.curveTo(-12, -44, -4, -144, 108, -214);
        lower.curveTo(44, -146, 30, -60, 40, 62);
        lower.closePath();
        g.setColor(SHADE);
        g.fill(lower);

        g.setTransform(hilt);

        Path2D guard = new Path2D.Double();
        guard.moveTo(-58, 52);
        guard.quadTo(0, 34, 60, 52);
        guard.lineTo(48, 96);
        guard.quadTo(0, 82, -46, 96);
        guard.closePath();
        outlined(g, guard, GOLD);

        // The waisted grip and the wide crescent pommel of these daggers.
        Path2D grip = new Path2D.Double();
        grip.moveTo(-28, 92);
        grip.quadTo(-10, 132, -30, 170);
        grip.lineTo(30, 170);
        grip.quadTo(10, 132, 28, 92);
        grip.closePath();
        outlined(g, grip, LEATHER);
        Path2D pommel = new Path2D.Double();
        pommel.moveTo(-66, 156);
        pommel.quadTo(0, 178, 66, 156);
        pommel.quadTo(64, 216, 0, 216);
        pommel.quadTo(-64, 216, -66, 156);
        pommel.closePath();
        outlined(g, pommel, GOLD);

        if (size > 32) {
            g.setColor(new Color(176, 38, 32));
            g.fillOval(-13, 57, 26, 26);
        }
        g.dispose();
    }

    private static void outlined(Graphics2D g, Shape shape, Color fill) {
        g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(DARK);
        g.draw(shape);
        g.setColor(fill);
        g.fill(shape);
    }
}
