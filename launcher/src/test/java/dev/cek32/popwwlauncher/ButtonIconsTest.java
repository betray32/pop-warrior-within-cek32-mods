package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ButtonIconsTest {

    private static final int KEY = 0xff000001;

    @TempDir Path game;

    /** The table of sizes, and a file of two blocks: a packed one (19 times "a") and one stored as it is. */
    private Path archive() throws IOException {
        byte[] packed = HexFormat.of().parseHex("1261" + "300000" + "110000");
        ByteBuffer file = ByteBuffer.allocate(6144).order(ByteOrder.LITTLE_ENDIAN);
        file.putInt(0, 0x474942).putInt(4, 0x26).putInt(8, 2).putInt(68, 2048).putInt(72, KEY)
                .putInt(76, 4096).putInt(80, GameArchive.SIZES);
        file.position(2048);
        file.putInt(2044).putInt(19).putInt(packed.length).put(packed).putInt(4).putInt(4).put("tail".getBytes());
        file.putInt(4096, 2044).putInt(4100, 5).putInt(4104, 50).putInt(4108, KEY).putInt(4112, 4 + 8 + 8 + 8 + 4);
        return Files.write(game.resolve("prince.bf"), file.array());
    }

    @Test
    void replacesAFileAndPutsTheOriginalBack() throws IOException {
        Path path = archive();
        byte[] original = Files.readAllBytes(path);
        GameArchive archive = new GameArchive(path);
        assertTrue(archive.replace(7, Set.of(KEY), data -> {
            assertEquals("a".repeat(19) + "tail", new String(data));
            data[0] = 'b';
            return data;
        }));
        assertEquals(7, archive.version());
        ByteBuffer changed = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(6144, changed.getInt(68));
        assertEquals(19, changed.getInt(6144 + 4));
        assertEquals(19, changed.getInt(6144 + 8));
        assertEquals('b', changed.get(6144 + 12));
        // The game reads as much as the table says: the length and both blocks.
        int table = changed.getInt(76);
        assertEquals(8192, table);
        assertEquals(50, changed.getInt(table + 8));
        assertEquals(KEY, changed.getInt(table + 12));
        assertEquals(4 + 8 + 19 + 8 + 4, changed.getInt(table + 16));
        assertArrayEquals(Arrays.copyOfRange(original, 80, 6144), Arrays.copyOfRange(changed.array(), 80, 6144));
        // Cut off before the index was changed: recognized, and put back.
        ByteBuffer half = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
        Files.write(path, half.putInt(68, 2048).array());
        assertEquals(-1, archive.version());
        archive.undo();
        assertArrayEquals(original, Files.readAllBytes(path));
        assertTrue(archive.replace(7, Set.of(KEY), data -> {
            data[0] = 'b';
            return data;
        }));
        // Never twice on top of each other.
        assertFalse(archive.replace(7, Set.of(KEY), data -> data));
        archive.undo();
        archive.undo();
        assertArrayEquals(original, Files.readAllBytes(path));
    }

    @Test
    void leavesUnknownFilesAlone() throws IOException {
        Path path = archive();
        byte[] original = Files.readAllBytes(path);
        assertFalse(new GameArchive(path).replace(7, Set.of(KEY), data -> null));
        assertFalse(new GameArchive(path).replace(7, Set.of(KEY, 5), data -> data));
        Path program = Files.write(game.resolve("POP2.EXE"), new byte[0x500000]);
        ButtonIcons icons = new ButtonIcons(game);
        assertFalse(icons.show(PadBrand.XBOX));
        assertFalse(icons.show(null));
        assertArrayEquals(original, Files.readAllBytes(path));
        assertArrayEquals(new byte[0x500000], Files.readAllBytes(program));
    }

    @Test
    void namesTheButtonsInTheLibraryWeShip() throws IOException {
        byte[] library = Files.readAllBytes(Path.of("..", "third_party", "revenant-popww", "popww.dll"));
        byte[] named = ButtonIcons.nameSigns(HudFix.apply(library));
        assertEquals(library.length, named.length);
        byte[] signs = new byte[ButtonIcons.SIGNS.length];
        for (int i = 0; i < signs.length; i++) {
            signs[i] = (byte) ButtonIcons.SIGNS[i];
        }
        assertTrue(Bytes.find(named, signs) > 0);
        // A second time finds nothing to do, and unknown files stay as they are.
        assertArrayEquals(named, ButtonIcons.nameSigns(named));
        assertArrayEquals(new byte[100], ButtonIcons.nameSigns(new byte[100]));
    }

    @Test
    void recognizesThePad() {
        String keyboard = "HID\\VID_045E&PID_00DB&MI_00\\8&1\n";
        String xbox = "HID\\VID_045E&PID_02FF&IG_00\\8&2\n";
        String steam = "HID\\VID_045E&PID_028E&IG_00\\8&3\n";
        String cable = "HID\\VID_054C&PID_0CE6&MI_03\\8&4\n";
        String bluetooth = "HID\\{00001124-0000-1000-8000-00805F9B34FB}_VID&0002054C_PID&09CC\\8&5\n";
        assertEquals(PadBrand.XBOX, PadBrand.of(keyboard));
        assertEquals(PadBrand.XBOX, PadBrand.of(keyboard + cable + xbox));
        assertEquals(PadBrand.PLAYSTATION, PadBrand.of(keyboard + cable));
        assertEquals(PadBrand.PLAYSTATION, PadBrand.of(keyboard + bluetooth + steam));
    }
}
