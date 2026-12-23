package dev.cek32.popwwlauncher;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Optional;

/** The left side: the player's own Steam artwork, with the title over it. */
final class ArtPanel extends JPanel {

    static final int WIDTH = 380;
    /** The part of the Steam artwork that must stay visible: the Prince facing the giant. */
    private static final double FOCUS_X = 0.55;

    private final transient Optional<BufferedImage> cover;

    ArtPanel(Optional<BufferedImage> cover) {
        super(new GridBagLayout());
        this.cover = cover;
        setBackground(Theme.BACKGROUND);
        setPreferredSize(new Dimension(WIDTH, 0));
        getAccessibleContext().setAccessibleName("Prince of Persia: Warrior Within");
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int w = getWidth();
        int h = getHeight();
        if (cover.isPresent()) {
            BufferedImage image = cover.get();
            double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
            int iw = (int) Math.ceil(image.getWidth() * scale);
            int ih = (int) Math.ceil(image.getHeight() * scale);
            int x = (int) Math.max(w - iw, Math.min(0, w / 2.0 - iw * FOCUS_X));
            g.drawImage(image, x, (h - ih) / 2, iw, ih, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(92, 48, 26), 0, h, Theme.BACKGROUND));
            g.fillRect(0, 0, w, h);
            g.drawImage(AppIcon.draw(160), (w - 160) / 2, h / 2 - 100, null);
        }
        Color clear = new Color(16, 13, 11, 0);
        g.setPaint(new GradientPaint(0, 0, new Color(16, 13, 11, 225), 0, 190, clear));
        g.fillRect(0, 0, w, 190);
        g.setPaint(new GradientPaint(0, h - 200, clear, 0, h - 40, Theme.BACKGROUND));
        g.fillRect(0, h - 200, w, 200);
        g.setPaint(new GradientPaint(w - 60, 0, clear, w, 0, Theme.BACKGROUND));
        g.fillRect(w - 60, 0, 60, h);

        centered(g, "PRINCE OF PERSIA", 13f, 0.28f, Theme.ACCENT, 46);
        centered(g, "WARRIOR WITHIN", 31f, 0.04f, Theme.TEXT, 82);
        g.dispose();
    }

    private void centered(Graphics2D g, String text, float size, float tracking, Color color, int y) {
        Font font = new Font("Georgia", Font.BOLD, 12).deriveFont(size)
                .deriveFont(Map.of(TextAttribute.TRACKING, tracking));
        FontMetrics metrics = g.getFontMetrics(font);
        // Tracking also adds space after the last letter, which would push the text to the left.
        int x = (int) ((getWidth() - metrics.stringWidth(text) + size * tracking) / 2);
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
