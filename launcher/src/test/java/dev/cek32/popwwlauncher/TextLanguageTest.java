package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TextLanguageTest {

    static final String DATA = "\u0001\u00ff[General]\r\nLanguage = English\r\nRegion   = EMEA\r\n";
    static final String VOICES = "\u0000sound/english/a.sb0\u0000\u00feXsound/english/stream.ls0\u0000";

    @TempDir Path game;
    TextLanguage language;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(game.resolve("Sound"));
        write("POPData.BF", DATA);
        write("Sound/soundlocal.fat", VOICES);
        language = new TextLanguage(game);
    }

    @Test
    void selectsSpanishTextAndKeepsTheVoicesReachable() throws IOException {
        assertTrue(language.isSupported());
        language.apply(TextLanguage.SPANISH);
        assertEquals(TextLanguage.SPANISH, language.current());
        assertEquals(DATA.replace("English", "Spanish"), read("POPData.BF"));
        assertEquals(VOICES.replace("english", "spanish"), read("Sound/soundlocal.fat"));
        assertTrue(language.isSupported());
    }

    @Test
    void englishRestoresTheOriginalBytes() throws IOException {
        language.apply(TextLanguage.SPANISH);
        language.apply(TextLanguage.SPANISH);
        language.apply(TextLanguage.ENGLISH);
        assertEquals(DATA, read("POPData.BF"));
        assertEquals(VOICES, read("Sound/soundlocal.fat"));
    }

    @Test
    void repairsAChangeThatStoppedHalfway() throws IOException {
        write("Sound/soundlocal.fat", VOICES.replaceFirst("english", "spanish"));
        assertTrue(language.isSupported());
        language.apply(TextLanguage.ENGLISH);
        assertEquals(VOICES, read("Sound/soundlocal.fat"));
    }

    @Test
    void leavesUnknownFilesAlone() throws IOException {
        write("POPData.BF", "Language = German\r\n");
        assertFalse(language.isSupported());
    }

    private void write(String name, String text) throws IOException {
        Files.write(game.resolve(name), text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String read(String name) throws IOException {
        return new String(Files.readAllBytes(game.resolve(name)), StandardCharsets.ISO_8859_1);
    }
}
