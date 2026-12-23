package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Dark styling with a sand accent for the standard Swing controls. */
final class Theme {

    static final Color BACKGROUND = new Color(16, 13, 11);
    static final Color CARD = new Color(29, 24, 20);
    static final Color FIELD = new Color(47, 40, 33);
    static final Color TEXT = new Color(240, 232, 220);
    static final Color MUTED = new Color(178, 165, 148);
    static final Color ACCENT = new Color(214, 160, 76);
    static final Color ACCENT_HOVER = new Color(234, 184, 104);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);

    static final Color SELECTION = new Color(104, 73, 32);
    static final Color ON_ACCENT = new Color(28, 18, 8);

    private Theme() {}

    static <T> JComboBox<T> style(JComboBox<T> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton(triangle(MUTED, false));
                arrow.setBackground(FIELD);
                arrow.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                arrow.setContentAreaFilled(false);
                arrow.setFocusPainted(false);
                return arrow;
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean focus) {
                // The default implementation brings back the light system colours.
                Component value = comboBox.getRenderer()
                        .getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                value.setFont(BODY);
                currentValuePane.paintComponent(g, value, comboBox,
                        bounds.x, bounds.y, bounds.width, bounds.height, true);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) {
                g.setColor(FIELD);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(index >= 0 && selected ? SELECTION : FIELD);
                setForeground(combo.isEnabled() ? TEXT : MUTED);
                setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return this;
            }
        });
        combo.setFont(BODY);
        combo.setBackground(FIELD);
        combo.setOpaque(true);
        combo.setBorder(BorderFactory.createLineBorder(FIELD.brighter()));
        return combo;
    }

    /** Turns a checkbox into an on/off switch. It stays a checkbox for keyboard and screen readers. */
    static JCheckBox style(JCheckBox box) {
        box.setFont(BODY);
        box.setForeground(TEXT);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setBorder(BorderFactory.createEmptyBorder());
        box.setIconTextGap(10);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setIcon(new Icon() {
            @Override
            public int getIconWidth() {
                return 38;
            }

            @Override
            public int getIconHeight() {
                return 20;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(!box.isEnabled() ? FIELD : box.isSelected() ? ACCENT : FIELD.brighter());
                g.fillRoundRect(x, y, 38, 20, 20, 20);
                g.setColor(box.isEnabled() ? TEXT : MUTED);
                g.fillOval(x + (box.isSelected() ? 20 : 2), y + 2, 16, 16);
                if (box.isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(x, y, 37, 19, 20, 20);
                }
                g.dispose();
            }
        });
        return box;
    }

    static void styleToolTips() {
        UIManager.put("ToolTip.background", FIELD);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", BODY);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(ACCENT));
        // Long enough to read a whole description.
        ToolTipManager.sharedInstance().setDismissDelay(30_000);
    }

    static JScrollPane scroll(JComponent content, Dimension size) {
        JScrollPane pane = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setPreferredSize(size);
        JScrollBar bar = pane.getVerticalScrollBar();
        bar.setUnitIncrement(20);
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(8, 0));
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
                // only the thumb is drawn
            }

            @Override
            protected void paintThumb(Graphics graphics, JComponent c, Rectangle bounds) {
                Graphics2D g = smooth(graphics);
                g.setColor(MUTED);
                g.fillRoundRect(bounds.x + 1, bounds.y, bounds.width - 2, bounds.height, 6, 6);
                g.dispose();
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return noButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return noButton();
            }

            private JButton noButton() {
                JButton none = new JButton();
                none.setPreferredSize(new Dimension(0, 0));
                return none;
            }
        });
        return pane;
    }

    static JButton playButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                boolean hover = getModel().isRollover();
                g.setColor(hover ? ACCENT_HOVER : ACCENT);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (isFocusOwner()) {
                    g.setColor(ON_ACCENT);
                    g.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 10, 10);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD, 18f));
        button.setForeground(ON_ACCENT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 48, 10, 48));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** A small triangle pointing right (play) or down (drop-down). Fonts may lack those symbols. */
    static Icon triangle(Color color, boolean right) {
        int size = right ? 14 : 8;
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(color);
                g.fillPolygon(right ? new int[] {x, x + size, x} : new int[] {x, x + size, x + size / 2},
                        right ? new int[] {y, y + size / 2, y + size} : new int[] {y + 2, y + 2, y + size - 1}, 3);
                g.dispose();
            }
        };
    }

    static <C extends JComponent> C text(C component, Color color) {
        component.setFont(BODY);
        component.setForeground(color);
        return component;
    }

    private static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }
}
