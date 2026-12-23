package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Replaces files in prince.bf without overwriting any of its data. New versions go at the end of the archive
 * and only their positions in the index change, so undoing is putting the positions back and cutting the end off.
 *
 * <p>Format: a header, an index of (position, key) pairs, and files that start at multiples of 2048 with their
 * length. Packed files are a list of blocks: unpacked size, packed size, data. Equal sizes mean not packed.
 * One file is a table of (key, size) pairs. The game stops reading at that size, and waits for ever when a file
 * is longer, so a new version of the table goes with the new files.
 */
final class GameArchive {

    private static final int MAGIC = 0x474942; // "BIG"
    private static final int VERSION = 0x26;
    private static final int INDEX = 68;
    private static final int SECTOR = 2048;
    private static final int BLOCK = 0x20000;
    static final int SIZES = 0xfc000002;
    /** Last sector of an archive we changed: version, list of (entry number, old position), count, old length, this. */
    private static final long OURS = 0x31444150324b4543L; // "CEK2PAD1"

    private final Path file;

    GameArchive(Path file) {
        this.file = file;
    }

    /** The version of our changes, 0 for an original archive, or -1 for changes that were left half done. */
    int version() throws IOException {
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        try (FileChannel channel = FileChannel.open(file)) {
            ByteBuffer undo = undoList(channel);
            if (undo == null) {
                return 0;
            }
            // Cut off while the index was being written: some entries still point to the old files.
            long oldLength = Integer.toUnsignedLong(undo.getInt(SECTOR - 12));
            for (int i = 0; i < undo.getInt(SECTOR - 16); i++) {
                long at = INDEX + 8L * undo.getInt(SECTOR - 16 - 8 * (i + 1));
                if (Integer.toUnsignedLong(read(channel, at, 4).getInt(0)) < oldLength) {
                    return -1;
                }
            }
            return undo.getInt(0);
        }
    }

    /**
     * Gives each file with one of these keys, unpacked, to the editor, which changes and returns it or returns
     * null when it does not recognize it. In that case, or when a key is missing, nothing is changed.
     *
     * @param version any number but 0
     */
    boolean replace(int version, Set<Integer> keys, UnaryOperator<byte[]> editor) throws IOException {
        if (!Files.isRegularFile(file) || version() != 0) {
            return false;
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            long end = channel.size();
            ByteBuffer header = read(channel, 0, 16);
            if (header.getInt(0) != MAGIC || header.getInt(4) != VERSION || end % SECTOR != 0) {
                return false;
            }
            int count = header.getInt(8);
            ByteBuffer index = read(channel, INDEX, 8 * count);
            Set<Integer> missing = new HashSet<>(keys);
            Map<Integer, byte[]> changed = new LinkedHashMap<>();
            Map<Integer, Integer> sizes = new LinkedHashMap<>();
            int table = -1;
            for (int i = 0; i < count; i++) {
                int key = index.getInt(8 * i + 4);
                if (key == SIZES) {
                    table = i;
                } else if (missing.remove(key)) {
                    long position = Integer.toUnsignedLong(index.getInt(8 * i));
                    ByteBuffer packed = read(channel, position + 4, read(channel, position, 4).getInt(0));
                    byte[] edited = edit(packed, editor);
                    if (edited == null) {
                        return false;
                    }
                    changed.put(i, edited);
                    sizes.put(key, size(ByteBuffer.wrap(edited, 4, edited.length - 4).slice()));
                }
            }
            if (!missing.isEmpty() || table < 0) {
                return false;
            }
            long tablePosition = Integer.toUnsignedLong(index.getInt(8 * table));
            byte[] newTable = resize(read(channel, tablePosition, 4 + read(channel, tablePosition, 4).getInt(0)), sizes);
            if (newTable == null) {
                return false;
            }
            changed.put(table, newTable);

            ByteBuffer undo = little(SECTOR).putInt(0, version);
            Map<Integer, Integer> positions = new LinkedHashMap<>();
            long next = end;
            int entry = SECTOR - 16 - 8 * changed.size();
            for (Map.Entry<Integer, byte[]> replacement : changed.entrySet()) {
                positions.put(replacement.getKey(), Math.toIntExact(next));
                undo.putInt(entry, replacement.getKey()).putInt(entry + 4, index.getInt(8 * replacement.getKey()));
                entry += 8;
                write(channel, next, ByteBuffer.wrap(replacement.getValue()));
                next += replacement.getValue().length;
            }
            undo.putInt(SECTOR - 16, changed.size()).putInt(SECTOR - 12, Math.toIntExact(end))
                    .putLong(SECTOR - 8, OURS);
            write(channel, next, undo);
            // The index changes last: until then the game does not see any of this.
            channel.force(true);
            for (Map.Entry<Integer, Integer> position : positions.entrySet()) {
                write(channel, INDEX + 8L * position.getKey(), little(4).putInt(0, position.getValue()));
            }
            return true;
        } catch (RuntimeException e) {
            return false; // Not an archive we understand. Nothing was written yet.
        }
    }

