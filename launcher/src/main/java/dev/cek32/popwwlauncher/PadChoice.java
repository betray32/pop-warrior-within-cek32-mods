package dev.cek32.popwwlauncher;

/** What the player will use, which decides the buttons that messages show. The number is kept in popww.ini. */
enum PadChoice {
    AUTOMATIC("Automatic"), XBOX("Xbox"), PLAYSTATION("PlayStation"), KEYBOARD("Keyboard and mouse");

    final String title;

    PadChoice(String title) {
        this.title = title;
    }

    /** Whose buttons to show; null for the keys. */
    PadBrand brand(String devices) {
        return switch (this) {
            case AUTOMATIC -> PadBrand.of(devices);
            case XBOX -> PadBrand.XBOX;
            case PLAYSTATION -> PadBrand.PLAYSTATION;
            case KEYBOARD -> null;
        };
    }
}
