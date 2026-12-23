package dev.cek32.popwwlauncher;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static dev.cek32.popwwlauncher.Language.tr;

/** The tab that explains how to use a pad. It only reads and tells; it changes nothing. */
final class ControllersPage {

    /** For the texts to wrap inside a card. */
    private static final int TEXT_WIDTH = 370;

    private ControllersPage() {}

    static JComponent create(Supplier<String> pad) {
        JLabel now = Theme.text(new JLabel(), Theme.TEXT);
        JButton again = Theme.button("Check again");
        again.addActionListener(e -> check(pad, now, again));
        check(pad, now, again);
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(now, BorderLayout.CENTER);
        row.add(again, BorderLayout.EAST);

        return LauncherWindow.stack(
                LauncherWindow.card("YOUR PAD NOW", List.of(row)),
                LauncherWindow.card("XBOX PAD", steps(
                        "In Steam, right-click the game: Properties, Controller.",
                        "Choose <b>Disable Steam Input</b>.",
                        "Connect the pad, start the game from Steam and press PLAY.")),
                LauncherWindow.card("PLAYSTATION PAD", steps(
                        "In the same place, choose <b>Enable Steam Input</b>.",
                        "On the game's page in Steam, press the controller icon and choose the <b>Gamepad</b> "
                                + "layout, not the keyboard one.",
                        "Connect the pad, start the game from Steam and press PLAY.")),
                LauncherWindow.card("IF IT DOES NOT RESPOND", List.of(
                        line("<b>Nothing moves:</b> Steam is using a keyboard layout. Repeat the steps for your pad."),
                        line("<b>You changed pads:</b> close the game, connect the other one and start again "
                                + "from Steam."),
                        line("<b>Still nothing:</b> the keyboard and mouse always work."))));
    }

    /** What is connected and what would keep it from working. */
    static String status(String devices, boolean steamInput, boolean sendsKeys) {
        if (PadBrand.seenByGame(devices, true).isEmpty()) {
            return tr("No pad found. Connect it and check again.");
        }
        boolean playStation = PadBrand.of(devices) == PadBrand.PLAYSTATION;
        String pad = tr("%s pad found", playStation ? "PlayStation" : "Xbox");
        if (steamInput && sendsKeys) {
            return pad + tr(", but the last time Steam turned it into keyboard keys. Follow the steps below.");
        }
        if (playStation && !steamInput) {
            return pad + tr(", but Steam Input looks off and the game needs it. Follow the steps below.");
        }
        return pad + tr(". Nothing looks wrong.");
    }

    /** Asking Windows takes a moment, so the window does not wait for it. */
    private static void check(Supplier<String> pad, JLabel now, JButton again) {
        now.setText(tr("Looking for your pad…"));
        Spinner.turn(now, true);
        again.setEnabled(false);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return pad.get();
            }

            @Override
            protected void done() {
                String text;
                try {
                    text = get();
                } catch (InterruptedException | ExecutionException e) {
                    text = tr("The pad could not be checked.");
                }
                Spinner.turn(now, false);
                now.setText(wrapped(text));
                again.setEnabled(true);
            }
        }.execute();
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
        return "<html><body style='width:260px'>" + text + "</body></html>";
    }
}
