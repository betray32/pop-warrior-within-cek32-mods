package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GameProfilesTest {

    @TempDir Path game;

    @Test
    void movesBackupsOutOfPlayerFolders() throws IOException {
        Path kept = Files.createDirectories(game.resolve("POPWWProfiles/kept"));
        Path deleted = Files.createDirectories(game.resolve("POPWWProfiles/deleted"));
        Files.write(kept.resolve("Profile.DAT"), new byte[] {1});
        Files.write(kept.resolve("Profile.cek32-backup"), new byte[] {2});
        Files.write(deleted.resolve("Profile.cek32-backup"), new byte[] {3});
        new GameProfiles(game).moveOldBackups();

        assertTrue(Files.exists(kept.resolve("Profile.DAT")));
        assertFalse(Files.exists(kept.resolve("Profile.cek32-backup")));
        assertFalse(Files.exists(deleted));
        assertArrayEquals(new byte[] {2},
                Files.readAllBytes(game.resolve("POPWWProfiles/kept.Profile.cek32-backup")));
        assertArrayEquals(new byte[] {3},
                Files.readAllBytes(game.resolve("POPWWProfiles/deleted.Profile.cek32-backup")));
    }

    @Test
    void changesOnlyTheChosenOptionsInEveryProfile() throws IOException {
        Path folder = Files.createDirectories(game.resolve("POPWWProfiles/player"));
        Path profile = folder.resolve("Profile.DAT");
        Path common = game.resolve("POPWWProfiles/DefaultProfile.DAT");
        Path safe = game.resolve("POPWWProfiles/SafeProfile.DAT");
        byte[] before = sample();
        for (Path file : new Path[] {profile, common, safe}) {
            Files.write(file, before);
        }
        GameProfiles profiles = new GameProfiles(game);
        assertEquals(1, profiles.read().get(GameOption.SUBTITLES));
        profiles.write(Map.of(GameOption.SUBTITLES, 0, GameOption.MUSIC, 40));

        Map<GameOption, Integer> after = profiles.read();
        assertEquals(0, after.get(GameOption.SUBTITLES));
        assertEquals(40, after.get(GameOption.MUSIC));
        assertEquals(100, after.get(GameOption.VOICES));
        assertEquals(40, GameProfiles.options(Files.readAllBytes(common)).get(GameOption.MUSIC));
        assertArrayEquals(before, Files.readAllBytes(safe));
        assertArrayEquals(before, Files.readAllBytes(game.resolve("POPWWProfiles/player.Profile.cek32-backup")));
    }

    @Test
    void ignoresDamagedFilesAndUnknownValues() {
        byte[] damaged = sample();
        damaged[40]++;
        assertFalse(GameProfiles.options(damaged).containsKey(GameOption.MUSIC));
        assertSame(damaged, GameProfiles.changed(damaged, Map.of(GameOption.MUSIC, 10)));
        assertTrue(GameProfiles.options("other".getBytes()).isEmpty());
        byte[] same = sample();
        assertSame(same, GameProfiles.changed(same, Map.of(GameOption.MUSIC, 100)));
    }

    /** The sound and game sections, everything at the game's defaults. */
    static byte[] sample() {
        ByteBuffer out = ByteBuffer.allocate(26 + 2 * (12 + 26)).order(ByteOrder.LITTLE_ENDIAN);
        out.put("POP4".getBytes()).position(26);
        out.putInt(4).putInt(26).putInt(0).putShort((short) 0x100);
        out.putFloat(1).putFloat(1).putFloat(1).putInt(1).putInt(1).putInt(0);
        out.putInt(8).putInt(26).putInt(0).putShort((short) 0x102);
        out.putInt(1).putInt(1).putInt(2).putInt(1).putInt(1).putInt(1);
        for (int section : new int[] {26, 64}) {
            out.putInt(section + 8, GamepadFix.checksum(out.array(), section + 12, 26));
        }
        return out.array();
    }
}
