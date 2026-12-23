package dev.cek32.popwwlauncher;

import javax.swing.UIManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The language of the launcher's own window. The game's language is chosen in Steam. */
enum Language {
    ENGLISH("en", "English", Locale.ENGLISH, Map.of()),
    SPANISH("es", "Español", Locale.forLanguageTag("es"), read("spanish.txt")),
    PORTUGUESE("pt", "Português", Locale.forLanguageTag("pt-BR"), read("portuguese.txt"));

    /** The texts of Swing's window for choosing files, which has no Portuguese of its own. */
    static final Map<String, String> FILE_CHOOSER = Map.ofEntries(
            Map.entry("lookInLabelText", "Look in:"),
            Map.entry("saveInLabelText", "Save in:"),
            Map.entry("fileNameLabelText", "File name:"),
            Map.entry("folderNameLabelText", "Folder name:"),
            Map.entry("filesOfTypeLabelText", "Files of type:"),
            Map.entry("upFolderToolTipText", "Up one level"),
            Map.entry("newFolderToolTipText", "Create new folder"),
            Map.entry("newFolderActionLabelText", "New folder"),
            Map.entry("viewMenuButtonToolTipText", "View menu"),
            Map.entry("viewMenuLabelText", "View"),
            Map.entry("listViewActionLabelText", "List"),
            Map.entry("detailsViewActionLabelText", "Details"),
            Map.entry("refreshActionLabelText", "Refresh"),
            Map.entry("acceptAllFileFilterText", "All files"),
            Map.entry("cancelButtonToolTipText", "Close without choosing"),
            Map.entry("openButtonToolTipText", "Open the selected file"),
            Map.entry("saveButtonToolTipText", "Save the file"),
            Map.entry("directoryOpenButtonToolTipText", "Use the selected folder"),
            Map.entry("cancelButtonText", "Cancel"),
            Map.entry("openButtonText", "Open"),
            Map.entry("directoryOpenButtonText", "Open"),
            Map.entry("saveButtonText", "Save"));

    private static Language current = ENGLISH;

    final String code;
    final String title;
    final Locale locale;
    /** By the English text. */
    final Map<String, String> translations;

    Language(String code, String title, Locale locale, Map<String, String> translations) {
        this.code = code;
        this.title = title;
        this.locale = locale;
        this.translations = translations;
    }

    /** @param code the player's choice, or null to follow Windows */
    static Language of(String code) {
        String wanted = code != null ? code : Locale.getDefault().getLanguage();
        return Arrays.stream(values()).filter(l -> l.code.equals(wanted)).findFirst().orElse(ENGLISH);
    }

    static Language current() {
        return current;
    }

    static void use(Language language) {
        current = language;
        FILE_CHOOSER.forEach((key, english) -> UIManager.put("FileChooser." + key, tr(english)));
    }

    /** The text in the current language; anything without a translation stays as it is. */
    static String tr(String english, Object... values) {
        String text = current.translations.getOrDefault(english, english);
        return values.length == 0 ? text : String.format(current.locale, text, values);
    }

    private static Map<String, String> read(String file) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                Language.class.getResourceAsStream(file), StandardCharsets.UTF_8))) {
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
