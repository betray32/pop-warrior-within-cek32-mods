package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageTest {

    @AfterEach
    void backToEnglish() {
        Language.use(Language.ENGLISH);
    }

    @Test
    void translatesAndFillsInValues() {
        assertEquals("Exported to a.zip", Language.tr("Exported to %s", "a.zip"));
        Language.use(Language.PORTUGUESE);
        assertEquals("JOGAR", Language.tr("PLAY"));
        assertEquals("Exportado para a.zip", Language.tr("Exported to %s", "a.zip"));
        assertEquals("100% of something new", Language.tr("100% of something new"));
        assertEquals("Tela cheia", ScreenStyle.FULLSCREEN.toString());
    }

    @Test
    void remembersOrFollowsWindows() {
        assertEquals(Language.PORTUGUESE, Language.of("pt"));
        assertEquals(Language.SPANISH, Language.of("es"));
        assertEquals(Language.ENGLISH, Language.of("en"));
        assertEquals(Language.ENGLISH, Language.of("something else"));
    }

    @Test
    void everyTextHasATranslationWithTheSameValues() throws IOException {
        List<String> texts = new ArrayList<>();
        for (GameMod mod : GameMod.values()) {
            texts.addAll(List.of(mod.title, mod.summary, mod.details));
        }
        for (GameOption option : GameOption.values()) {
            texts.add(option.title);
            option.items.forEach(item -> texts.add(item.label()));
        }
        for (ScreenStyle style : ScreenStyle.values()) {
            texts.addAll(List.of(style.toString(), style.note));
        }
        // Texts given to tr() and to the helpers that call it.
        Pattern call = Pattern.compile("(?:\\btr|small|card|button|dangerButton|playButton|chooser|line|included|row|"
                + "optionsCard|say|fail|confirm)\\(\\s*(?:result, |configResult, )?(\"(?:[^\"\\\\]|\\\\.)*\"(?:\\s*\\+\\s*\"[^\"]*\")*)");
        try (Stream<Path> sources = Files.list(Path.of("src/main/java/dev/cek32/popwwlauncher"))) {
            for (Path source : sources.toList()) {
                Matcher found = call.matcher(Files.readString(source, StandardCharsets.UTF_8));
                while (found.find()) {
                    texts.add(found.group(1).replaceAll("\"\\s*\\+\\s*\"", "").replaceAll("^\"|\"$", ""));
                }
            }
        }
        assertTrue(texts.size() > 120, "found " + texts.size());
        texts.addAll(Language.FILE_CHOOSER.values());
        for (Language language : List.of(Language.SPANISH, Language.PORTUGUESE)) {
            assertEquals(List.of(), texts.stream()
                    .filter(text -> !text.isEmpty() && !language.translations.containsKey(text)).distinct().toList());
            language.translations.forEach((english, translated) ->
                    assertEquals(values(english), values(translated), english));
        }
    }

    private static List<String> values(String text) {
        return Pattern.compile("%[sd]|</?b>").matcher(text).results().map(r -> r.group()).toList();
    }
}
