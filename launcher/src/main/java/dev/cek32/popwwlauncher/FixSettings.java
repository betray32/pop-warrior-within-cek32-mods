package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * The part of popww.ini the launcher manages. Anything missing has the default of
 * revenant-popww, except the screen style, which is then borderless.
 */
public record FixSettings(Resolution resolution, ScreenStyle style, Set<GameMod> parts, PadChoice pad) {

    private static final String DISPLAY = "Display";
    /** Our own section; revenant-popww ignores it. */
    private static final String OURS = "CEK32";

    public static FixSettings read(Path file, Resolution desktop) throws IOException {
        IniFile ini = IniFile.open(file);
        // 0 means "same as the desktop".
        Optional<Integer> width = ini.number(DISPLAY, "Width").filter(v -> v > 0);
        Optional<Integer> height = ini.number(DISPLAY, "Height").filter(v -> v > 0);
        Resolution resolution = width.isPresent() && height.isPresent()
                ? new Resolution(width.get(), height.get()) : desktop;
        Set<GameMod> parts = EnumSet.noneOf(GameMod.class);
        for (GameMod mod : GameMod.values()) {
            if (mod.key != null && ini.number(mod.section, mod.key).orElse(mod.standard ? 1 : 0) != 0) {
                parts.add(mod);
            }
        }
        // Nothing chosen yet: borderless, which every screen shows and which lets the player switch windows.
        Optional<Integer> chosen = ini.number(DISPLAY, "Fullscreen");
        boolean fullscreen = chosen.orElse(0) != 0;
        boolean borderless = ini.number(OURS, "Borderless").orElse(chosen.isEmpty() ? 1 : 0) != 0;
        ScreenStyle style = fullscreen ? ScreenStyle.FULLSCREEN
                : borderless ? ScreenStyle.BORDERLESS : ScreenStyle.WINDOW;
        // Earlier versions only had a switch for the buttons of the pad.
        PadChoice pad = ini.number(OURS, "Controller").filter(v -> v >= 0 && v < PadChoice.values().length)
                .map(v -> PadChoice.values()[v])
                .orElse(ini.number(OURS, "ButtonIcons").orElse(1) == 0 ? PadChoice.KEYBOARD : PadChoice.AUTOMATIC);
        return new FixSettings(resolution, style, parts, pad);
    }

    public void write(Path file, Resolution desktop) throws IOException {
        IniFile ini = IniFile.open(file);
        boolean follow = style == ScreenStyle.BORDERLESS || resolution.equals(desktop);
        ini.set(DISPLAY, "Width", follow ? 0 : resolution.width());
        ini.set(DISPLAY, "Height", follow ? 0 : resolution.height());
        ini.set(DISPLAY, "Fullscreen", style == ScreenStyle.FULLSCREEN ? 1 : 0);
        ini.set(OURS, "Borderless", style == ScreenStyle.BORDERLESS ? 1 : 0);
        ini.set(OURS, "Controller", pad.ordinal());
        for (GameMod mod : GameMod.values()) {
            if (mod.key != null) {
                ini.set(mod.section, mod.key, parts.contains(mod) ? 1 : 0);
            }
        }
        ini.save();
    }
}
