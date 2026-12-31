package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import static dev.cek32.popwwlauncher.Language.tr;

/** Dark styling for the standard Swing controls: cold stone, bronze for text and blood red for what is on. */
final class Theme {

    static final Color BACKGROUND = new Color(13, 14, 17);
    static final Color CARD = new Color(24, 26, 31);
    static final Color FIELD = new Color(41, 44, 52);
    static final Color TEXT = new Color(238, 234, 226);
    static final Color MUTED = new Color(166, 167, 173);
    static final Color ACCENT = new Color(217, 176, 116);
    static final Color ACTIVE_HOVER = new Color(204, 52, 44);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);

    static final Color SELECTION = new Color(112, 30, 28);
    static final Color ACTIVE = new Color(176, 38, 32);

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
                super.getListCellRendererComponent(list, value == null ? "–" : value, index, selected, focus);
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

    /** Holds a list that may be longer than its place. */
    static JScrollPane scroll(JComponent content) {
        JScrollPane pane = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(null);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getVerticalScrollBar().setUnitIncrement(20);
        pane.getVerticalScrollBar().setPreferredSize(new Dimension(18, 0));
        pane.getVerticalScrollBar().setOpaque(false);
        pane.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override
            protected JButton createDecreaseButton(int orientation) {
                JButton none = new JButton();
                none.setPreferredSize(new Dimension());
                return none;
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return createDecreaseButton(orientation);
            }

            @Override
            protected void paintTrack(Graphics graphics, JComponent bar, Rectangle bounds) {}

            @Override
            protected void paintThumb(Graphics graphics, JComponent bar, Rectangle bounds) {
                Graphics2D g = smooth(graphics);
                g.setColor(isDragging || isThumbRollover() ? MUTED : FIELD.brighter().brighter());
                g.fillRoundRect(bounds.x + 10, bounds.y, 8, bounds.height, 8, 8);
                g.dispose();
            }
        });
        return pane;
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
                g.setColor(!box.isEnabled() ? FIELD : box.isSelected() ? ACTIVE : FIELD.brighter());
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

    /** A tab. It is a toggle button, so the keyboard and screen readers work as usual. */
    static JToggleButton tab(String text) {
        JToggleButton tab = new JToggleButton(tr(text)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = smooth(graphics);
                if (isSelected()) {
                    g.setColor(ACTIVE);
                    g.fillRoundRect(0, getHeight() - 3, getWidth(), 3, 3, 3);
                }
                if (isFocusOwner()) {
                    g.setColor(MUTED);
                    g.drawRoundRect(1, 4, getWidth() - 3, getHeight() - 12, 8, 8);
                }
                g.dispose();
            }
        };
        tab.setFont(BODY.deriveFont(Font.BOLD, 14f));
        tab.setForeground(MUTED);
        tab.addChangeListener(e ->
                tab.setForeground(tab.isSelected() || tab.getModel().isRollover() ? TEXT : MUTED));
        tab.setContentAreaFilled(false);
        tab.setFocusPainted(false);
        tab.setBorder(BorderFactory.createEmptyBorder(8, 14, 12, 14));
        tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return tab;
    }

    /** Holds the buttons of a choice, next to each other. */
    static JPanel segments(Color background) {
        JPanel all = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(background);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g.dispose();
            }
        };
        all.setOpaque(false);
        all.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
        return all;
    }

    /** One of a few choices of which one is on. */
    static JToggleButton segment(String text) {
        JToggleButton button = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                if (isSelected()) {
                    g.setColor(isEnabled() ? ACTIVE : FIELD.brighter());
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                }
                if (isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                }
                if (!isEnabled()) {
                    // Swing would write the chosen one in black.
                    g.setFont(getFont());
                    g.setColor(MUTED);
                    g.drawString(getText(), getInsets().left,
                            (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
                }
                g.dispose();
                if (isEnabled()) {
                    super.paintComponent(graphics);
                }
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD, 12f));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    static JSlider style(JSlider slider) {
        slider.setOpaque(false);
        slider.setFocusable(true);
        slider.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        slider.setUI(new BasicSliderUI(slider) {
            @Override
            protected Dimension getThumbSize() {
                return new Dimension(16, 16);
            }

            @Override
            public void paintFocus(Graphics g) {
                // shown on the thumb
            }

            @Override
            public void paintTrack(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                int y = trackRect.y + trackRect.height / 2 - 2;
                g.setColor(FIELD.brighter());
                g.fillRoundRect(trackRect.x, y, trackRect.width, 4, 4, 4);
                if (slider.isEnabled()) {
                    g.setColor(ACTIVE);
                    g.fillRoundRect(trackRect.x, y, thumbRect.x + 8 - trackRect.x, 4, 4, 4);
                }
                g.dispose();
            }

            @Override
            public void paintThumb(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(slider.isEnabled() ? TEXT : MUTED);
                g.fillOval(thumbRect.x, thumbRect.y, 15, 15);
                if (slider.isFocusOwner()) {
                    g.setColor(ACTIVE_HOVER);
                    g.fillOval(thumbRect.x + 4, thumbRect.y + 4, 7, 7);
                }
                g.dispose();
            }
        });
        return slider;
    }

    static Color clear(Color color) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
    }

    static void styleToolTips() {
        UIManager.put("ToolTip.background", FIELD);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", BODY);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(ACCENT));
        // Long enough to read a whole description.
        ToolTipManager.sharedInstance().setDismissDelay(30_000);
    }

    /** A quiet button, so that PLAY stays the one that stands out. */
    static JButton button(String text) {
        JButton button = new JButton(tr(text)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(isEnabled() && getModel().isRollover() ? FIELD.brighter() : FIELD);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** For what cannot be taken back with one click. Grey until it may be pressed. */
    static JButton dangerButton(String text) {
        JButton button = new JButton(tr(text)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(!isEnabled() ? FIELD : getModel().isRollover() ? ACTIVE_HOVER : ACTIVE);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Text that opens something, without the weight of a button. */
    static JButton link(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getModel().isRollover() || isFocusOwner()) {
                    graphics.setColor(getForeground());
                    graphics.drawLine(0, getHeight() - 3, getWidth(), getHeight() - 3);
                }
            }
        };
        button.setFont(BODY.deriveFont(12f));
        button.setForeground(color);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(4, 0, 5, 0));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** The cross in the corner of a pop-up. */
    static JButton closeButton() {
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                if (getModel().isRollover() || isFocusOwner()) {
                    g.setColor(FIELD);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g.setColor(TEXT);
                g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int from = getWidth() / 2 - 6;
                int to = getWidth() / 2 + 6;
                g.drawLine(from, from, to, to);
                g.drawLine(from, to, to, from);
                g.dispose();
            }
        };
        button.setPreferredSize(new Dimension(34, 34));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setToolTipText(tr("Close"));
        button.getAccessibleContext().setAccessibleName(tr("Close"));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    static JButton playButton(String text) {
        JButton button = new JButton(tr(text)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                boolean hover = getModel().isRollover();
                g.setColor(hover ? ACTIVE_HOVER : ACTIVE);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 10, 10);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD, 18f));
        button.setForeground(TEXT);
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
