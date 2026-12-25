package dev.cek32.popwwlauncher;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Dimension;

/** A small window with a turning ring for work that takes a while when no other window is open. */
final class Busy {

    /** Quick work shows nothing. */
    private static final int PATIENCE = 600;

    interface Work {
        void run() throws Exception;
    }

    private Busy() {}

    static void during(String text, Work work) throws Exception {
        long start = System.nanoTime();
        JDialog[] shown = {null};
        Timer timer = new Timer(15, null);
        Spinner spinner = new Spinner(text);
        timer.addActionListener(e -> {
            if (shown[0] == null) {
                shown[0] = window(spinner);
                shown[0].setVisible(true);
            }
            spinner.at((System.nanoTime() - start) / 1_000_000, 1);
        });
        timer.setInitialDelay(PATIENCE);
        timer.start();
        try {
            work.run();
        } finally {
            SwingUtilities.invokeLater(() -> {
                timer.stop();
                if (shown[0] != null) {
                    shown[0].dispose();
                }
            });
        }
    }

    static JDialog window(Spinner spinner) {
        JDialog dialog = new JDialog();
        dialog.setTitle("CEK32 Launcher");
        dialog.setUndecorated(true);
        dialog.setIconImages(AppIcon.images());
        dialog.getRootPane().setBorder(BorderFactory.createMatteBorder(4, 1, 1, 1, Theme.ACTIVE));
        dialog.getContentPane().setBackground(Theme.BACKGROUND);
        spinner.setPreferredSize(new Dimension(420, 190));
        dialog.add(spinner);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        return dialog;
    }
}
