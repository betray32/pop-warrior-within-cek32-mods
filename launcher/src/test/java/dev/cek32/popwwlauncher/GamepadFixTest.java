package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GamepadFixTest {

    @TempDir Path game;

    @Test
    void addsThePadToTheTableOnceAndRemovesIt() throws IOException {
        Path table = game.resolve("gamepads.dat");
        byte[] original = new byte[64];
        Files.write(table, original);
        GamepadFix fix = new GamepadFix(game);
        fix.setEnabled(true);
        fix.setEnabled(true);
        assertEquals(96, Files.size(table));
        fix.setEnabled(false);
        assertArrayEquals(original, Files.readAllBytes(table));
    }

    @Test
    void correctsAProfileWithTheLayoutForUnknownPadsAndKeepsABackup() throws IOException {
        byte[] before = profile(GamepadFix.UNKNOWN_PAD);
        Path file = Files.createDirectories(game.resolve("POPWWProfiles/player")).resolve("Profile.DAT");
        Files.write(file, before);
        new GamepadFix(game).setEnabled(true);

        byte[] after = Files.readAllBytes(file);
        assertArrayEquals(before, Files.readAllBytes(game.resolve("POPWWProfiles/player.Profile.cek32-backup")));
        // Landscape camera and an unused action have no button on this pad.
        assertEquals(before.length - 16, after.length);
        ByteBuffer data = ByteBuffer.wrap(after).order(ByteOrder.LITTLE_ENDIAN);
        int length = data.getInt(30);
        assertEquals(GamepadFix.checksum(after, 38, length), data.getInt(34));
        assertEquals(23, data.getInt(40));
        assertEquals(0x39, after[44 + 7]); // the keyboard stays
        for (int at = 44; at < 44 + 23 * 8; at += 8) {
            if (after[at] == 7) {
                assertEquals(0x24, after[at + 7]); // block on the right trigger
            }
        }
        assertEquals("rest", new String(after, after.length - 4, 4));
        assertSame(after, GamepadFix.corrected(after));
    }

    @Test
    void leavesButtonsThePlayerChose() {
        int[] codes = GamepadFix.UNKNOWN_PAD.clone();
        codes[7] = 5;
        byte[] chosen = profile(codes);
        assertSame(chosen, GamepadFix.corrected(chosen));
        byte[] damaged = profile(GamepadFix.UNKNOWN_PAD);
        damaged[60]++;
        assertSame(damaged, GamepadFix.corrected(damaged));
        byte[] other = "not a profile".getBytes();
        assertSame(other, GamepadFix.corrected(other));
    }

    /** One keyboard binding, one pad binding per action, and four bytes of other sections. */
    private static byte[] profile(int[] codes) {
        int count = codes.length + 1;
        int length = 6 + 8 * count + 8;
        ByteBuffer out = ByteBuffer.allocate(38 + length + 4).order(ByteOrder.LITTLE_ENDIAN);
        out.put("POP4".getBytes()).position(26);
        out.putInt(1).putInt(length).putInt(0).putShort((short) 0x101).putInt(count);
        out.put(new byte[] {0, 0, 0, 0, 0, 0, 0, 0x39});
        for (int i = 0; i < codes.length; i++) {
            out.put(new byte[] {(byte) GamepadFix.actions()[i], 2, 2, 0x5e, 0x04, (byte) 0xff, 0x02, (byte) codes[i]});
        }
        out.putFloat(0.44f).putFloat(1f).put("rest".getBytes());
        out.putInt(34, GamepadFix.checksum(out.array(), 38, length));
        return out.array();
    }
}
