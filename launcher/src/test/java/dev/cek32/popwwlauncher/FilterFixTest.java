package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FilterFixTest {

    @Test
    void bothJumpsLeadToTheLastPart() {
        int pass = Bytes.find(FilterFix.CODE, new byte[] {(byte) 0x8b, 0x44, 0x24, 4});
        assertEquals(pass, 7 + FilterFix.CODE[6]);
        assertEquals(pass, 14 + FilterFix.CODE[13]);
    }

    @Test
    void redirectsEveryCallAndPutsThemBack() {
        byte[] game = new byte[FilterFix.ROOM + 100];
        for (int i = 0; i < FilterFix.CALLS.length; i++) {
            System.arraycopy(FilterFix.original(i), 0, game, FilterFix.CALLS[i], 6);
        }
        byte[] before = game.clone();
        assertFalse(FilterFix.change(game, false));
        assertTrue(FilterFix.change(game, true));
        assertEquals((byte) 0xe8, game[FilterFix.CALLS[3]]);
        assertFalse(FilterFix.change(game, true));
        assertTrue(FilterFix.change(game, false));
        assertArrayEquals(before, game);
        // Another version of the game stays as it is.
        game[FilterFix.CALLS[15]] = 0;
        byte[] other = game.clone();
        assertFalse(FilterFix.change(game, true));
        assertArrayEquals(other, game);
    }
}