    void undo() throws IOException {
        if (version() == 0) {
            return;
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            ByteBuffer undo = undoList(channel);
            for (int i = 0; i < undo.getInt(SECTOR - 16); i++) {
                int entry = SECTOR - 16 - 8 * (i + 1);
                write(channel, INDEX + 8L * undo.getInt(entry), little(4).putInt(0, undo.getInt(entry + 4)));
            }
            channel.force(true);
            channel.truncate(Integer.toUnsignedLong(undo.getInt(SECTOR - 12)));
        }
    }

    private static ByteBuffer undoList(FileChannel channel) throws IOException {
        if (channel.size() < 2 * SECTOR) {
            return null;
        }
        ByteBuffer last = read(channel, channel.size() - SECTOR, SECTOR);
        return last.getLong(SECTOR - 8) == OURS ? last : null;
    }

    /** The size of a packed file in the table: its length and its blocks, without the zeros at the end. */
    private static int size(ByteBuffer file) {
        file.order(ByteOrder.LITTLE_ENDIAN);
        int end = 0;
        while (end + 8 <= file.limit() && file.getInt(end) != 0) {
            end += 8 + file.getInt(end + 4);
        }
        return 4 + end;
    }

    /** The table with these sizes, padded to whole sectors, or null when one of the keys is not there. */
    private static byte[] resize(ByteBuffer table, Map<Integer, Integer> sizes) {
        Set<Integer> missing = new HashSet<>(sizes.keySet());
        for (int at = 4; at + 8 <= table.limit(); at += 8) {
            int key = table.getInt(at);
            if (missing.remove(key)) {
                table.putInt(at + 4, sizes.get(key));
            }
        }
        return missing.isEmpty()
                ? Arrays.copyOf(table.array(), (table.limit() + SECTOR - 1) / SECTOR * SECTOR) : null;
    }

    /** The same file with the blocks that the editor changed stored unpacked, or null. */
    private static byte[] edit(ByteBuffer file, UnaryOperator<byte[]> editor) {
        int blocks = 0;
        int unpackedSize = 0;
        int end = 0;
        while (end + 8 <= file.limit() && file.getInt(end) != 0) {
            unpackedSize += file.getInt(end);
            end += 8 + file.getInt(end + 4);
            blocks++;
        }
        byte[] before = new byte[unpackedSize];
        int[] starts = new int[blocks + 1];
        for (int i = 0, from = 0, to = 0; i < blocks; i++) {
            int size = file.getInt(from);
            byte[] packed = new byte[file.getInt(from + 4)];
            if (size > BLOCK) {
                return null;
            }
            file.get(from + 8, packed);
            System.arraycopy(packed.length == size ? packed : Lzo.unpack(packed, size), 0, before, to, size);
            from += 8 + packed.length;
            to += size;
            starts[i + 1] = from;
        }
        byte[] after = editor.apply(before.clone());
        if (after == null || after.length != before.length) {
            return null;
        }
        // Length, blocks, then zeros up to the next sector, as in the original files.
        ByteBuffer result = little((4 + unpackedSize + 8 * blocks + 16) / SECTOR * SECTOR + SECTOR);
        result.position(4);
        for (int i = 0, at = 0; i < blocks; i++) {
            int size = file.getInt(starts[i]);
            if (Arrays.equals(before, at, at + size, after, at, at + size)) {
                result.put(file.slice(starts[i], starts[i + 1] - starts[i]));
            } else {
                result.putInt(size).putInt(size).put(after, at, size);
            }
            at += size;
        }
        int length = (result.position() + 16 + SECTOR - 1) / SECTOR * SECTOR;
        result.putInt(0, length - 4);
        return Arrays.copyOf(result.array(), length);
    }

    private static ByteBuffer read(FileChannel channel, long position, int length) throws IOException {
        if (length < 0 || position + length > channel.size()) {
            throw new IllegalArgumentException("Outside the archive");
        }
        ByteBuffer buffer = little(length);
        while (buffer.hasRemaining()) {
            channel.read(buffer, position + buffer.position());
        }
        return buffer.flip();
    }

    private static void write(FileChannel channel, long position, ByteBuffer data) throws IOException {
        while (data.hasRemaining()) {
            position += channel.write(data, position);
        }
    }

    private static ByteBuffer little(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }
}
