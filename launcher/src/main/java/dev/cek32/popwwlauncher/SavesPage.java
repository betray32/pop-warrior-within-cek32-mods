package dev.cek32.popwwlauncher;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static dev.cek32.popwwlauncher.Language.tr;

/** The tab for saved games and the configuration. Its buttons act at once, without waiting for PLAY. */
final class SavesPage {

    /** Room for this many profiles; with more, the list scrolls. */
    private static final int SHOWN = 2;
    private static final int ROW = 40;
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    private final SaveGames saves;
    private final ConfigBackup config;
    private final LauncherWindow window;
    private final JPanel profiles = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JScrollPane list = Theme.scroll(profiles);
    private final JLabel result = LauncherWindow.small("", Theme.TEXT);
    private final JLabel configResult = LauncherWindow.small("", Theme.TEXT);
    private final JButton export = Theme.button("Export…");

    private SavesPage(SaveGames saves, ConfigBackup config, LauncherWindow window) {
        this.saves = saves;
        this.config = config;
        this.window = window;
    }

    static JComponent create(SaveGames saves, ConfigBackup config, LauncherWindow window) {
        return new SavesPage(saves, config, window).build();
    }

    private JComponent build() {
        JButton restore = Theme.button("Restore…");
        export.addActionListener(e -> export());
        restore.addActionListener(e -> restore());
        JButton folder = Theme.button("Open folder");
        folder.addActionListener(e -> openFolder());
        JButton exportConfig = Theme.button("Export…");
        exportConfig.getAccessibleContext().setAccessibleName(tr("Export the configuration"));
        exportConfig.addActionListener(e -> exportConfig());
        JButton restoreConfig = Theme.button("Restore…");
        restoreConfig.getAccessibleContext().setAccessibleName(tr("Restore the configuration"));
        restoreConfig.addActionListener(e -> restoreConfig());

        profiles.setOpaque(false);
        list();
        return LauncherWindow.stack(
                LauncherWindow.card("YOUR SAVED GAMES", List.of(list, with(result, export, restore))),
                LauncherWindow.card("CONFIGURATION", List.of(
                        LauncherWindow.small("Your mods, screen settings and the game's options, in one file.",
                                Theme.MUTED),
                        with(configResult, exportConfig, restoreConfig))),
                LauncherWindow.card("AUTOMATIC BACKUPS", List.of(
                        LauncherWindow.small("When you play, the launcher copies your saves and configuration if they "
                                + "changed.", Theme.MUTED),
                        beside(LauncherWindow.small(tr("It keeps the last %d of each. Steam has no cloud saves for "
                                + "this game.", SaveGames.KEPT), Theme.MUTED), folder))),
                window.folderCard());
    }

