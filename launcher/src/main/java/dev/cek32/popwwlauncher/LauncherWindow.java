package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;

import static dev.cek32.popwwlauncher.Language.tr;

/** The window. It only collects choices; only the tab for backups touches the game's files. */
public final class LauncherWindow {

    static final int MARGIN = 32;
    private static final int PAGE_WIDTH = 610;
    private static final int HEIGHT = 680; // fits a laptop of 1080 lines at 150%
    /** Between cards. */
    static final int GAP = 12;
    /** Few players need to touch these; they are among the options they belong to. */
    private static final Set<GameMod> ELSEWHERE =
            EnumSet.of(GameMod.INVERT_CAMERA, GameMod.EAX, GameMod.FIRST_BOSS_VIDEO);

    /**
     * What the window starts with.
     *
     * @param modsAvailable false when revenant-popww cannot be installed in this game folder
     * @param padStatus     says how the connected pad is doing; slow
     * @param language      told when the player changes it
     * @param options       current values from the player's profile; empty when there is none yet
     */
    public record Setup(List<Resolution> resolutions, Resolution selected, Resolution desktop,
                        ScreenStyle style,
                        boolean modsAvailable, Set<GameMod> mods, Map<GameOption, Integer> options, SaveGames saves,
                        PadChoice pad, Function<PadChoice, ControllersPage.Status> padStatus,
                        ConfigBackup config, Path gameDir, boolean textures,
                        Consumer<Language> language) {}

    /** @param changedOptions only those the player moved away from their current value */
    public record Choice(Resolution resolution, ScreenStyle style, Set<GameMod> mods,
                         Map<GameOption, Integer> changedOptions, PadChoice pad) {}

    private final JDialog dialog =
            new JDialog((JDialog) null, "Prince of Persia: Warrior Within — CEK32 Launcher", true);
    private final Setup initial;
    private final Map<GameMod, JCheckBox> mods = new EnumMap<>(GameMod.class);
    private final Map<GameMod, JLabel> summaries = new EnumMap<>(GameMod.class);
    private final Map<GameOption, IntSupplier> options = new EnumMap<>(GameOption.class);
    private final Map<String, JToggleButton> tabs = new LinkedHashMap<>();
    private final CardLayout pageLayout = new CardLayout();
    private JPanel pages;
    private final JLabel status = small("", Theme.TEXT);
    private final JLabel displayNote = small("", Theme.MUTED);
    private final JLabel modsNote = small("", Theme.MUTED);
    private final JLabel padNote = small("", Theme.MUTED);
    private final JComboBox<ScreenStyle> styles = Theme.style(new JComboBox<>(ScreenStyle.values()));
    private final JComboBox<Resolution> resolutions;
    private final Optional<BufferedImage> cover;
    /** What the switches and options show when the window is built, also again in another language. */
    private Set<GameMod> shownMods;
    private final Map<GameOption, Integer> shownOptions = new EnumMap<>(GameOption.class);
    private PadChoice pad;
    /** Without the main fix these do nothing. */
    private final List<JComponent> padButtons = new ArrayList<>();
    private String page = "Mods";
    private Choice choice;
    private Next next = Next.CLOSE;

    /** What to do once the window is gone. */
    enum Next { CLOSE, PLAY, CHOOSE_FOLDER, FIX_ON, FIX_OFF }

    public LauncherWindow(Setup initial, Optional<BufferedImage> cover) {
        this.initial = initial;
        this.cover = cover;
        shownMods = initial.mods();
        pad = initial.pad();
        shownOptions.putAll(initial.options());
        Theme.styleToolTips();
        resolutions = Theme.style(new JComboBox<>(initial.resolutions().toArray(Resolution[]::new)));
        styles.setSelectedItem(initial.style());
        resolutions.setSelectedItem(initial.selected());
        styles.addActionListener(e -> refresh());
        resolutions.addActionListener(e -> refresh());
        build();

        dialog.setIconImages(AppIcon.images());
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
    }

