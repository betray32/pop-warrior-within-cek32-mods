package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The window. It only collects choices; it does not touch the game. */
public final class LauncherWindow {

    public record Language(String code, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * What the window starts with.
     *
     * @param modsAvailable false when revenant-popww cannot be installed in this game folder
     */
    public record Setup(List<Resolution> resolutions, Resolution selected, Resolution desktop,
                        ScreenStyle style, List<Language> languages, String language,
                        boolean modsAvailable, Set<GameMod> mods) {}

    public record Choice(Resolution resolution, ScreenStyle style, String language, Set<GameMod> mods) {}

    private final JDialog dialog =
            new JDialog((JDialog) null, "Prince of Persia: Warrior Within — CEK32 Launcher", true);
    private final Setup initial;
    private final Map<GameMod, JCheckBox> mods = new EnumMap<>(GameMod.class);
    private final Map<GameMod, JLabel> summaries = new EnumMap<>(GameMod.class);
    private final JLabel modCount = Theme.text(new JLabel(), Theme.MUTED);
    private final JLabel displayNote = small("", Theme.MUTED);
    private final JComboBox<ScreenStyle> styles = Theme.style(new JComboBox<>(ScreenStyle.values()));
    private final JComboBox<Resolution> resolutions;
    private final JComboBox<Language> languages;
    private Choice choice;

    public LauncherWindow(Setup initial, Optional<BufferedImage> cover) {
        this.initial = initial;
        Theme.styleToolTips();
        resolutions = Theme.style(new JComboBox<>(initial.resolutions().toArray(Resolution[]::new)));
        languages = Theme.style(new JComboBox<>(initial.languages().toArray(Language[]::new)));
        JComponent modList = modList();
        styles.setSelectedItem(initial.style());
        resolutions.setSelectedItem(initial.selected());
        initial.languages().stream().filter(l -> l.code().equals(initial.language()))
                .findFirst().ifPresent(languages::setSelectedItem);
        styles.addActionListener(e -> fitResolution());
        resolutions.addActionListener(e -> fitResolution());
        fitResolution();
        refresh();

        JLabel languageNote = small(html(initial.languages().size() > 1
                ? "Uses the translation already in the game. Voices and some PC menus stay in English."
                : "Only English was found in this copy of the game."), Theme.MUTED);

        JPanel settings = new JPanel(new GridLayout(1, 2, 16, 0));
        settings.setOpaque(false);
        settings.add(card("DISPLAY", null, row("Mode", styles), row("Resolution", resolutions), displayNote));
        settings.add(card("GAME", null, row("Text", languages), languageNote));

        JPanel cards = new JPanel(new BorderLayout(0, 16));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 20));
        cards.add(card("MODS", modCount, modList), BorderLayout.CENTER);
        cards.add(settings, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(art(cover), BorderLayout.WEST);
        root.add(cards, BorderLayout.CENTER);

        dialog.setContentPane(root);
        dialog.setIconImages(AppIcon.images());
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
    }

    /** Blocks until the player presses play or closes the window. */
    public Optional<Choice> ask() {
        dialog.setVisible(true);
        return Optional.ofNullable(choice);
    }

    JDialog dialog() {
        return dialog;
    }

    JCheckBox toggle(GameMod mod) {
        return mods.get(mod);
    }

    Choice collect() {
        return new Choice((Resolution) resolutions.getSelectedItem(), (ScreenStyle) styles.getSelectedItem(),
                ((Language) languages.getSelectedItem()).code(), selectedMods());
    }

    /** What the switches say, including those that are waiting for the main fix to be switched on. */
    private Set<GameMod> selectedMods() {
        Set<GameMod> selected = EnumSet.noneOf(GameMod.class);
        mods.forEach((mod, box) -> {
            if (box.isSelected()) {
                selected.add(mod);
            }
        });
        return selected;
    }

    private JComponent modList() {
        JPanel list = new JPanel(new GridBagLayout());
        list.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (GameMod mod : GameMod.values()) {
            JCheckBox box = Theme.style(new JCheckBox(mod.title));
            box.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
            box.setSelected(initial.mods().contains(mod));
            box.addItemListener(e -> refresh());
            mods.put(mod, box);
            // The parts of the main fix are indented below it.
            c.insets = new Insets(5, mod == GameMod.REVENANT ? 0 : 28, 5, 0);
            list.add(modRow(mod, box), c);
        }
        return list;
    }

