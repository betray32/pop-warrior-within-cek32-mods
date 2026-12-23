package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class RevenantTest {

    @TempDir Path temp;
    Path game;
    Revenant revenant;

    @BeforeEach
    void setUp() throws IOException {
        Path bundled = Files.createDirectories(temp.resolve("launcher/revenant-popww"));
        for (String name : new String[] {"popww.dll", "popww-dsoal.dll", "dsoal-aldrv.dll", "LICENSE",
                "PrinceOfPersia.exe"}) {
            Files.writeString(bundled.resolve(name), "fix " + name);
        }
        game = Files.createDirectories(temp.resolve("game"));
        Files.writeString(game.resolve("PrinceOfPersia.exe"), "original");
        revenant = new Revenant(temp.resolve("launcher"), game);
    }

    @Test
    void installsBesideTheOriginalAndRemovesEverythingItAdded() throws IOException {
        revenant.setEnabled(true, false);
        revenant.setEnabled(true, false);
        assertTrue(revenant.isInstalled());
        assertEquals("fix PrinceOfPersia.exe", Files.readString(game.resolve("popww-start.exe")));
        assertEquals("original", Files.readString(game.resolve("PrinceOfPersia.exe")));
        Files.writeString(game.resolve("popww.log"), "log");
        revenant.setEnabled(false, false);
        assertEquals(Set.of("PrinceOfPersia.exe"), names());
    }

    @Test
    void neverTouchesAnotherVersion() throws IOException {
        Files.writeString(game.resolve("popww.dll"), "newer");
        assertFalse(revenant.canToggle());
        revenant.setEnabled(true, false);
        revenant.setEnabled(false, false);
        assertEquals(Set.of("PrinceOfPersia.exe", "popww.dll"), names());
    }

    @Test
    void correctsTheHudOnlyInTheInstalledLibrary() throws IOException {
        Path real = Path.of("..", "third_party", "revenant-popww", "popww.dll");
        Path packaged = temp.resolve("launcher/revenant-popww/popww.dll");
        Files.copy(real, packaged, StandardCopyOption.REPLACE_EXISTING);
        // Left there by the first launcher version.
        Files.copy(real, game.resolve("popww.dll"));
        revenant.setEnabled(true, false);

        byte[] before = Files.readAllBytes(packaged);
        byte[] after = Files.readAllBytes(game.resolve("popww.dll"));
        assertEquals(before.length, after.length);
        int changed = 0;
        for (int i = 0; i < before.length; i++) {
            changed += before[i] == after[i] ? 0 : 1;
        }
        assertEquals(4, changed);
        assertEquals(-1, Files.mismatch(real, packaged));
        // With and without the button names, in both directions.
        revenant.setEnabled(true, true);
        assertFalse(Arrays.equals(after, Files.readAllBytes(game.resolve("popww.dll"))));
        assertTrue(revenant.canToggle());
        revenant.setEnabled(true, false);
        assertArrayEquals(after, Files.readAllBytes(game.resolve("popww.dll")));
        assertTrue(revenant.canToggle());
        revenant.setEnabled(false, false);
        assertEquals(Set.of("PrinceOfPersia.exe"), names());
    }

    private Set<String> names() throws IOException {
        try (Stream<Path> files = Files.list(game)) {
            return files.map(f -> f.getFileName().toString()).collect(Collectors.toSet());
        }
    }
}