    private void build() {
        mods.clear();
        summaries.clear();
        options.clear();
        tabs.clear();
        padButtons.clear();
        pages = clear(new JPanel(pageLayout));
        JPanel bar = clear(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        ButtonGroup group = new ButtonGroup();
        addPage(bar, group, "Mods", modsPage());
        addPage(bar, group, "Graphics", graphicsPage());
        addPage(bar, group, "Game and sound", gamePage());
        addPage(bar, group, "Controllers", controllersPage());
        addPage(bar, group, "Files and backups", SavesPage.create(initial.saves(), initial.config(), this));
        show(page);
        refresh();

        JPanel right = clear(new JPanel(new BorderLayout(0, 14)));
        right.setBorder(BorderFactory.createEmptyBorder(24, 0, 28, 28));
        right.setPreferredSize(new Dimension(PAGE_WIDTH + 28, HEIGHT));
        right.add(bar, BorderLayout.NORTH);
        right.add(pages, BorderLayout.CENTER);

        ArtPanel root = new ArtPanel(cover);
        root.add(hero(), BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);

        dialog.setContentPane(root);
    }

    /** Builds the window again in the other language, with everything the player had changed in it. */
    void use(Language language) {
        Language.use(language);
        shownMods = selectedMods();
        options.forEach((option, value) -> shownOptions.put(option, value.getAsInt()));
        build();
        dialog.validate();
        dialog.repaint();
        initial.language().accept(language);
    }

    private JComponent languages() {
        JPanel both = Theme.segments(new Color(13, 14, 17, 200)); // it lies on the artwork
        ButtonGroup group = new ButtonGroup();
        for (Language language : Language.values()) {
            JToggleButton button = Theme.segment(language.title);
            button.setSelected(language == Language.current());
            button.addActionListener(e -> {
                if (language != Language.current()) {
                    Spinner.cover(dialog.getRootPane(), tr("Changing the language…"), () -> use(language));
                }
            });
            group.add(button);
            both.add(button);
        }
        return both;
    }

    /** Blocks until the player presses play or closes the window. */
    public Optional<Choice> ask() {
        dialog.setVisible(true);
        return Optional.ofNullable(choice);
    }

    JDialog dialog() {
        return dialog;
    }

    Next next() {
        return next;
    }

    /** Closes the window, to come back with other settings. */
    void leave(Next next) {
        this.next = next;
        dialog.dispose();
    }

    void show(String page) {
        this.page = page;
        tabs.get(page).setSelected(true);
        pageLayout.show(pages, page);
    }

    Choice collect() {
        Map<GameOption, Integer> changed = new EnumMap<>(GameOption.class);
        options.forEach((option, value) -> {
            if (value.getAsInt() != initial.options().get(option)) {
                changed.put(option, value.getAsInt());
            }
        });
        return new Choice((Resolution) resolutions.getSelectedItem(), (ScreenStyle) styles.getSelectedItem(),
                selectedMods(), changed, pad);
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

    private void addPage(JPanel bar, ButtonGroup group, String name, JComponent page) {
        JToggleButton tab = Theme.tab(name);
        tab.addActionListener(e -> show(name));
        group.add(tab);
        bar.add(tab);
        tabs.put(name, tab);
        pages.add(page, name);
    }

    private JComponent modsPage() {
        List<JComponent> rows = new ArrayList<>();
        for (GameMod mod : GameMod.values()) {
            if (ELSEWHERE.contains(mod)) {
                continue;
            }
            JComponent row = modRow(mod, modSwitch(mod));
            if (mod == GameMod.TEXTURES && !initial.textures()) {
                continue; // there are none beside the launcher
            }
            // The parts of the main fix are indented below it.
            row.setBorder(BorderFactory.createEmptyBorder(2, mod == GameMod.REVENANT ? 0 : 28, 2, 0));
            rows.add(row);
        }
        if (!initial.textures()) {
            rows.add(small("Improved textures are not installed. The project's page explains how to add them.",
                    Theme.MUTED));
        }
        rows.add(modsNote);
        return stack(card("CHOOSE YOUR IMPROVEMENTS", rows));
    }

    private JCheckBox modSwitch(GameMod mod) {
        JCheckBox box = Theme.style(new JCheckBox(tr(mod.title)));
        box.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        box.setSelected(shownMods.contains(mod));
        box.addItemListener(e -> refresh());
        mods.put(mod, box);
        return box;
    }

    private JComponent modRow(GameMod mod, JCheckBox box) {
        String summary = mod == GameMod.REVENANT && !initial.modsAvailable()
                ? "Not available: another version of this fix is in the game folder." : mod.summary;
        JLabel text = small(summary, Theme.TEXT);
        box.getAccessibleContext().setAccessibleDescription(tr(summary));
        summaries.put(mod, text);

        JPanel top = clear(new JPanel(new BorderLayout()));
        top.add(box, BorderLayout.WEST);
        JPanel row = clear(new JPanel(new BorderLayout(0, 1)));
        // Lines up with the mod name, after the switch.
        text.setBorder(BorderFactory.createEmptyBorder(0, 48, 0, 0));
        row.add(top, BorderLayout.NORTH);
        row.add(text, BorderLayout.CENTER);
        for (JComponent part : List.of(row, top, box, text)) {
            part.setToolTipText(mod.tooltip());
        }
        return row;
    }

    private JComponent graphicsPage() {
        List<JComponent> picture = new ArrayList<>(optionRows(GameOption.Tab.GRAPHICS));
        picture.add(note());
        return stack(card("SCREEN", List.of(row("Mode", styles), row("Resolution", resolutions), displayNote)),
                card("QUALITY AND PICTURE", picture));
    }

    private JComponent gamePage() {
        List<JComponent> game = optionRows(GameOption.Tab.GAME);
        game.add(note());
        // Below the note, because the game has no such option.
        game.add(row(GameMod.FIRST_BOSS_VIDEO.title, modField(GameMod.FIRST_BOSS_VIDEO, "Play it", "Skip it")));
        List<JComponent> sound = new ArrayList<>(optionRows(GameOption.Tab.SOUND));
        sound.add(row(GameMod.EAX.title, modField(GameMod.EAX, "On", "Off")));
        sound.add(small("Language: in Steam, right-click the game, Properties, General.", Theme.MUTED));
        return stack(card("GAMEPLAY AND CONTROLS", game), card("SOUND AND SUBTITLES", sound));
    }

    private JComponent controllersPage() {
        List<JComponent> rows = new ArrayList<>();
        rows.add(row(GameMod.INVERT_CAMERA.title, modField(GameMod.INVERT_CAMERA, "Inverted", "Normal")));
        rows.addAll(optionRows(GameOption.Tab.PAD));
        return ControllersPage.create(pad, initial.padStatus(), chosen -> pad = chosen, rows, padButtons, padNote);
    }

    JComponent folderCard() {
        JLabel folder = small("", Theme.TEXT);
        folder.putClientProperty("html.disable", true);
        folder.setText(initial.gameDir().toString());
        folder.setToolTipText(initial.gameDir().toString());
        folder.setPreferredSize(new Dimension(410, 20));
        JButton change = Theme.button("Change…");
        change.getAccessibleContext().setAccessibleName(tr("Change the folder of the game"));
        change.addActionListener(e -> leave(Next.CHOOSE_FOLDER));
        JPanel row = clear(new JPanel(new BorderLayout(12, 0)));
        row.add(folder, BorderLayout.CENTER);
        row.add(change, BorderLayout.EAST);
        return card("GAME FOLDER", List.of(row));
    }

    private JLabel note() {
        return small(initial.options().isEmpty()
                ? "Start the game once and create a profile. After that you can change these here."
                : "The same options as in the game's menus. They apply to all your profiles.", Theme.MUTED);
    }

    private List<JComponent> optionRows(GameOption.Tab tab) {
        List<JComponent> rows = new ArrayList<>();
        for (GameOption option : GameOption.values()) {
            if (option.tab == tab) {
                rows.add(row(option.title, field(option)));
            }
        }
        return rows;
    }

    /** The game has no such option, so it is one of ours, but it looks like the game's around it. */
    private JComponent modField(GameMod mod, String on, String off) {
        JCheckBox box = modSwitch(mod);
        JComboBox<String> combo = Theme.style(new JComboBox<>(new String[] {tr(on), tr(off)}));
        combo.setSelectedIndex(box.isSelected() ? 0 : 1);
        combo.addActionListener(e -> box.setSelected(combo.getSelectedIndex() == 0));
        box.addPropertyChangeListener("enabled", e -> combo.setEnabled(box.isEnabled()));
        combo.setToolTipText(mod.tooltip());
        return combo;
    }

    private JComponent field(GameOption option) {
        Integer value = shownOptions.get(option);
        if (option.isPercentage()) {
            JSlider slider = Theme.style(new JSlider(option.min, option.max, value == null ? 100 : value));
            JLabel number = Theme.text(new JLabel("", JLabel.RIGHT), Theme.TEXT);
            number.setPreferredSize(new Dimension(46, 20));
            Runnable show = () -> number.setText(value == null ? "–" : slider.getValue() + "%");
            slider.addChangeListener(e -> show.run());
            show.run();
            slider.setEnabled(value != null);
            slider.getAccessibleContext().setAccessibleName(tr(option.title));
            if (value != null) {
                options.put(option, slider::getValue);
            }
            JPanel both = clear(new JPanel(new BorderLayout(6, 0)));
            both.add(slider, BorderLayout.CENTER);
            both.add(number, BorderLayout.EAST);
            return both;
        }
        JComboBox<GameOption.Item> combo =
                Theme.style(new JComboBox<>(option.items.toArray(GameOption.Item[]::new)));
        option.items.stream().filter(i -> value != null && i.value() == value)
                .findFirst().ifPresentOrElse(combo::setSelectedItem, () -> combo.setSelectedIndex(-1));
        combo.setEnabled(value != null);
        if (value != null) {
            options.put(option, () -> ((GameOption.Item) combo.getSelectedItem()).value());
        }
        return combo;
    }

    /** The display settings and the other mods depend on the main fix; the game's own options do not. */
    private void refresh() {
        if (mods.size() < GameMod.values().length) {
            return;
        }
        ScreenStyle style = (ScreenStyle) styles.getSelectedItem();
        Resolution current = (Resolution) resolutions.getSelectedItem();
        Resolution fitted = style.fit(current, initial.desktop(), initial.resolutions());
        if (!fitted.equals(current)) {
            resolutions.setSelectedItem(fitted); // comes back here
            return;
        }
        JCheckBox main = mods.get(GameMod.REVENANT);
        main.setEnabled(initial.modsAvailable());
        boolean active = main.isEnabled() && main.isSelected();
        mods.forEach((mod, box) -> {
            if (mod != GameMod.REVENANT) {
                box.setEnabled(active);
                if (summaries.containsKey(mod)) {
                    summaries.get(mod).setForeground(active ? Theme.TEXT : Theme.MUTED);
                }
            }
        });
        padButtons.forEach(button -> button.setEnabled(active));
        styles.setEnabled(active);
        resolutions.setEnabled(active && style != ScreenStyle.BORDERLESS);
        displayNote.setText(tr(active ? style.note
                : "Needs Modern PC fix. The game's own launcher and options are used instead."));
        modsNote.setText(tr(active ? "Leave the mouse on a name to read more about it."
                : "The improvements above need Modern PC fix."));
        padNote.setText(tr(active ? "This decides which buttons the game's messages show."
                : "Needs Modern PC fix. Without it the messages always show keys."));
        status.setText(active ? style + "  ·  " + fitted : tr("Original game, without fixes"));
    }

    static JLabel small(String text, Color color) {
        JLabel label = Theme.text(new JLabel(tr(text)), color);
        label.setFont(Theme.BODY);
        return label;
    }

    private static JPanel clear(JPanel panel) {
        panel.setOpaque(false);
        return panel;
    }

    private static JComponent row(String text, JComponent field) {
        JPanel row = clear(new JPanel(new BorderLayout(12, 0)));
        JLabel label = Theme.text(new JLabel(tr(text)), Theme.TEXT);
        label.setLabelFor(field);
        field.setPreferredSize(new Dimension(270, 28));
        row.add(label, BorderLayout.CENTER);
        row.add(field, BorderLayout.EAST);
        return row;
    }

    /** Cards from the top down, each as tall as it needs to be. */
    static JComponent stack(JComponent... cards) {
        JPanel page = clear(new JPanel(new GridBagLayout()));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, GAP, 0);
        for (JComponent card : cards) {
            page.add(card, c);
        }
        c.weighty = 1;
        page.add(Box.createGlue(), c);
        return page;
    }

    static JComponent card(String title, List<? extends JComponent> rows) {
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
        card.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 0);
        JLabel name = Theme.text(new JLabel(tr(title)), Theme.ACCENT);
        name.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        card.add(name, c);
        c.insets = new Insets(4, 0, 4, 0);
        for (JComponent row : rows) {
            card.add(row, c);
        }
        return card;
    }

