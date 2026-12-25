package dev.cek32.popwwlauncher;

import static dev.cek32.popwwlauncher.Language.tr;

/** The switches of the pack, in display order. */
public enum GameMod {

    REVENANT("Modern PC fix", null, null,
            "Starts the game without its 2004 launcher, at any resolution, with Xbox controller support.",
            "It also corrects the health bar and Xbox One and Series pads, and lets you skip loading screens "
                    + "and cutscenes. "
                    + "Everything below and the display settings need it. "
                    + "Turn it off to start the game exactly as Steam installed it."),
    WIDESCREEN("True widescreen", "Display", "Widescreen",
            "Shows more at the sides instead of cropping the top and bottom.",
            "Hor+ widescreen. Menus, videos and the HUD keep their original proportions."),
    SMOOTH_MOTION("Smooth motion", "Display", "FramePacing",
            "Even frame timing, for monitors of any refresh rate.",
            "The game advances in even steps of one screen refresh. "
                    + "It works together with VSync, which is in the game's graphics options."),
    EAX("EAX surround sound", "Sound", "EAX",
            "Brings back the echo of halls and caves on any sound card.",
            "Also switch on EAX in the game: Options, Sound."),
    SKIP_LOGOS("Skip intro logos", "Video", "SkipLogos",
            "Goes straight to the menu, without the company logos.",
            "The story videos still play. Press Esc, Space or Enter to skip those."),
    SHARP_LETTERS("Sharp letters", "CEK32", "SharpLetters",
            "Subtitles, menus and messages at twice the original resolution.",
            "Switch it off if a text looks wrong."),
    TEXTURES("Improved textures", "CEK32", "Textures",
            "Walls, floors and objects with twice the detail.",
            "The textures are in the folder textures beside the launcher. They need more memory."),
    FIRST_BOSS_VIDEO("Try the video after the first boss", "CEK32", "FirstBossVideo", false,
            "Off, the game skips it. On, the Steam version may close while it plays.",
            "Steam's copy of this video crashes the game for many players. If the game closes, switch this off "
                    + "again; you will have to repeat the fight. Your file is only renamed."),
    INVERT_CAMERA("Camera left and right", "CEK32", "InvertCameraX", false,
            "Inverted turns the camera left when the right stick goes right, as in the original game.",
            "For Xbox pads, and PlayStation pads with Steam Input. It applies to all your profiles.");

    final String title;
    /** Where popww.ini keeps this switch; null for revenant-popww itself. */
    final String section;
    final String key;
    /** Whether it is on until the player decides. */
    final boolean standard;
    final String summary;
    final String details;

    GameMod(String title, String section, String key, String summary, String details) {
        this(title, section, key, true, summary, details);
    }

    GameMod(String title, String section, String key, boolean standard, String summary,
            String details) {
        this.standard = standard;
        this.title = title;
        this.section = section;
        this.key = key;
        this.summary = summary;
        this.details = details;
    }

    String tooltip() {
        return "<html><body style='width:240px; padding:4px'><b>" + tr(title) + "</b>" + "<br><br>" + tr(details) + "</body></html>";
    }
}
