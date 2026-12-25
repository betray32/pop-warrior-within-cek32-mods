package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class LzoTest {

    @Test
    void unpacksWhatItPacked() {
        Random random = new Random(7);
        for (int round = 0; round < 3000; round++) {
            byte[] data = new byte[1 + random.nextInt(round % 50 == 0 ? 0x20000 : 600)];
            int kinds = 1 + random.nextInt(round % 3 == 0 ? 256 : 4);
            for (int i = 0; i < data.length; i++) {
                data[i] = (byte) random.nextInt(kinds);
            }
            // Repetitions of all lengths and distances.
            for (int i = random.nextInt(8); i > 0; i--) {
                int length = random.nextInt(data.length);
                System.arraycopy(data, random.nextInt(data.length - length + 1), data,
                        random.nextInt(data.length - length + 1), length);
            }
            byte[] padded = new byte[data.length + 5];
            System.arraycopy(data, 0, padded, 3, data.length);
            assertArrayEquals(data, Lzo.unpack(Lzo.pack(padded, 3, data.length), data.length));
        }
    }

    @Test
    void makesRepetitionsShort() {
        byte[] data = new byte[0x20000];
        Arrays.fill(data, (byte) 5);
        assertTrue(Lzo.pack(data, 0, data.length).length < 600);
    }
}