    /**
     * The play button sits at the bottom of the artwork, on the left: Steam shows its overlay message in
     * the bottom right corner. Closing the window or pressing Escape leaves without playing.
     */
    private JComponent hero() {
        JButton play = Theme.playButton("PLAY");
        play.setIcon(Theme.triangle(Theme.TEXT, true));
        play.setIconTextGap(12);
        play.setPreferredSize(new Dimension(ArtPanel.WIDTH - 2 * MARGIN - 16, 58));
        play.addActionListener(e -> {
            choice = collect();
            leave(Next.PLAY);
        });
        dialog.getRootPane().setDefaultButton(play);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel hero = clear(new JPanel(new GridBagLayout()));
        hero.setPreferredSize(new Dimension(ArtPanel.WIDTH, HEIGHT));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(24, MARGIN, 0, 0);
        hero.add(languages(), c);
        c.weighty = 1;
        c.anchor = GridBagConstraints.SOUTHWEST;
        c.insets = new Insets(0, MARGIN, 0, 0);
        hero.add(status, c);
        c.weighty = 0;
        c.insets = new Insets(18, MARGIN, 0, 0);
        hero.add(play, c);
        JButton about = Theme.link(tr("About and credits"), Theme.MUTED);
        about.addActionListener(e -> new AboutDialog(dialog).dialog().setVisible(true));
        c.insets = new Insets(8, MARGIN, 10, 0);
        hero.add(about, c);
        return hero;
    }
}
