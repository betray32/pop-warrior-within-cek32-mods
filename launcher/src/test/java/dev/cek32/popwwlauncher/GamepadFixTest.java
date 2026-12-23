package dev.cek32.popwwlauncher;

import static org.junit.jupiter.api.Assertions.assertSame;
import java.util.Optional;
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
        assertEquals(64 + 14 * 32, Files.size(table));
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

    @Test
    void movesAProfilesButtonsToTheConnectedPadAndKeepsTheChoice() {
        byte[] xbox = GamepadFix.corrected(profile(GamepadFix.UNKNOWN_PAD));
        byte[] moved = GamepadFix.following(xbox, PadBrand.Id.STEAM);
        assertEquals(xbox.length, moved.length);
        assertSame(moved, GamepadFix.following(moved, PadBrand.Id.STEAM));
        byte[] back = GamepadFix.following(moved, new PadBrand.Id(0x045e, 0x02ff));
        assertArrayEquals(moved, GamepadFix.following(back, PadBrand.Id.STEAM));
    }

    @Test
    void givesTheUsualButtonsToAProfileThatHasNone() {
        byte[] bare = GamepadFix.following(profile(new int[0]), PadBrand.Id.STEAM);
        ByteBuffer data = ByteBuffer.wrap(bare).order(ByteOrder.LITTLE_ENDIAN);
        int first = GameProfiles.FIRST_SECTION + 12;
        assertEquals(data.getInt(GameProfiles.FIRST_SECTION + 8),
                GamepadFix.checksum(bare, first, data.getInt(GameProfiles.FIRST_SECTION + 4)));
        int pads = 0;
        for (int i = 0; i < data.getInt(first + 2); i++) {
            pads += bare[first + 6 + 8 * i + 2] == 2 ? 1 : 0;
        }
        assertEquals(22, pads);
    }

    @Test
    void replacesTheRecordOfEarlierVersions() throws IOException {
        Path table = game.resolve("gamepads.dat");
        byte[] old = java.util.Arrays.copyOf(new byte[32], 64);
        System.arraycopy(GamepadFix.PAD, 0, old, 32, 32);
        old[61] = 0x26;
        old[63] = 0x27;
        Files.write(table, old);
        GamepadFix fix = new GamepadFix(game);
        fix.setEnabled(true);
        assertEquals(32 + 14 * 32, Files.size(table));
        assertEquals(0x27, Files.readAllBytes(table)[61]);
        fix.setEnabled(false);
        assertArrayEquals(new byte[32], Files.readAllBytes(table));
    }

    @Test
    void turnsTheCameraBothWaysAndNothingElse() {
        byte[] normal = GamepadFix.corrected(profile(GamepadFix.UNKNOWN_PAD));
        assertSame(normal, GamepadFix.turned(normal, false));
        byte[] inverted = GamepadFix.turned(normal, true);
        int changed = 0;
        for (int i = 0; i < normal.length; i++) {
            changed += normal[i] == inverted[i] || i >= 34 && i < 38 ? 0 : 1;
        }
        assertEquals(2, changed);
        assertArrayEquals(normal, GamepadFix.turned(inverted, false));
        // A camera on other axes is the player's choice.
        byte[] own = profile(GamepadFix.UNKNOWN_PAD);
        assertSame(own, GamepadFix.turned(own, true));
    }

    @Test
    void findsThePadTheGameWillSee() {
        String sony = "HID\\VID_054C&PID_0CE6&MI_03\\a";
        String series = "HID\\VID_045E&PID_02FF&IG_00\\b";
        assertEquals(Optional.of(PadBrand.Id.STEAM), PadBrand.seenByGame(sony, true));
        assertEquals(Optional.empty(), PadBrand.seenByGame(sony, false));
        assertEquals(Optional.of(new PadBrand.Id(0x045e, 0x02ff)), PadBrand.seenByGame(series, false));
        assertEquals(Optional.empty(), PadBrand.seenByGame("", true));
    }
}
