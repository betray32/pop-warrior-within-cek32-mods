package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.net.URI;

import static dev.cek32.popwwlauncher.Language.tr;

/** What this is and whose work is in it. */
final class AboutDialog {

    private static final int WIDTH = 420;
    private static final String PROJECT = "https://github.com/betray32/pop-warrior-within-cek32-mods";

    private final JDialog dialog;
    private final JPanel content = new JPanel();

    AboutDialog(Window owner) {
        dialog = new JDialog(owner, "CEK32 Launcher", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setIconImages(AppIcon.images());
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, Theme.ACTIVE),
                BorderFactory.createEmptyBorder(16, 26, 22, 16)));

        JButton close = Theme.closeButton();
        close.addActionListener(e -> dialog.dispose());
        JLabel name = Theme.text(new JLabel("CEK32 Launcher"), Theme.TEXT);
        name.setFont(Theme.BODY.deriveFont(Font.BOLD, 19f));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(name, BorderLayout.CENTER);
        top.add(close, BorderLayout.EAST);
        add(top, 6);

        add(text(tr("A free launcher with fixes and improvements to play Warrior Within on a PC of today."),
                Theme.TEXT), 4);
        add(link(tr("See the project on GitHub"), PROJECT, Theme.ACCENT), 16);

        JLabel title = Theme.text(new JLabel(tr("THANKS TO")), Theme.ACCENT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        add(title, 8);
        credit("Dennis Waldherr (Bytekeeper)", "https://github.com/Bytekeeper/revenant-popww",
                tr("revenant-popww, the fix for modern PCs that everything here is built on."));
        credit("Chris Robinson (kcat)", "https://github.com/kcat/dsoal",
                tr("DSOAL and OpenAL Soft, which bring back the surround sound."));
        credit("Swyter", "https://github.com/Swyter/poptools",
                tr("poptools, which explains how the game's files are made."));
        credit("Xintao Wang (xinntao)", "https://github.com/xinntao/Real-ESRGAN",
                tr("Real-ESRGAN, the AI that improved the textures."));
        content.add(Box.createVerticalStrut(4));
        add(text(tr("Prince of Persia belongs to Ubisoft. Neither Ubisoft nor these authors take part in this "
                + "project."), Theme.MUTED), 0);

        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.getRootPane().setDefaultButton(close);
        dialog.getAccessibleContext().setAccessibleName(tr("About and credits"));
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    JDialog dialog() {
        return dialog;
    }

    private void credit(String who, String address, String what) {
        JButton name = link(who, address, Theme.TEXT);
        name.setFont(Theme.BODY.deriveFont(Font.BOLD, 13f));
        add(name, 0);
        add(text(what, Theme.MUTED), 12);
    }

    private void add(JComponent part, int below) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(part);
        content.add(Box.createVerticalStrut(below));
    }

    private static JLabel text(String text, Color color) {
        JLabel label = LauncherWindow.small("", color);
        // Swing's pixels in HTML are 1.3 times as large.
        label.setText("<html><body style='width:" + WIDTH * 10 / 13 + "px'>" + text + "</body></html>");
        return label;
    }

    private static JButton link(String text, String address, Color color) {
        JButton link = Theme.link(text, color);
        link.setToolTipText(address);
        link.addActionListener(e -> {
            try {
                Desktop.getDesktop().browse(URI.create(address));
            } catch (IOException | UnsupportedOperationException problem) {
                System.err.println("Could not open " + address + ": " + problem);
            }
        });
        return link;
    }
}
