package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;

import static dev.cek32.popwwlauncher.Language.tr;

/** A question or an error, in the look of the window. */
final class MessageDialog {

    private static final int WIDTH = 400;

    private final JDialog dialog;
    private boolean confirmed;

    /** @param action what the button that goes ahead says, or null when there is nothing to decide */
    MessageDialog(Window owner, String title, String message, String action) {
        dialog = new JDialog(owner, "CEK32 Launcher", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setIconImages(AppIcon.images());
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, Theme.ACTIVE),
                BorderFactory.createEmptyBorder(22, 26, 20, 26)));

        JLabel name = Theme.text(new JLabel(tr(title)), Theme.TEXT);
        name.setFont(Theme.BODY.deriveFont(Font.BOLD, 19f));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(name);
        content.add(Box.createVerticalStrut(10));

        JTextArea text = Theme.text(new JTextArea(message), Theme.MUTED);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setBorder(null);
        text.setSize(WIDTH, Short.MAX_VALUE);
        Dimension size = new Dimension(WIDTH, text.getPreferredSize().height);
        text.setPreferredSize(size);
        text.setMaximumSize(size);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(text);
        content.add(Box.createVerticalStrut(20));

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(Box.createHorizontalGlue());
        JButton leave = Theme.button(action == null ? "Close" : "Cancel");
        leave.addActionListener(e -> dialog.dispose());
        buttons.add(leave);
        if (action != null) {
            JButton go = Theme.dangerButton(action);
            go.addActionListener(e -> {
                confirmed = true;
                dialog.dispose();
            });
            buttons.add(Box.createHorizontalStrut(10));
            buttons.add(go);
        }
        content.add(buttons);

        // Enter does the harmless thing.
        dialog.getRootPane().setDefaultButton(leave);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getAccessibleContext().setAccessibleDescription(message);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    JDialog dialog() {
        return dialog;
    }

    static boolean confirmed(Window owner, String title, String message, String action) {
        MessageDialog asking = new MessageDialog(owner, title, message, action);
        asking.dialog.setVisible(true);
        return asking.confirmed;
    }

    static void show(Window owner, String title, String message) {
        confirmed(owner, title, message, null);
    }
}
