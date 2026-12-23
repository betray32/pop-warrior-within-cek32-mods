package dev.cek32.popwwlauncher;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import java.awt.BorderLayout;
import java.awt.Desktop;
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

/** The tab for saved games. Its buttons act at once, without waiting for PLAY. */
final class SavesPage {

    private static final int SHOWN = 5;
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    private final SaveGames saves;
    private final JPanel profiles = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel result = LauncherWindow.small("", Theme.TEXT);
    private final JButton export = Theme.button("Export…");

    private SavesPage(SaveGames saves) {
        this.saves = saves;
    }

    static JComponent create(SaveGames saves) {
        return new SavesPage(saves).build();
    }

    private JComponent build() {
        JButton restore = Theme.button("Restore…");
        export.addActionListener(e -> export());
        restore.addActionListener(e -> restore());
        JButton folder = Theme.button("Open folder");
        folder.addActionListener(e -> openFolder());

        profiles.setOpaque(false);
        result.setVisible(false);
        list();
        return LauncherWindow.stack(
                LauncherWindow.card("YOUR SAVED GAMES", List.of(profiles, buttons(export, restore), result)),
                LauncherWindow.card("AUTOMATIC BACKUPS", List.of(
                        LauncherWindow.small("Steam does not save this game in its cloud. The launcher keeps the "
                                + "last " + SaveGames.KEPT + " copies.", Theme.MUTED),
                        LauncherWindow.small("A copy is made before and after you play, when something changed.",
                                Theme.MUTED),
                        buttons(folder))));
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
            for (SaveGames.Profile profile : found.stream().limit(SHOWN).toList()) {
                JPanel row = new JPanel(new BorderLayout(12, 0));
                row.setOpaque(false);
                row.add(Theme.text(new JLabel(profile.name()), Theme.TEXT), BorderLayout.CENTER);
                row.add(LauncherWindow.small("Last saved " + WHEN.format(profile.saved()), Theme.MUTED),
                        BorderLayout.EAST);
                profiles.add(row);
            }
            if (found.size() > SHOWN) {
                profiles.add(LauncherWindow.small("and " + (found.size() - SHOWN) + " more", Theme.MUTED));
            }
            if (found.isEmpty()) {
                profiles.add(LauncherWindow.small("No saved games yet. Restore a backup, or start playing.",
                        Theme.MUTED));
            }
            export.setEnabled(!found.isEmpty());
        } catch (IOException e) {
            profiles.add(LauncherWindow.small("The saved games could not be read.", Theme.MUTED));
            export.setEnabled(false);
        }
        profiles.revalidate();
        profiles.repaint();
    }

    private void export() {
        JFileChooser chooser = chooser("Export saved games");
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), "PoPWW-saves-" + LocalDate.now() + ".zip"));
        if (chooser.showSaveDialog(profiles.getTopLevelAncestor()) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path chosen = chooser.getSelectedFile().toPath();
        String name = chosen.getFileName().toString();
        Path zip = name.toLowerCase(Locale.ROOT).endsWith(".zip") ? chosen : chosen.resolveSibling(name + ".zip");
        if (Files.exists(zip) && !confirm(zip.getFileName() + " already exists. Replace it?")) {
            return;
        }
        try {
            saves.export(zip);
            say("Exported to " + zip.getFileName());
        } catch (IOException e) {
            fail("Could not export", e);
        }
    }

    private void restore() {
        JFileChooser chooser = chooser("Restore saved games");
        if (chooser.showOpenDialog(profiles.getTopLevelAncestor()) != JFileChooser.APPROVE_OPTION
                || !confirm("Profiles with the same name will be replaced by the ones in the backup.\n"
                        + "Your current saves are copied to the backups folder first. Continue?")) {
            return;
        }
        try {
            saves.restore(chooser.getSelectedFile().toPath());
            list();
            say("Saved games restored.");
        } catch (IOException e) {
            fail("Could not restore", e);
        }
    }

    private void openFolder() {
        try {
            Files.createDirectories(saves.backups());
            Desktop.getDesktop().open(saves.backups().toFile());
        } catch (IOException | UnsupportedOperationException e) {
            say("The folder is " + saves.backups());
        }
    }

    private static JFileChooser chooser(String title) {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getDefaultDirectory());
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Backup of saved games (*.zip)", "zip"));
        return chooser;
    }

    private boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(profiles.getTopLevelAncestor(), question, "CEK32 Launcher",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void say(String text) {
        result.setText(text);
        result.setVisible(true);
    }

    private void fail(String what, IOException e) {
        JOptionPane.showMessageDialog(profiles.getTopLevelAncestor(), what + ".\n" + e.getMessage(),
                "CEK32 Launcher", JOptionPane.ERROR_MESSAGE);
    }
}