    private JComponent modRow(GameMod mod, JCheckBox box) {
        String summary = mod == GameMod.REVENANT && !initial.modsAvailable()
                ? "Not available: another version of this fix is in the game folder." : mod.summary;
        JLabel author = small(mod.author == null ? "" : mod.author, Theme.MUTED);
        JLabel text = small(summary, Theme.TEXT);
        box.getAccessibleContext().setAccessibleDescription(summary);

        summaries.put(mod, text);

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.add(box, BorderLayout.WEST);
        top.add(author, BorderLayout.EAST);
        JPanel row = new JPanel(new BorderLayout(0, 1));
        row.setOpaque(false);
        // Lines up with the mod name, after the switch.
        text.setBorder(BorderFactory.createEmptyBorder(0, 48, 0, 0));
        row.add(top, BorderLayout.NORTH);
        row.add(text, BorderLayout.CENTER);
        for (JComponent part : List.of(row, top, box, author, text)) {
            part.setToolTipText(mod.tooltip());
        }
        return row;
    }

    /** Everything but the language depends on the main fix. */
    private void refresh() {
        if (mods.size() < GameMod.values().length) {
            return;
        }
        JCheckBox main = mods.get(GameMod.REVENANT);
        main.setEnabled(initial.modsAvailable());
        boolean active = main.isEnabled() && main.isSelected();
        mods.forEach((mod, box) -> {
            if (mod != GameMod.REVENANT) {
                box.setEnabled(active);
                summaries.get(mod).setForeground(active ? Theme.TEXT : Theme.MUTED);
            }
        });
        styles.setEnabled(active);
        resolutions.setEnabled(active);
        displayNote.setText(html(active
                ? "Fullscreen starts at your desktop resolution unless you pick another."
                : "Needs Modern PC fix. The game's own launcher and options are used instead."));
        modCount.setText(active ? selectedMods().size() + " of " + mods.size() + " on" : "All off");
    }

    private void fitResolution() {
        ScreenStyle style = (ScreenStyle) styles.getSelectedItem();
        Resolution current = (Resolution) resolutions.getSelectedItem();
        Resolution fitted = style.fit(current, initial.desktop(), initial.resolutions());
        if (!fitted.equals(current)) {
            resolutions.setSelectedItem(fitted);
        }
    }

    private static JLabel small(String text, java.awt.Color color) {
        JLabel label = Theme.text(new JLabel(text), color);
        label.setFont(Theme.BODY.deriveFont(12f));
        return label;
    }

    private static String html(String text) {
        return "<html><body style='width:185px'>" + text + "</body></html>";
    }

    private static JComponent row(String text, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JLabel label = Theme.text(new JLabel(text), Theme.MUTED);
        label.setLabelFor(field);
        label.setPreferredSize(new Dimension(72, 32));
        field.setPreferredSize(new Dimension(170, 32));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static JComponent card(String title, JLabel note, JComponent... rows) {
        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.CARD);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 0);
        JLabel name = Theme.text(new JLabel(title), Theme.ACCENT);
        name.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(name, BorderLayout.WEST);
        if (note != null) {
            note.setFont(Theme.BODY.deriveFont(12f));
            heading.add(note, BorderLayout.EAST);
        }
        heading.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.FIELD.brighter()),
                BorderFactory.createEmptyBorder(0, 0, 6, 0)));
        card.add(heading, c);
        c.insets = new Insets(4, 0, 4, 0);
        for (JComponent row : rows) {
            card.add(row, c);
        }
        c.weighty = 1;
        card.add(Box.createGlue(), c);
        return card;
    }

    /**
     * The play button sits at the bottom of the artwork, on the left: Steam shows its overlay message in
     * the bottom right corner. Closing the window or pressing Escape leaves without playing.
     */
    private JComponent art(Optional<BufferedImage> cover) {
        JButton play = Theme.playButton("PLAY");
        play.setIcon(Theme.triangle(Theme.ON_ACCENT, true));
        play.setIconTextGap(12);
        play.setPreferredSize(new Dimension(ArtPanel.WIDTH - 60, 54));
        play.addActionListener(e -> {
            choice = collect();
            dialog.dispose();
        });
        dialog.getRootPane().setDefaultButton(play);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        ArtPanel art = new ArtPanel(cover);
        GridBagConstraints c = new GridBagConstraints();
        c.weighty = 1;
        c.anchor = GridBagConstraints.SOUTH;
        c.insets = new Insets(0, 0, 20, 0);
        art.add(play, c);
        return art;
    }
}
