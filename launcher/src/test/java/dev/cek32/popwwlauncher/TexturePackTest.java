package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TexturePackTest {

    @TempDir Path folder;

    @Test
    void packsColorsAndOpacity() {
        int[] pixels = new int[64 * 64];
        for (int i = 0; i < pixels.length; i++) {
            int x = i % 64;
            int y = i / 64;
            pixels[i] = 4 * x << 24 | 2 * x + 60 << 16 | 2 * y + 40 << 8 | x + y;
        }
        int[] back = unpack(Dxt.pack(pixels, 64, 64, true), true);
        int[] solid = pixels.clone();
        for (int i = 0; i < solid.length; i++) {
            solid[i] = i % 64 < 6 ? 0 : solid[i] | 0xff000000;
        }
        int[] holes = unpack(Dxt.pack(solid, 64, 64, false), false);
        for (int i = 0; i < pixels.length; i++) {
            assertEquals(pixels[i] >>> 24, back[i] >>> 24, 2);
            assertEquals(solid[i] >>> 24, holes[i] >>> 24);
            for (int shift = 0; shift < 24; shift += 8) {
                assertEquals(pixels[i] >> shift & 255, back[i] >> shift & 255, 10);
                if (i % 64 >= 6) {
                    assertEquals(pixels[i] >> shift & 255, holes[i] >> shift & 255, 10);
                }
            }
        }
    }

    private static int[] unpack(byte[] data, boolean dxt5) {
        return Dxt.unpack(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN), 64, 64, dxt5);
    }

    @Test
    void replacesTexturesOfBothKinds() throws IOException {
        for (boolean soft : new boolean[] {false, true}) {
            byte[] pixels = new byte[TexturePack.packed(64, 32, 3, soft)];
            Arrays.fill(pixels, (byte) 9);
            Files.write(folder.resolve("0d0a8f7b.tex"), ByteBuffer.allocate(12 + pixels.length)
                    .order(ByteOrder.LITTLE_ENDIAN).putInt(64).putInt(32).putInt(3).put(pixels).array());
            Files.writeString(folder.resolve(TexturePack.LIST), "ship\nff0d96ca\n");
            TexturePack pack = TexturePack.open(folder).orElseThrow();
            assertEquals(Set.of(0xff0d96ca), pack.files());

            byte[] original = entry(32, 16, 2, soft, (byte) 1);
            byte[] expected = entry(64, 32, 3, soft, (byte) 9);
            byte[] changed = pack.apply(original);
            assertArrayEquals(expected, changed);
            // Ours are not taken for the original again, and other textures stay.
            original[9]++;
            original[(soft ? 68 : 72) + 9]++;
            assertArrayEquals(original, pack.apply(original));
        }
    }

    /** An entry with only the head, one with the texture, and 5 bytes of something else. */
    private static byte[] entry(int width, int height, int levels, boolean soft, byte fill) {
        int pixels = TexturePack.packed(width, height, levels, soft);
        ByteBuffer file = ByteBuffer.allocate((soft ? 68 : 72) + (soft ? 68 : 76) + pixels + 5).order(ByteOrder.LITTLE_ENDIAN);
        for (int length : new int[] {soft ? 56 : 60, (soft ? 56 : 64) + pixels}) {
            int start = file.position();
            file.putInt(length).putInt(0xeeffc099).putInt(0x0d0a8f7b).putInt(0x0d0a8f7b).putInt(-1)
                    .putInt(0x100a000b).putShort((short) width).putShort((short) height).putInt(0).putInt(7)
                    .putInt(0xcad01234).putInt(0xff00ff).putInt(0xc0dec0de);
            file.putInt(soft ? 1 : 3).putInt(soft ? 7 : 5).putInt(width).putInt(height).putInt(levels);
            if (!soft) {
                file.putInt(0);
            }
            if (length > 60) {
                for (int i = 0; i < pixels; i++) {
                    file.put(fill);
                }
            }
            file.position(start + 12 + length);
        }
        return file.put("other".getBytes()).array();
    }

    @Test
    void refusesWhatTheGameCannotLoad() throws IOException {
        assertTrue(TexturePack.open(folder).isEmpty());
        Files.writeString(folder.resolve(TexturePack.LIST), "ship\nff0d96ca\n");
        Files.write(folder.resolve("0d0a8f7b.tex"), ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(1024).putInt(1024).putInt(0).array());
        TexturePack pack = TexturePack.open(folder).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> pack.apply(entry(32, 16, 2, true, (byte) 1)));
    }

    @Test
    void allowsMoreMemoryAndTakesItBack() throws IOException {
        byte[] original = new byte[512];
        ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN).putInt(0x3c, 128).putInt(128, 0x4550)
                .putShort(150, (short) 0x10f).putShort(152, (short) 0x10b);
        Path program = Files.write(folder.resolve("POP2.EXE"), original);
        MemoryFix fix = new MemoryFix(folder);
        fix.setEnabled(true);
        assertEquals(0x2f, Files.readAllBytes(program)[150]);
        fix.setEnabled(false);
        assertArrayEquals(original, Files.readAllBytes(program));
        Files.write(program, new byte[20]);
        fix.setEnabled(true);
        assertArrayEquals(new byte[20], Files.readAllBytes(program));
    }
}
