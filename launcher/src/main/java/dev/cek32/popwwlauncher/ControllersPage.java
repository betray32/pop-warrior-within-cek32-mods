package dev.cek32.popwwlauncher;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;

import static dev.cek32.popwwlauncher.Language.tr;

/** The tab to choose the pad, with the steps for that one only. */
final class ControllersPage {

    /** For the texts to wrap inside a card. */
    private static final int TEXT_WIDTH = 370;

    private ControllersPage() {}

    /** @param brand whose steps help; null for none */
    record Status(String text, PadBrand brand) {}

    /**
     * @param look    finds out how the pad is doing; slow
     * @param choose  told when the player changes the choice
     * @param options rows with the settings for pads
     * @param buttons gets the buttons of the choice, to switch them on and off
     */
    static JComponent create(PadChoice chosen, Function<PadChoice, Status> look, Consumer<PadChoice> choose,
            List<JComponent> options, List<JComponent> buttons) {
        JLabel now = Theme.text(new JLabel(), Theme.TEXT);
        JButton again = Theme.button("Check again");
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 40)); // The cards below stay where they are.
        row.add(now, BorderLayout.CENTER);
        row.add(again, BorderLayout.EAST);

        Map<PadBrand, JComponent> steps = new EnumMap<>(PadBrand.class);
        steps.put(PadBrand.XBOX, LauncherWindow.card("SET UP THE XBOX PAD", steps(
                "In Steam, right-click the game: Properties, Controller.",
                "Choose <b>Disable Steam Input</b>.",
                "Connect the pad, start the game from Steam and press PLAY.")));
        steps.put(PadBrand.PLAYSTATION, LauncherWindow.card("SET UP THE PLAYSTATION PAD", steps(
                "In Steam, right-click the game: Properties, Controller.",
                "Choose <b>Enable Steam Input</b>.",
                "On the game's page, press the controller icon and choose the <b>Gamepad</b> layout.",
                "Connect the pad, start the game from Steam and press PLAY.")));
        JComponent help = LauncherWindow.card("IF IT DOES NOT RESPOND", List.of(
                line("<b>Nothing moves:</b> Steam is using a keyboard layout. Repeat the steps for your pad."),
                line("<b>You changed pads:</b> close the game, connect the other one and start again "
                        + "from Steam.")));
        JComponent settings = LauncherWindow.card("PAD OPTIONS", options);

        PadChoice[] choice = {chosen};
        int[] round = {0};
        Runnable check = () -> {
            int mine = ++round[0];
            now.setText(tr("Looking for your pad…"));
            Spinner.turn(now, true);
            again.setEnabled(false);
            PadChoice asked = choice[0];
            // Asking Windows takes a moment, so the window does not wait for it.
            new SwingWorker<Status, Void>() {
                @Override
                protected Status doInBackground() {
                    return look.apply(asked);
                }

                @Override
                protected void done() {
                    if (mine != round[0]) {
                        return; // Another choice was made meanwhile.
                    }
                    Status status;
                    try {
                        status = get();
                    } catch (InterruptedException | ExecutionException e) {
                        status = new Status(tr("The pad could not be checked."), asked.brand(""));
                    }
                    Spinner.turn(now, false);
                    now.setText(wrapped(status.text()));
                    again.setEnabled(true);
                    again.setVisible(asked != PadChoice.KEYBOARD);
                    PadBrand brand = status.brand();
                    steps.forEach((of, card) -> card.setVisible(of == brand));
                    help.setVisible(brand != null);
                    settings.setVisible(asked != PadChoice.KEYBOARD);
                }
            }.execute();
        };
        again.addActionListener(e -> check.run());

        JPanel choices = Theme.segments(Theme.FIELD);
        ButtonGroup group = new ButtonGroup();
        for (PadChoice each : PadChoice.values()) {
            JToggleButton button = Theme.segment(tr(each.title));
            button.setSelected(each == chosen);
            button.addActionListener(e -> {
                if (choice[0] != each) {
                    choice[0] = each;
                    choose.accept(each);
                    check.run();
                }
            });
            group.add(button);
            choices.add(button);
            buttons.add(button);
        }
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.add(choices, BorderLayout.WEST);

        steps.values().forEach(card -> card.setVisible(false));
        help.setVisible(false);
        settings.setVisible(chosen != PadChoice.KEYBOARD);
        check.run();
        return LauncherWindow.stack(
                LauncherWindow.card("WHAT WILL YOU PLAY WITH?", List.of(left,
                        LauncherWindow.small("This decides which buttons the game's messages show.", Theme.MUTED), row)),
                steps.get(PadBrand.XBOX), steps.get(PadBrand.PLAYSTATION), help,
                settings);
    }

    /** What is connected and what would keep it from working. */
    static Status status(PadChoice choice, String devices, boolean steamInput, boolean sendsKeys) {
        if (choice == PadChoice.KEYBOARD) {
            return new Status(tr("Ready. There is nothing to set up."), null);
        }
        PadBrand brand = choice.brand(devices);
        if (choice == PadChoice.AUTOMATIC && PadBrand.seenByGame(devices, true).isEmpty()) {
            return new Status(tr("No pad found. Connect it and check again, or play with the keyboard."), null);
        }
        String name = brand == PadBrand.PLAYSTATION ? "PlayStation" : "Xbox";
        if (!brand.connected(devices)) {
            return new Status(tr("No %s pad found. Connect it and check again.", name), brand);
        }
        String pad = tr("%s pad found", name);
        if (steamInput && sendsKeys) {
            return new Status(pad + tr(", but the last time Steam turned it into keyboard keys. "
                    + "Follow the steps below."), brand);
        }
        if (brand == PadBrand.PLAYSTATION && !steamInput) {
            return new Status(pad + tr(", but Steam Input looks off and the game needs it. "
                    + "Follow the steps below."), brand);
        }
        return new Status(pad + tr(". Nothing looks wrong."), brand);
    }

    private static List<JComponent> steps(String... texts) {
        List<String> all = Arrays.asList(texts);
        return all.stream().map(text -> line((all.indexOf(text) + 1) + ".&nbsp; " + tr(text))).toList();
    }

    private static JComponent line(String text) {
        JLabel label = LauncherWindow.small("", Theme.TEXT);
        label.setText("<html><body style='width:" + TEXT_WIDTH + "px'>" + tr(text) + "</body></html>");
        return label;
    }

    private static String wrapped(String text) {
        return "<html><body style='width:275px'>" + text + "</body></html>";
    }
}
