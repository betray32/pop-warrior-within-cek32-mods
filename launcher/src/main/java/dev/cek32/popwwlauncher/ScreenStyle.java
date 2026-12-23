package dev.cek32.popwwlauncher;

import java.util.List;

/** How the game is shown on screen. */
public enum ScreenStyle {
    FULLSCREEN("Fullscreen"),
    WINDOW("Window");

    private final String label;

    ScreenStyle(String label) {
        this.label = label;
    }

    /**
     * A window has a title bar, so it needs a resolution smaller than the desktop.
     *
     * @param choices available resolutions, largest first
     */
    public Resolution fit(Resolution selected, Resolution desktop, List<Resolution> choices) {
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
        return label;
    }
}
