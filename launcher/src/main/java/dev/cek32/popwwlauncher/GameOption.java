package dev.cek32.popwwlauncher;

import java.util.Arrays;
import java.util.List;

import static dev.cek32.popwwlauncher.Language.tr;

/**
 * Options of the game's own menus that the launcher can change, in display order.
 * Fog and texture quality are left out: which value means what could not be confirmed.
 */
public enum GameOption {

    SHADOWS(Tab.GRAPHICS, "Shadows", 2, 0x105, 38, "High", 2, "Medium", 1, "None", 0),
    EFFECTS(Tab.GRAPHICS, "Special effects", 2, 0x105, 30, "High", 2, "Medium", 1, "Low", 0),
    FILTERING(Tab.GRAPHICS, "Texture filtering", 2, 0x105, 26, "Trilinear", 2, "Bilinear", 1, "None", 0),
    WATER(Tab.GRAPHICS, "Water effects", 2, 0x105, 74, "On", 1, "Off", 0),
    VSYNC(Tab.GRAPHICS, "VSync", 2, 0x105, 82, "On", 0, "Off", 1),
    BRIGHTNESS(Tab.GRAPHICS, "Brightness", 2, 0x105, 22, 50, 150, false),
    CONTRAST(Tab.GRAPHICS, "Contrast", 2, 0x105, 18, 50, 150, false),
    GAMMA(Tab.GRAPHICS, "Gamma", 2, 0x105, 14, 50, 150, false),

    MUSIC(Tab.SOUND, "Music", 4, 0x100, 2, 0, 100, true),
    VOICES(Tab.SOUND, "Voices", 4, 0x100, 6, 0, 100, true),
    SOUNDS(Tab.SOUND, "Effects", 4, 0x100, 10, 0, 100, true),

    SUBTITLES(Tab.SOUND, "Subtitles", 8, 0x102, 18, "On", 1, "Off", 0),
    TUTORIALS(Tab.GAME, "Tutorials", 8, 0x102, 14, "On", 1, "Off", 0),
    BLOOD(Tab.GAME, "Blood", 8, 0x102, 22, "On", 1, "Off", 0),
    SLOW_MOTION(Tab.GAME, "Slow-motion shots", 8, 0x102, 10, "Many", 3, "Normal", 2, "Few", 1, "None", 0),
    FREE_LOOK(Tab.GAME, "Free look", 8, 0x102, 2, "Normal", 1, "Inverted", 0),
    // The list of buttons before these two has no fixed length, so they count from the end.
    MOUSE_SPEED(Tab.GAME, "Mouse speed", 1, 0x101, -8, 0, 100, true),
    PAD_SPEED(Tab.PAD, "Gamepad sensitivity", 1, 0x101, -4, 0, 100, true);

    enum Tab { GRAPHICS, SOUND, GAME, PAD }

    record Item(String label, int value) {
        @Override
        public String toString() {
            return tr(label);
        }
    }

    final Tab tab;
    final String title;
    final int section;
    final int version;
    final int offset;
    /** Empty for a percentage. */
    final List<Item> items;
    final int min;
    final int max;
    /** Stored as a fraction, 1.0 being 100%. */
    final boolean fraction;

    GameOption(Tab tab, String title, int section, int version, int offset, Object... items) {
        this.tab = tab;
        this.title = title;
        this.section = section;
        this.version = version;
        this.offset = offset;
        if (items[0] instanceof Integer) {
            this.items = List.of();
            this.min = (Integer) items[0];
            this.max = (Integer) items[1];
            this.fraction = (Boolean) items[2];
        } else {
            Item[] list = new Item[items.length / 2];
            Arrays.setAll(list, i -> new Item((String) items[2 * i], (Integer) items[2 * i + 1]));
            this.items = List.of(list);
            this.min = this.items.stream().mapToInt(Item::value).min().orElseThrow();
            this.max = this.items.stream().mapToInt(Item::value).max().orElseThrow();
            this.fraction = false;
        }
    }

    boolean isPercentage() {
        return items.isEmpty();
    }
}
