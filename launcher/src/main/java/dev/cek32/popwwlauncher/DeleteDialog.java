package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;

import static dev.cek32.popwwlauncher.Language.tr;

/** Asks twice before a profile is deleted: the button that opens it, then the profile's name typed out. */
final class DeleteDialog {

    private final JDialog dialog;
    private final JTextField typed = new JTextField(20);
    private final JButton delete = Theme.dangerButton("Delete profile");
    private boolean confirmed;

    DeleteDialog(Window owner, String name) {
        dialog = new JDialog(owner, tr("Delete profile"), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, Theme.ACTIVE),
                BorderFactory.createEmptyBorder(22, 26, 20, 26)));

        JLabel title = Theme.text(new JLabel(tr("Delete this profile?")), Theme.TEXT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 19f));
        JLabel who = new JLabel();
        who.putClientProperty("html.disable", true); // the name is the player's text
        who.setText(name);
        Theme.text(who, Theme.ACCENT);
        who.setFont(Theme.BODY.deriveFont(Font.BOLD, 15f));
        add(content, title, 0);
        add(content, who, 8);
        add(content, Theme.text(new JLabel(tr("Its saved game and settings leave the game.")), Theme.MUTED), 12);
        add(content, Theme.text(new JLabel(tr("A copy stays in the backups folder; Restore brings it back.")),
                Theme.MUTED), 2);
        add(content, Theme.text(new JLabel(tr("Type the profile's name to confirm:")), Theme.TEXT), 16);

        typed.setFont(Theme.BODY.deriveFont(14f));
        typed.setBackground(Theme.FIELD);
        typed.setForeground(Theme.TEXT);
        typed.setCaretColor(Theme.TEXT);
        typed.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.FIELD.brighter()),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        typed.setMaximumSize(typed.getPreferredSize());
        typed.getAccessibleContext().setAccessibleName(tr("Name of the profile to delete"));
        typed.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                delete.setEnabled(typed.getText().equals(name));
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                insertUpdate(e);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                insertUpdate(e);
            }
        });
        add(content, typed, 6);

        JButton cancel = Theme.button("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        delete.setEnabled(false);
        delete.addActionListener(e -> {
            confirmed = true;
            dialog.dispose();
        });
        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setOpaque(false);
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(delete);
        add(content, buttons, 20);

        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    private static void add(JPanel content, JComponent part, int above) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(Box.createVerticalStrut(above));
        content.add(part);
    }

    JDialog dialog() {
        return dialog;
    }

    static boolean confirmed(Component parent, String name) {
        DeleteDialog asking = new DeleteDialog(SwingUtilities.getWindowAncestor(parent), name);
        asking.dialog.setVisible(true);
        return asking.confirmed;
    }
}
