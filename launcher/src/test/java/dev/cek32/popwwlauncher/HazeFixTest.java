package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class HazeFixTest {

    @Test
    void makesTheVeilTransparentAndPutsItBack() {
        byte[] game = new byte[HazeFix.CODE + 100];
        System.arraycopy(HazeFix.ORIGINAL, 0, game, HazeFix.CODE, HazeFix.ORIGINAL.length);
        byte[] before = game.clone();
        assertFalse(HazeFix.change(game, false));
        assertTrue(HazeFix.change(game, true));
        assertEquals(HazeFix.CODE + 4, Arrays.mismatch(before, game));
        assertFalse(HazeFix.change(game, true));
        assertTrue(HazeFix.change(game, false));
        assertArrayEquals(before, game);
        // Another version of the game stays as it is.
        game[HazeFix.CODE] = 1;
        assertFalse(HazeFix.change(game, true));
        assertFalse(HazeFix.change(new byte[10], true));
    }
}
