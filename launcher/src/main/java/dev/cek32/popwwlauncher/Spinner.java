package dev.cek32.popwwlauncher;

import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.geom.Arc2D;

/** Covers the window with a turning ring while it changes underneath, and keeps clicks and keys away from it. */
final class Spinner extends JComponent {

    private static final int FADE = 180;
    private static final int TURNING = 750;
    private static final int RING = 52;

    private final String text;
    private float opacity;
    private long time;

    Spinner(String text) {
        this.text = text;
        setOpaque(false);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addMouseListener(new MouseAdapter() {});
        addMouseMotionListener(new MouseAdapter() {});
    }

    /** @param change runs while the window is covered */
    static void cover(JRootPane root, String text, Runnable change) {
        Spinner spinner = new Spinner(text);
        root.setGlassPane(spinner);
        root.setDefaultButton(null);
        spinner.setVisible(true);
        spinner.requestFocusInWindow();
        long start = System.nanoTime();
        long[] changed = {0};
        Timer timer = new Timer(15, null);
        timer.addActionListener(e -> {
            long now = (System.nanoTime() - start) / 1_000_000;
            if (changed[0] == 0 && now >= FADE + TURNING) {
                change.run();
                changed[0] = (System.nanoTime() - start) / 1_000_000;
                now = changed[0];
            }
            float opacity = changed[0] == 0 ? now / (float) FADE : 1 - (now - changed[0]) / (float) FADE;
            spinner.at(now, Math.max(0, Math.min(1, opacity)));
            if (changed[0] > 0 && opacity <= 0) {
                timer.stop();
                spinner.setVisible(false);
            }
        });
        timer.start();
    }

    void at(long time, float opacity) {
        this.time = time;
        this.opacity = opacity;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setComposite(AlphaComposite.SrcOver.derive(opacity));
        Color back = Theme.BACKGROUND;
        g.setColor(new Color(back.getRed(), back.getGreen(), back.getBlue(), 243));
        g.fillRect(0, 0, getWidth(), getHeight());

        double x = (getWidth() - RING) / 2.0;
        double y = (getHeight() - RING) / 2.0 - 18;
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.FIELD);
        g.draw(new Arc2D.Double(x, y, RING, RING, 0, 360, Arc2D.OPEN));
        // One turn in 0.9 seconds, while the arc grows and shrinks.
        double length = 90 + 50 * Math.sin(time / 260.0);
        g.setColor(Theme.ACCENT);
        g.draw(new Arc2D.Double(x, y, RING, RING, 90 - time * 0.4, -length, Arc2D.OPEN));

        g.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        g.setColor(Theme.TEXT);
        g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, (int) y + RING + 38);
        g.dispose();
    }
}
