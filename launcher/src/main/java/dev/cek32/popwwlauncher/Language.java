package dev.cek32.popwwlauncher;

import javax.swing.UIManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The language of the launcher's own window. The game's language is chosen in Steam. */
enum Language {
    ENGLISH("en", "English", Locale.ENGLISH),
    PORTUGUESE("pt", "Português", Locale.forLanguageTag("pt-BR"));

    private static final Map<String, String> TRANSLATIONS = read();
    private static Language current = ENGLISH;

    final String code;
    final String title;
    final Locale locale;

    Language(String code, String title, Locale locale) {
        this.code = code;
        this.title = title;
        this.locale = locale;
    }

    /** @param code the player's choice, or null to follow Windows */
    static Language of(String code) {
        String wanted = code != null ? code : Locale.getDefault().getLanguage();
        return PORTUGUESE.code.equals(wanted) ? PORTUGUESE : ENGLISH;
    }

    static Language current() {
        return current;
    }

    static void use(Language language) {
        current = language;
        // Swing brings no Portuguese of its own.
        for (String[] text : new String[][] {{"OptionPane.cancelButtonText", "Cancel"},
                {"FileChooser.cancelButtonText", "Cancel"}, {"FileChooser.openButtonText", "Open"},
                {"FileChooser.directoryOpenButtonText", "Open"}, {"FileChooser.saveButtonText", "Save"}}) {
            UIManager.put(text[0], tr(text[1]));
        }
    }

    /** The text in the current language; anything without a translation stays as it is. */
    static String tr(String english, Object... values) {
        String text = current == PORTUGUESE ? TRANSLATIONS.getOrDefault(english, english) : english;
        return values.length == 0 ? text : String.format(current.locale, text, values);
    }

    static Map<String, String> translations() {
        return TRANSLATIONS;
    }

    private static Map<String, String> read() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                Language.class.getResourceAsStream("portuguese.txt"), StandardCharsets.UTF_8))) {
            List<String> lines = in.lines().filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
            Map<String, String> texts = new HashMap<>();
            for (Iterator<String> i = lines.iterator(); i.hasNext(); ) {
                String english = i.next();
                if (texts.put(english, i.next()) != null) {
                    throw new IllegalStateException("Translated twice: " + english);
                }
            }
            return Map.copyOf(texts);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
