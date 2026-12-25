package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigBackupTest {

    private static final Resolution DESKTOP = new Resolution(2560, 1440);

    @TempDir
    Path temp;
    private Path ini;
    private Path backups;
    private ConfigBackup config;

    @BeforeEach
    void setUp() throws IOException {
        ini = Files.createDirectories(temp.resolve("game")).resolve("popww.ini");
        backups = temp.resolve("backups");
        config = new ConfigBackup(ini, new GameProfiles(temp.resolve("game")), backups, DESKTOP);
    }

    @Test
    void restoresWhatWasExported() throws IOException {
        Files.writeString(ini, "; mine\n[Other]\nKey=5\n");
        Path file = temp.resolve("export.properties");
        config.export(choice(new Resolution(1280, 720), EnumSet.of(GameMod.REVENANT, GameMod.EAX)), file);
        assertFalse(Files.readString(file).contains(temp.getFileName().toString()), "no folders in the file");

        Files.writeString(ini, "");
        assertTrue(config.restore(file, choice(DESKTOP, EnumSet.noneOf(GameMod.class))));
        FixSettings restored = FixSettings.read(ini, DESKTOP);
        assertEquals(new Resolution(1280, 720), restored.resolution());
        assertEquals(Set.of(GameMod.EAX), restored.parts());
        assertEquals(PadChoice.PLAYSTATION, restored.pad());
        assertTrue(Files.readString(ini).contains("; mine"));
        assertEquals(1, count("before-restore-"));
        Path before;
        try (Stream<Path> files = Files.list(backups)) {
            before = files.findFirst().orElseThrow();
        }
        assertFalse(config.restore(before, choice(DESKTOP, EnumSet.noneOf(GameMod.class))));
    }

    @Test
    void refusesOtherFilesAndChangesNothing() throws IOException {
        Files.writeString(ini, "[Display]\nWidth=800\n");
        Path other = Files.writeString(temp.resolve("other.properties"), "format=something\n");
        Path broken = Files.writeString(temp.resolve("broken.properties"), "a=\\u12");
        Path binary = Files.write(temp.resolve("binary.properties"), new byte[] {(byte) 0xff, (byte) 0xfe, 0});
        for (Path file : new Path[] {other, broken, binary}) {
            assertThrows(IOException.class,
                    () -> config.restore(file, choice(DESKTOP, EnumSet.noneOf(GameMod.class))));
        }
        assertEquals("[Display]\nWidth=800\n", Files.readString(ini));
        assertFalse(Files.exists(backups));
    }

    @Test
    void keepsACopyOnlyWhenSomethingChanged() throws Exception {
        for (int i = 0; i < ConfigBackup.KEPT + 3; i++) {
            LauncherWindow.Choice choice = choice(new Resolution(1000 + i, 700), EnumSet.of(GameMod.REVENANT));
            config.backUp(choice);
            config.backUp(choice);
            assertEquals(Math.min(i + 1, ConfigBackup.KEPT), count("auto-"));
            Thread.sleep(3);
        }
    }

    private long count(String start) throws IOException {
        try (Stream<Path> files = Files.list(backups)) {
            return files.filter(f -> f.getFileName().toString().startsWith(start)).count();
        }
    }

    private static LauncherWindow.Choice choice(Resolution resolution, Set<GameMod> mods) {
        return new LauncherWindow.Choice(resolution, ScreenStyle.WINDOW, mods, Map.of(), PadChoice.PLAYSTATION);
    }
}