    private static JPanel beside(JLabel text, JButton button) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(text, BorderLayout.CENTER);
        row.add(button, BorderLayout.EAST);
        return row;
    }

    /** The buttons, and beside them what came of pressing one. */
    private static JPanel with(JLabel result, JButton... buttons) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.add(buttons(buttons), BorderLayout.WEST);
        row.add(result, BorderLayout.CENTER);
        return row;
    }

    private static JPanel buttons(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (JButton button : buttons) {
            JPanel gap = new JPanel(new BorderLayout());
            gap.setOpaque(false);
            gap.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 10));
            gap.add(button);
            row.add(gap);
        }
        return row;
    }

    private void list() {
        profiles.removeAll();
        try {
            List<SaveGames.Profile> found = saves.profiles();
            for (SaveGames.Profile profile : found) {
                JPanel row = new JPanel(new BorderLayout(12, 0));
                row.setOpaque(false);
                row.add(Theme.text(new JLabel(profile.name()), Theme.TEXT), BorderLayout.CENTER);
                JButton delete = Theme.button("Delete…");
                delete.getAccessibleContext().setAccessibleName(tr("Delete the profile %s", profile.name()));
                delete.addActionListener(e -> delete(profile.name()));
                JPanel end = new JPanel(new BorderLayout(12, 0));
                end.setOpaque(false);
                end.add(LauncherWindow.small(tr("Last saved %s",
                        WHEN.withLocale(Language.current().locale).format(profile.saved())), Theme.MUTED));
                end.add(delete, BorderLayout.EAST);
                row.add(end, BorderLayout.EAST);
                profiles.add(row);
            }
            if (found.isEmpty()) {
                profiles.add(LauncherWindow.small("No saved games yet. Restore a backup, or start playing.",
                        Theme.MUTED));
            }
            export.setEnabled(!found.isEmpty());
            list.setPreferredSize(found.size() > SHOWN ? new Dimension(0, SHOWN * ROW + ROW / 2) : null);
            list.setMinimumSize(list.getPreferredSize());
        } catch (IOException e) {
            profiles.add(LauncherWindow.small("The saved games could not be read.", Theme.MUTED));
            export.setEnabled(false);
        }
        list.revalidate();
        list.repaint();
    }

    private void export() {
        Path zip = target(chooser("Export saved games", "zip"), "PoPWW-saves-", ".zip");
        if (zip == null) {
            return;
        }
        try {
            saves.export(zip);
            say(result, tr("Exported to %s", zip.getFileName()));
        } catch (IOException e) {
            fail("Could not export", e);
        }
    }

    private void exportConfig() {
        Path file = target(chooser("Export the configuration", "properties"), "PoPWW-config-", ".properties");
        if (file == null) {
            return;
        }
        try {
            config.export(window.collect(), file);
            say(configResult, tr("Exported to %s", file.getFileName()));
        } catch (IOException e) {
            fail("Could not export", e);
        }
    }

    private void restoreConfig() {
        JFileChooser chooser = chooser("Restore the configuration", "properties");
        if (chooser.showOpenDialog(profiles.getTopLevelAncestor()) != JFileChooser.APPROVE_OPTION
                || !confirm("Restore the configuration?",
                        tr("Your mods, screen settings and the game's options will be replaced.") + "\n"
                        + tr("The current ones are copied to the backups folder first."), "Restore")) {
            return;
        }
        try {
            // The window comes back with the restored settings.
            window.leave(config.restore(chooser.getSelectedFile().toPath(), window.collect())
                    ? LauncherWindow.Next.FIX_ON : LauncherWindow.Next.FIX_OFF);
        } catch (IOException e) {
            fail("Could not restore", e);
        }
    }

    /** The file to write, or null when the player changed their mind. */
    private Path target(JFileChooser chooser, String name, String ending) {
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), name + LocalDate.now() + ending));
        if (chooser.showSaveDialog(profiles.getTopLevelAncestor()) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path chosen = chooser.getSelectedFile().toPath();
        String typed = chosen.getFileName().toString();
        Path file = typed.toLowerCase(Locale.ROOT).endsWith(ending) ? chosen : chosen.resolveSibling(typed + ending);
        return Files.exists(file) && !confirm("Replace the file?", tr("%s already exists.", file.getFileName()),
                "Replace") ? null : file;
    }

    private void restore() {
        JFileChooser chooser = chooser("Restore saved games", "zip");
        if (chooser.showOpenDialog(profiles.getTopLevelAncestor()) != JFileChooser.APPROVE_OPTION
                || !confirm("Restore the saved games?",
                        tr("Profiles with the same name will be replaced by the ones in the backup.") + "\n"
                        + tr("Your current saves are copied to the backups folder first."), "Restore")) {
            return;
        }
        try {
            saves.restore(chooser.getSelectedFile().toPath());
            list();
            say(result, "Saved games restored.");
        } catch (IOException e) {
            fail("Could not restore", e);
        }
    }

    private void delete(String name) {
        if (!DeleteDialog.confirmed(profiles, name)) {
            return;
        }
        try {
            saves.delete(name);
            say(result, "Profile deleted. To bring it back, restore the backup in the backups folder.");
        } catch (IOException e) {
            fail("Could not delete", e);
        }
        list();
    }

    private void openFolder() {
        try {
            Files.createDirectories(folder());
            Desktop.getDesktop().open(folder().toFile());
        } catch (IOException | UnsupportedOperationException e) {
            say(result, tr("The folder is %s", folder()));
        }
    }

    /** Holds the folders of both kinds of backup. */
    private Path folder() {
        return saves.backups().getParent();
    }

    private static JFileChooser chooser(String title, String ending) {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getDefaultDirectory());
        chooser.setDialogTitle(tr(title));
        chooser.setFileFilter(new FileNameExtensionFilter(tr("Backup") + " (*." + ending + ")", ending));
        return chooser;
    }

    private boolean confirm(String title, String message, String action) {
        return MessageDialog.confirmed(SwingUtilities.getWindowAncestor(profiles), title, message, action);
    }

    private static void say(JLabel place, String text) {
        // Two lines fit beside the buttons, so that nothing below moves.
        place.setText("<html><body style='width:245px'>" + tr(text).replace("&", "&amp;").replace("<", "&lt;")
                + "</body></html>");
    }

    private void fail(String what, IOException e) {
        MessageDialog.show(SwingUtilities.getWindowAncestor(profiles), what, MessageDialog.reason(e));
    }
}
