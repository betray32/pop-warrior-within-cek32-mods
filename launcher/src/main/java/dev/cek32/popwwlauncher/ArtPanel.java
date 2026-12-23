package dev.cek32.popwwlauncher;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Optional;

/** The whole window's background: the artwork on the left, fading into the settings on the right. */
final class ArtPanel extends JPanel {

    /** Width of the part without settings over it. */
    static final int WIDTH = 480;
    private static final int FADE = 150;
    static final int TITLE_BASELINE = 178;

    private final transient Optional<BufferedImage> cover;

    ArtPanel(Optional<BufferedImage> cover) {
        super(new BorderLayout());
        this.cover = cover;
        setBackground(Theme.BACKGROUND);
        getAccessibleContext().setAccessibleName("Prince of Persia: Warrior Within");
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int w = WIDTH + FADE;
        int h = getHeight();
        g.clipRect(0, 0, w, h);
        if (cover.isPresent()) {
            BufferedImage image = cover.get();
            double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
            int iw = (int) Math.ceil(image.getWidth() * scale);
            int ih = (int) Math.ceil(image.getHeight() * scale);
            // The face: right of the middle in Steam's very wide banner, left of it in ordinary wallpapers.
            double focus = image.getWidth() > 2.2 * image.getHeight() ? 0.55 : 0.40;
            int x = (int) Math.max(w - iw, Math.min(0, WIDTH / 2.0 - iw * focus));
            g.drawImage(image, x, (h - ih) / 2, iw, ih, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(84, 26, 24), 0, h, Theme.BACKGROUND));
            g.fillRect(0, 0, w, h);
            g.drawImage(AppIcon.draw(160), (WIDTH - 160) / 2, h / 2 - 140, null);
        }
        // Dark enough behind the title, which would be lost on pale artwork.
        g.setPaint(new GradientPaint(0, h - 400, Theme.clear(Theme.BACKGROUND), 0, h - 205, Theme.BACKGROUND));
        g.fillRect(0, h - 400, w, 400);
        g.setPaint(new GradientPaint(WIDTH - FADE, 0, Theme.clear(Theme.BACKGROUND), WIDTH, 0, Theme.BACKGROUND));
        g.fillRect(WIDTH - FADE, 0, 2 * FADE, h);

        text(g, "PRINCE OF PERSIA", 13f, 0.30f, Theme.ACCENT, h - TITLE_BASELINE - 38);
        text(g, "WARRIOR WITHIN", 36f, 0.02f, Theme.TEXT, h - TITLE_BASELINE);
        g.dispose();
    }

    private static void text(Graphics2D g, String text, float size, float tracking, Color color, int y) {
        Font font = new Font("Georgia", Font.BOLD, 12).deriveFont(size)
                .deriveFont(Map.of(TextAttribute.TRACKING, tracking));
        FontMetrics metrics = g.getFontMetrics(font);
        g.setFont(font);
        g.setColor(color);
        // Letters have a little space of their own, so large ones start slightly further left.
        g.drawString(text, LauncherWindow.MARGIN - metrics.getLeading() - (int) (size / 18), y);
    }
}
