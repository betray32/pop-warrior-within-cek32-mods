package dev.cek32.popwwlauncher;

import java.util.List;

import static dev.cek32.popwwlauncher.Language.tr;

/** How the game is shown on screen. */
public enum ScreenStyle {
    FULLSCREEN("Fullscreen", "Exclusive fullscreen, at any resolution your screen supports."),
    BORDERLESS("Borderless fullscreen", "Fills the main screen and lets you switch windows instantly."),
    WINDOW("Window", "A normal window, smaller than the desktop.");

    private final String label;
    final String note;

    ScreenStyle(String label, String note) {
        this.label = label;
        this.note = note;
    }

    /**
     * Borderless always has the size of the desktop. A window has a title bar, so it must be smaller.
     *
     * @param choices available resolutions, largest first
     */
    public Resolution fit(Resolution selected, Resolution desktop, List<Resolution> choices) {
        if (this == BORDERLESS) {
            return desktop;
        }
        if (this == FULLSCREEN || smaller(selected, desktop)) {
            return selected;
        }
        return choices.stream().filter(r -> smaller(r, desktop)).findFirst().orElse(selected);
    }

    private static boolean smaller(Resolution r, Resolution desktop) {
        return r.width() < desktop.width() && r.height() < desktop.height();
    }

    @Override
    public String toString() {
        return tr(label);
    }
}
