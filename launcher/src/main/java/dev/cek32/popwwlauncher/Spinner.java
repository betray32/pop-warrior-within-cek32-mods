package dev.cek32.popwwlauncher;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JRootPane;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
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

    /** Puts a small turning ring in front of the label's text, or takes it away. */
    static void turn(JLabel label, boolean turning) {
        if (!turning) {
            label.setIcon(null);
            return;
        }
        label.setIconTextGap(8);
        label.setIcon(new Ring());
        Timer timer = new Timer(30, null);
        timer.addActionListener(e -> {
            if (!(label.getIcon() instanceof Ring) || !label.isDisplayable()) {
                timer.stop();
            }
            label.repaint();
        });
        timer.setInitialDelay(300); // the window may still be opening
        timer.start();
    }

    private static final class Ring implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            ring(g, x + 1, y + 1, 12, 2, System.nanoTime() / 1_000_000);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }

    /** One turn in 0.9 seconds, while the arc grows and shrinks. */
    private static void ring(Graphics2D g, double x, double y, int size, float width, long time) {
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.FIELD);
        g.draw(new Arc2D.Double(x, y, size, size, 0, 360, Arc2D.OPEN));
        double length = 90 + 50 * Math.sin(time / 260.0);
        g.setColor(Theme.ACCENT);
        g.draw(new Arc2D.Double(x, y, size, size, 90 - time % 900 * 0.4, -length, Arc2D.OPEN));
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
        ring(g, x, y, RING, 4, time);

        g.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        g.setColor(Theme.TEXT);
        g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, (int) y + RING + 38);
        g.dispose();
    }
}
