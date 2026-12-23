package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
        revenant.setEnabled(true);
        revenant.setEnabled(true);
        assertTrue(revenant.isInstalled());
        assertEquals("fix PrinceOfPersia.exe", Files.readString(game.resolve("popww-start.exe")));
        assertEquals("original", Files.readString(game.resolve("PrinceOfPersia.exe")));
        Files.writeString(game.resolve("popww.log"), "log");
        revenant.setEnabled(false);
        assertEquals(Set.of("PrinceOfPersia.exe"), names());
    }

    @Test
    void neverTouchesAnotherVersion() throws IOException {
        Files.writeString(game.resolve("popww.dll"), "newer");
        assertFalse(revenant.canToggle());
        revenant.setEnabled(true);
        revenant.setEnabled(false);
        assertEquals(Set.of("PrinceOfPersia.exe", "popww.dll"), names());
    }

    private Set<String> names() throws IOException {
        try (Stream<Path> files = Files.list(game)) {
            return files.map(f -> f.getFileName().toString()).collect(Collectors.toSet());
        }
    }
}
