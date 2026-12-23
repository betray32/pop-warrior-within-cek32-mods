package dev.cek32.popwwlauncher;

import static dev.cek32.popwwlauncher.Language.tr;

/** The switches of the pack, in display order. */
public enum GameMod {

    REVENANT("Modern PC fix", "revenant-popww by Bytekeeper", null, null,
            "Starts the game without its 2004 launcher, at any resolution, with Xbox controller support.",
            "Loads revenant-popww with the game. It also makes loading screens and cutscenes skippable. "
                    + "Everything below and the display settings need it. "
                    + "Turn it off to start the game exactly as Steam installed it."),
    WIDESCREEN("True widescreen", null, "Display", "Widescreen",
            "Shows more at the sides instead of cropping the top and bottom.",
            "Hor+ widescreen. Menus, videos and the HUD keep their original proportions."),
    SMOOTH_MOTION("Smooth motion", null, "Display", "FramePacing",
            "Even frame timing, for monitors of any refresh rate.",
            "The game advances in even steps of one screen refresh. "
                    + "It works together with VSync, which is in the game's graphics options."),
    EAX("EAX surround sound", "with DSOAL and OpenAL Soft", "Sound", "EAX",
            "Brings back the echo of halls and caves on any sound card.",
            "Also switch on EAX in the game: Options, Sound."),
    SKIP_LOGOS("Skip intro logos", null, "Video", "SkipLogos",
            "Goes straight to the menu, without the company logos.",
            "The story videos still play. Press Esc, Space or Enter to skip those."),
    BUTTON_ICONS("Controller button icons", null, "CEK32", "ButtonIcons",
            "Messages show your Xbox or PlayStation buttons while a pad is connected.",
            "Connect the pad before you press PLAY. Without one, messages name the keyboard and mouse. "
                    + "A PlayStation pad needs Steam Input. With both kinds connected, Xbox buttons are shown."),
    FIRST_BOSS_VIDEO("Try the video after the first boss", null, "CEK32", "FirstBossVideo", false,
            "Off, the game skips it. On, the Steam version may close while it plays.",
            "Steam's copy of this video crashes the game for many players. If the game closes, switch this off "
                    + "again; you will have to repeat the fight. Your file is only renamed."),
    INVERT_CAMERA("Camera left and right", null, "CEK32", "InvertCameraX", false,
            "Inverted turns the camera left when the right stick goes right, as in the original game.",
            "For Xbox pads, and PlayStation pads with Steam Input. It applies to all your profiles.");

    final String title;
    /** Credit shown beside the title; null for parts credited by the main fix. */
    final String author;
    /** Where popww.ini keeps this switch; null for revenant-popww itself. */
    final String section;
    final String key;
    /** Whether it is on until the player decides. */
    final boolean standard;
    final String summary;
    final String details;

    GameMod(String title, String author, String section, String key, String summary, String details) {
        this(title, author, section, key, true, summary, details);
    }

    GameMod(String title, String author, String section, String key, boolean standard, String summary,
            String details) {
        this.standard = standard;
        this.title = title;
        this.author = author;
        this.section = section;
        this.key = key;
        this.summary = summary;
        this.details = details;
    }

    String tooltip() {
        return "<html><body style='width:240px; padding:4px'><b>" + tr(title) + "</b>"
                + (author == null ? "" : "<br>" + tr(author)) + "<br><br>" + tr(details) + "</body></html>";
    }
}
