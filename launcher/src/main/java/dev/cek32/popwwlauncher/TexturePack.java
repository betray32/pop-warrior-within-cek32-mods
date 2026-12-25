package dev.cek32.popwwlauncher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Sharper textures made on the player's own computer. They come from the game's artwork, so we do not ship them:
 * the folder "textures" beside the launcher holds one file for each, and a list of the archive files to change.
 *
 * <p>The game unpacks into a buffer of 1.5 MB and waits for ever for an entry that does not fit. A texture of
 * 512 x 512, the largest size in the original game, takes 350 KB.
 */
final class TexturePack {

    /** First line: the pack's name, different for each version of it. Then the keys of the archive files, one on each line. */
    static final String LIST = "files.txt";
    static final int LARGEST = 512;
    private static final int HEAD = 12;
    private static final int MARK = 0xeeffc099;
    private static final int SOLID = 5;
    private static final int SOFT = 7;

    /** Width, height and levels, then the packed pixels of all levels. */
    private record Texture(int width, int height, int levels, byte[] pixels) {

        static Texture read(Path file) {
            try {
                ByteBuffer data = ByteBuffer.wrap(Files.readAllBytes(file)).order(ByteOrder.LITTLE_ENDIAN);
                byte[] pixels = new byte[data.capacity() - HEAD];
                data.get(HEAD, pixels);
                Texture texture = new Texture(data.getInt(0), data.getInt(4), data.getInt(8), pixels);
                if (texture.width > LARGEST || texture.height > LARGEST) {
                    throw new IllegalArgumentException("Too large for the game: " + file);
                }
                return texture;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private final Set<Integer> files = new HashSet<>();
    private final Map<Integer, Path> textures = new HashMap<>();
    private final int id;

    private TexturePack(Path folder) throws IOException {
        CRC32 sum = new CRC32();
        List<String> lines = Files.readAllLines(folder.resolve(LIST));
        for (String line : lines.subList(1, lines.size())) {
            files.add(Integer.parseUnsignedInt(line.strip(), 16));
        }
        List<Path> found;
        try (var list = Files.list(folder)) {
            found = list.filter(file -> file.getFileName().toString().endsWith(".tex")).sorted().toList();
        }
        for (Path file : found) {
            String name = file.getFileName().toString();
            sum.update((name + Files.size(file)).getBytes());
            textures.put(Integer.parseUnsignedInt(name.substring(0, name.length() - 4), 16), file);
        }
        sum.update(String.join("\n", lines).getBytes());
        id = 1 + (int) (sum.getValue() % 1_000_000);
    }

    /** The pack in this folder, if there is a complete one. */
    static Optional<TexturePack> open(Path folder) {
        try {
            return exists(folder) ? Optional.of(new TexturePack(folder)) : Optional.empty();
        } catch (IOException | RuntimeException e) {
            System.err.println("Textures left out: " + e);
            return Optional.empty();
        }
    }

    static boolean exists(Path folder) {
        return Files.isRegularFile(folder.resolve(LIST));
    }

    Set<Integer> files() {
        return files;
    }

    /** Between 1 and 1,000,000; another pack has another one. */
    int id() {
        return id;
    }

    /** The unpacked archive file with our textures in the place of its own. */
    byte[] apply(byte[] data) {
        ByteBuffer file = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        ByteArrayOutputStream result = new ByteArrayOutputStream(2 * data.length);
        Map<Path, Texture> read = new HashMap<>();
        int copied = 0;
        for (int at = 0; at + 40 <= data.length; at++) {
            if (data[at + 4] != (byte) 0x99 || file.getInt(at + 4) != MARK
                    || file.getInt(at + 16) != -1 || file.getInt(at + 36) != 0xcad01234) {
                continue;
            }
            Path source = textures.get(file.getInt(at + 8));
            if (source == null) {
                continue;
            }
            Texture texture = read.computeIfAbsent(source, Texture::read);
            // Length without itself, the mark and the key; mark, key twice, -1, flags, size, ...
            int length = file.getInt(at);
            int end = at + 12 + length;
            int kind = file.getInt(at + 52);
            int start = kind == SOLID ? 72 : 68;
            if (length == start - 12) {
                // Only the head, with the same numbers as the entry with the pixels.
                size(file, at, texture);
                continue;
            }
            if (end > data.length || kind != SOLID && kind != SOFT
                    || length + 12 - (kind == SOLID ? 76 : 68) != packed(file.getInt(at + 56), file.getInt(at + 60),
                            file.getInt(at + 64), kind == SOFT)
                    || texture.pixels.length != packed(texture.width, texture.height, texture.levels, kind == SOFT)) {
                continue;
            }
            file.putInt(at, length + texture.pixels.length - packed(file.getInt(at + 56), file.getInt(at + 60),
                    file.getInt(at + 64), kind == SOFT));
            size(file, at, texture);
            result.write(data, copied, at + start - copied);
            result.writeBytes(texture.pixels);
            copied = kind == SOLID ? end - 4 : end;
            at = end - 1;
        }
        result.write(data, copied, data.length - copied);
        return result.toByteArray();
    }

    private static void size(ByteBuffer file, int at, Texture texture) {
        file.putShort(at + 24, (short) texture.width).putShort(at + 26, (short) texture.height)
                .putInt(at + 56, texture.width).putInt(at + 60, texture.height).putInt(at + 64, texture.levels);
    }

    /** Bytes of the picture and its smaller levels; no side goes below 8. */
    static int packed(int width, int height, int levels, boolean soft) {
        int size = 0;
        for (int i = 0; i <= levels && i < 13; i++) {
            size += Math.max(8, width >> i) * Math.max(8, height >> i) / (soft ? 1 : 2);
        }
        return size;
    }
}
