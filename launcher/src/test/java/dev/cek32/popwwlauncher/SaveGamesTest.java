package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class SaveGamesTest {

    @TempDir Path temp;

    private Path save(String content) throws IOException {
        Path profile = Files.createDirectories(temp.resolve("game/POPWWProfiles/Prince")).resolve("Profile.DAT");
        return Files.writeString(profile, content);
    }

    private SaveGames saves() {
        return new SaveGames(temp.resolve("game"), temp.resolve("backups"));
    }

    private long copies(String prefix) throws IOException {
        try (Stream<Path> files = Files.list(temp.resolve("backups"))) {
            return files.filter(f -> f.getFileName().toString().startsWith(prefix)).count();
        }
    }

    @Test
    void exportsAndRestores() throws IOException {
        Path profile = save("first");
        Path zip = temp.resolve("export.zip");
        saves().export(zip);
        save("second");
        saves().restore(zip);
        assertEquals("first", Files.readString(profile));
        // What was there before the restore is kept.
        assertEquals(1, copies("before-restore-"));
        assertEquals("Prince", saves().profiles().get(0).name());
    }

    @Test
    void deletesAProfileThatRestoreCanBringBack() throws IOException {
        Path profile = save("mine");
        saves().delete("Prince");
        assertFalse(Files.exists(profile.getParent()));
        assertEquals(1, copies("deleted-"));
        Path zip;
        try (Stream<Path> files = Files.list(temp.resolve("backups"))) {
            zip = files.findFirst().orElseThrow();
        }
        saves().restore(zip);
        assertEquals("mine", Files.readString(profile));
        assertThrows(IOException.class, () -> saves().delete(".."));
    }

    @Test
    void keepsTheNewestCopiesAndOnlyWhenSomethingChanged() throws IOException, InterruptedException {
        for (int i = 0; i < SaveGames.KEPT + 3; i++) {
            save("save " + i);
            saves().backUp();
            saves().backUp();
            Thread.sleep(3);
        }
        assertEquals(SaveGames.KEPT, copies("auto-"));
    }

    @Test
    void refusesFilesThatAreNotBackups() throws IOException {
        Path profile = save("mine");
        Path zip = temp.resolve("other.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("../../Profile.DAT"));
            out.write(1);
            out.putNextEntry(new ZipEntry("notes.txt"));
            out.write(1);
        }
        assertThrows(IOException.class, () -> saves().restore(zip));
        assertEquals("mine", Files.readString(profile));
        assertFalse(Files.exists(temp.resolve("Profile.DAT")));
    }

    @Test
    void skipsNamesThatWindowsRejects() throws IOException {
        Path profile = save("mine");
        Path zip = temp.resolve("odd.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (String name : new String[] {"a|b/Profile.DAT", "a\tb/Profile.DAT", "CON/Profile.DAT", "Prince/Profile.DAT"}) {
                out.putNextEntry(new ZipEntry(name));
                out.write('z');
            }
        }
        saves().restore(zip);
        assertEquals("z", Files.readString(profile));
        assertEquals(1, saves().profiles().size());
    }

    @Test
    void aDamagedCopyDoesNotStopLaterOnes() throws IOException, InterruptedException {
        save("first");
        saves().backUp();
        try (Stream<Path> files = Files.list(temp.resolve("backups"))) {
            Path copy = files.findFirst().orElseThrow();
            Files.write(copy, java.util.Arrays.copyOf(Files.readAllBytes(copy), 20));
        }
        Thread.sleep(3);
        saves().backUp();
        assertEquals(2, copies("auto-"));
    }
}
