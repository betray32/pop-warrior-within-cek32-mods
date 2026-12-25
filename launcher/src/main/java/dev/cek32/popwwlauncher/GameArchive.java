package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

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
    /**
     * The game first reads 0x20000 bytes of a file and crashes unless they hold a whole block with its sizes.
     * A full block that is not packed is too long for that, so ours are half as large.
     */
    private static final int OURS_MOST = BLOCK / 2;
    static final int SIZES = 0xfc000002;
    /** Files edited at the same time. */
    private static final int AT_ONCE = 8;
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
            int last = undo.capacity();
            long oldLength = Integer.toUnsignedLong(undo.getInt(last - 12));
            for (int i = 0; i < undo.getInt(last - 16); i++) {
                long at = INDEX + 8L * undo.getInt(undoEntry(i, last));
                if (Integer.toUnsignedLong(read(channel, at, 4).getInt(0)) < oldLength) {
                    return -1;
                }
            }
            return undo.getInt(last - SECTOR);
        }
    }

    /**
     * Gives each file with one of these keys, unpacked, to the editor, which changes and returns it or returns
     * null when it does not recognize it. In that case, or when a key is missing, nothing is changed.
     *
     * @param version any number but 0
     */
    boolean replace(int version, Set<Integer> keys, UnaryOperator<byte[]> editor) throws IOException {
        return replace(version, keys, (key, data) -> editor.apply(data));
    }

    boolean replace(int version, Set<Integer> keys, BiFunction<Integer, byte[], byte[]> editor) throws IOException {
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
            List<Integer> entries = new ArrayList<>();
            int table = -1;
            for (int i = 0; i < count; i++) {
                int key = index.getInt(8 * i + 4);
                if (key == SIZES) {
                    table = i;
                } else if (missing.remove(key)) {
                    entries.add(i);
                }
            }
            if (!missing.isEmpty() || table < 0) {
                return false;
            }
            entries.add(table);
            return append(channel, end, version, index, entries, editor);
        } catch (RuntimeException e) {
            return false; // Not an archive we understand. Nothing was written yet.
        }
    }

    /**
     * The archive always ends with the list to undo everything, also while this is not finished.
     *
     * @param entries places in the index; the table of sizes is the last one
     */
    private static boolean append(FileChannel channel, long end, int version, ByteBuffer index,
            List<Integer> entries, BiFunction<Integer, byte[], byte[]> editor) throws IOException {
        ByteBuffer undo = little(SECTOR * undoSectors(entries.size()));
        int last = undo.capacity();
        undo.putInt(last - SECTOR, version);
        for (int i = 0; i < entries.size(); i++) {
            int at = undoEntry(i, last);
            undo.putInt(at, entries.get(i)).putInt(at + 4, index.getInt(8 * entries.get(i)));
        }
        undo.putInt(last - 16, entries.size()).putInt(last - 12, Math.toIntExact(end)).putLong(last - 8, OURS);

        Map<Integer, Integer> positions = new LinkedHashMap<>();
        Map<Integer, Integer> sizes = new LinkedHashMap<>();
        long next = end;
        boolean done = false;
        try {
            for (int from = 0; from < entries.size() - 1; from += AT_ONCE) {
                List<Integer> some = entries.subList(from, Math.min(from + AT_ONCE, entries.size() - 1));
                List<ByteBuffer> packed = new ArrayList<>();
                for (int entry : some) {
                    long position = Integer.toUnsignedLong(index.getInt(8 * entry));
                    packed.add(read(channel, position + 4, read(channel, position, 4).getInt(0)));
                }
                List<Optional<byte[]>> edited = IntStream.range(0, some.size()).parallel().mapToObj(i ->
                        Optional.ofNullable(edit(packed.get(i),
                                data -> editor.apply(index.getInt(8 * some.get(i) + 4), data)))).toList();
                for (int i = 0; i < some.size(); i++) {
                    if (edited.get(i).isEmpty()) {
                        return false;
                    }
                    byte[] file = edited.get(i).get();
                    sizes.put(index.getInt(8 * some.get(i) + 4),
                            size(ByteBuffer.wrap(file, 4, file.length - 4).slice()));
                    positions.put(some.get(i), Math.toIntExact(next));
                    next = append(channel, next, file, undo);
                }
            }
            int table = entries.get(entries.size() - 1);
            long tablePosition = Integer.toUnsignedLong(index.getInt(8 * table));
            byte[] newTable =
                    resize(read(channel, tablePosition, 4 + read(channel, tablePosition, 4).getInt(0)), sizes);
            if (newTable == null) {
                return false;
            }
            positions.put(table, Math.toIntExact(next));
            append(channel, next, newTable, undo);
            // The index changes last: until then the game does not see any of this.
            channel.force(true);
            for (Map.Entry<Integer, Integer> position : positions.entrySet()) {
                write(channel, INDEX + 8L * position.getKey(), little(4).putInt(0, position.getValue()));
            }
            done = true;
            return true;
        } catch (RuntimeException e) {
            return false;
        } finally {
            if (!done && positions.size() < entries.size()) {
                channel.truncate(end);
            }
        }
    }

    /** Writes the list to undo behind the file first, so that the archive never ends without it. */
    private static long append(FileChannel channel, long at, byte[] file, ByteBuffer undo) throws IOException {
        write(channel, at + file.length, undo.duplicate().order(ByteOrder.LITTLE_ENDIAN).clear());
        write(channel, at, ByteBuffer.wrap(file));
        return at + file.length;
    }

    /** The last sector starts with the version and ends with 16 bytes; the entries go backwards from there. */
    private static int undoSectors(int entries) {
        return entries <= (SECTOR - 16 - 8) / 8 ? 1 : 1 + (8 * entries - (SECTOR - 24) + SECTOR - 1) / SECTOR;
    }

    private static int undoEntry(int i, int length) {
        int inLast = (SECTOR - 16 - 8) / 8;
        return i < inLast ? length - 16 - 8 * (i + 1) : length - SECTOR - 8 * (i - inLast + 1);
    }

    void undo() throws IOException {
        if (version() == 0) {
            return;
        }
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            ByteBuffer undo = undoList(channel);
            int last = undo.capacity();
            for (int i = 0; i < undo.getInt(last - 16); i++) {
                int entry = undoEntry(i, last);
                write(channel, INDEX + 8L * undo.getInt(entry), little(4).putInt(0, undo.getInt(entry + 4)));
            }
            channel.force(true);
            channel.truncate(Integer.toUnsignedLong(undo.getInt(last - 12)));
        }
    }

    private static ByteBuffer undoList(FileChannel channel) throws IOException {
        if (channel.size() < 2 * SECTOR) {
            return null;
        }
        ByteBuffer last = read(channel, channel.size() - SECTOR, SECTOR);
        if (last.getLong(SECTOR - 8) != OURS) {
            return null;
        }
        int length = SECTOR * undoSectors(last.getInt(SECTOR - 16));
        return read(channel, channel.size() - length, length);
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

    /** The same file with the blocks that the editor changed packed again, or null. It may have another length. */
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
        if (after == null) {
            return null;
        }
        // Length, blocks, then zeros up to the next sector, as in the original files.
        int most = Math.max(before.length, after.length) + 8 * (2 * blocks + after.length / OURS_MOST + 1);
        ByteBuffer result = little((4 + most + 16) / SECTOR * SECTOR + SECTOR);
        result.position(4);
        int at = 0;
        for (int i = 0; i < blocks; i++) {
            int size = file.getInt(starts[i]);
            if (after.length != before.length
                    && (at + size > after.length || !Arrays.equals(before, at, at + size, after, at, at + size))) {
                break; // from here on nothing is where it was
            }
            if (Arrays.equals(before, at, at + size, after, at, at + size)) {
                result.put(file.slice(starts[i], starts[i + 1] - starts[i]));
            } else {
                pack(result, after, at, at + size);
            }
            at += size;
        }
        pack(result, after, at, after.length);
        int length = (result.position() + 16 + SECTOR - 1) / SECTOR * SECTOR;
        result.putInt(0, length - 4);
        return Arrays.copyOf(result.array(), length);
    }

    private static void store(ByteBuffer result, byte[] data, int from, int to) {
        for (int at = from; at < to; at += OURS_MOST) {
            int size = Math.min(OURS_MOST, to - at);
            result.putInt(size).putInt(size).put(data, at, size);
        }
    }

    /** Packed when that makes it shorter. */
    private static void pack(ByteBuffer result, byte[] data, int from, int to) {
        for (int at = from; at < to; at += BLOCK) {
            int size = Math.min(BLOCK, to - at);
            byte[] packed = Lzo.pack(data, at, size);
            if (packed.length < size - size / 32) {
                result.putInt(size).putInt(packed.length).put(packed);
            } else {
                store(result, data, at, at + size);
            }
        }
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
