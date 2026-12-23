package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CinematicFixTest {

    @TempDir
    Path game;

    @Test
    void setsTheCrashingVideoAsideAndBringsItBack() throws IOException {
        Path video = video("steam");
        CinematicFix fix = new CinematicFix(game, 5);
        fix.setEnabled(true);
        fix.setEnabled(true);
        assertFalse(Files.exists(video));
        // Steam puts the file back when it checks the game.
        video("steam");
        fix.setEnabled(true);
        assertFalse(Files.exists(video));
        fix.setEnabled(false);
        assertEquals("steam", Files.readString(video));
    }

    @Test
    void leavesAnotherCopyAlone() throws IOException {
        Path video = video("from the DVD");
        new CinematicFix(game, 5).setEnabled(true);
        assertEquals("from the DVD", Files.readString(video));
    }

    private Path video(String content) throws IOException {
        Path video = game.resolve("Video/Cine/CINE0102.BIK");
        Files.createDirectories(video.getParent());
        return Files.writeString(video, content);
    }
}
