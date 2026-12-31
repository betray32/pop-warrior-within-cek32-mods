package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static dev.cek32.popwwlauncher.Language.tr;

/** Asks where the game is. The drives are searched meanwhile, and what turns up is offered. */
final class GameFolderDialog {

    private static final int WIDTH = 680;

    private final JDialog dialog = new JDialog((JDialog) null, "CEK32 Launcher", true);
    private final DefaultComboBoxModel<Path> folders = new DefaultComboBoxModel<>();
    private final JLabel status = LauncherWindow.small("Searching your drives…", Theme.MUTED);
    private final JButton use = Theme.dangerButton("Use this folder");
    private final SwingWorker<Void, Path> search;
    /** Until the player touches the list, the best find is shown. */
    private boolean touched;
    private Path chosen;

    /**
     * @param likely the folder known already, if any
     * @param finder looks for games and hands over each one; runs in the background
     */
    GameFolderDialog(Optional<Path> likely, Consumer<Consumer<Path>> finder) {
        dialog.setUndecorated(true);
        dialog.setIconImages(AppIcon.images());
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, Theme.ACTIVE),
                BorderFactory.createEmptyBorder(22, 26, 20, 26)));

        JLabel title = Theme.text(new JLabel(tr("Where is Warrior Within installed?")), Theme.TEXT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 19f));
        add(content, title, 0);
        add(content, Theme.text(new JLabel(tr(
                "The fixes are put into the game in this folder right away. You can change it later.")),
                Theme.MUTED), 4);

        JComboBox<Path> list = Theme.style(new JComboBox<>(folders));
        list.getAccessibleContext().setAccessibleName(tr("Folder of the game"));
        list.addActionListener(e -> use.setEnabled(folders.getSelectedItem() != null));
        list.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                touched = true;
            }

            @Override
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}

            @Override
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });
        JButton browse = Theme.button("Browse…");
        browse.addActionListener(e -> browse());
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        list.setPreferredSize(new Dimension(100, 36));
        row.add(list, BorderLayout.CENTER);
        row.add(browse, BorderLayout.EAST);
        add(content, row, 18);
        add(content, status, 8);

        JButton cancel = Theme.button("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        use.setEnabled(false);
        use.addActionListener(e -> {
            chosen = (Path) folders.getSelectedItem();
            dialog.dispose();
        });
        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setOpaque(false);
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(use);
        add(content, buttons, 20);

        dialog.getRootPane().setDefaultButton(use);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        likely.filter(GameLocator::isGame).ifPresent(this::offer);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setSize(Math.max(WIDTH, dialog.getWidth()), dialog.getHeight());
        dialog.setLocationRelativeTo(null);

        search = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                finder.accept(this::publish);
                return null;
            }

            @Override
            protected void process(List<Path> found) {
                found.forEach(GameFolderDialog.this::offer);
                status.setText(tr("Found the game. Still searching your other drives…"));
            }

            @Override
            protected void done() {
                Spinner.turn(status, false);
                if (isCancelled()) {
                    return; // the line below the list already says why
                }
                int count = folders.getSize();
                status.setText(count == 0 ? tr("The game was not found. Press Browse and choose its folder.")
                        : count == 1 ? tr("Found the game. If this is the right folder, go ahead.") : tr("Found %d folders. Choose one from the list.", count));
            }
        };
    }

    /** Empty when the player cancelled. */
    Optional<Path> ask() {
        Spinner.turn(status, true);
        search.execute();
        dialog.setVisible(true);
        search.cancel(true);
        return Optional.ofNullable(chosen);
    }

    String said() {
        return status.getText();
    }

    JDialog dialog() {
        return dialog;
    }

    /** For the preview: how it looks before the search ends. */
    void searching() {
        status.setText(tr("Searching your drives…"));
        Spinner.turn(status, true);
    }

    /** For the preview: runs the search to its end without showing the window. */
    void searchNow() throws Exception {
        search.execute();
        search.get();
    }

    private void offer(Path folder) {
        for (int i = 0; i < folders.getSize(); i++) {
            if (folders.getElementAt(i).toString().equalsIgnoreCase(folder.toString())) {
                return;
            }
        }
        Object before = folders.getSelectedItem();
        folders.addElement(folder);
        folders.setSelectedItem(before == null && !touched ? folder : before);
        use.setEnabled(folders.getSelectedItem() != null);
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(tr("Choose the folder of Warrior Within"));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (folders.getSelectedItem() instanceof Path current) {
            chooser.setSelectedFile(current.toFile());
        }
        if (chooser.showOpenDialog(dialog) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        choose(chooser.getSelectedFile().toPath());
    }

    /** Takes the folder the player picked, or says why not. */
    void choose(Path picked) {
        Path folder = GameLocator.folderOf(picked);
        if (!GameLocator.isGame(folder)) {
            search.cancel(true);
            status.setForeground(Theme.ACCENT);
            status.setText(tr("That folder has no POP2.EXE and PrinceOfPersia.exe. Choose another one."));
            return;
        }
        touched = true;
        status.setForeground(Theme.MUTED);
        if (search.isDone()) {
            status.setText(tr("Found the game. If this is the right folder, go ahead."));
        }
        offer(folder);
        for (int i = 0; i < folders.getSize(); i++) {
            if (folders.getElementAt(i).toString().equalsIgnoreCase(folder.toString())) {
                folders.setSelectedItem(folders.getElementAt(i));
            }
        }
    }

    private static void add(JPanel content, JComponent part, int above) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(Box.createVerticalStrut(above));
        content.add(part);
    }
}
