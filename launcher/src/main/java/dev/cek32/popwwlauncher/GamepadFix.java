package dev.cek32.popwwlauncher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.zip.CRC32;

/**
 * Gives Xbox One and Series pads on a cable or the wireless adapter their proper buttons.
 *
 * <p>Windows shows these pads to old games as 045E:02FF, which neither gamepads.dat nor revenant-popww v0.1
 * lists. The game then uses its layout for unknown pads: block on Start, and a camera on axes the pad lacks.
 * This adds the pad to gamepads.dat, for new profiles, and corrects profiles that still have that layout.
 *
 * <p>The game also turns the camera left when the right stick goes right. That is corrected for all these pads.
 */
public final class GamepadFix {

    private static final int RECORD = 32;
    private static final int CONTROLS = 1;
    private static final int FIRST_SECTION = GameProfiles.FIRST_SECTION;
    private static final int BINDING = 8;
    private static final byte GAMEPAD = 2;
    private static final int NONE = 0xff;

    /** Vendor, product and speed, then the buttons and axes revenant-popww gives other Xbox pads,
     * but with the camera's left and right the other way round. */
    static final byte[] PAD = bytes(0x5e, 0x04, 0xff, 0x02, 0, 0, 0x80, 0x3f,
            0, 1, 2, 3, NONE, 8, 0x25, 0x24, 9, NONE, 7, 6,
            0x30, 0x33, 0x31, 0x32, 0x22, 0x21, 0x23, 0x20, 0x28, 0x27, 0x29, 0x26);

    /** The Xbox pads and Steam's virtual pad that revenant-popww adds to the table when they are missing. */
    private static final int[][] PADS = {{0x045e, 0x02ff}, {0x045e, 0x028e}, {0x045e, 0x0719}, {0x045e, 0x02d1},
            {0x045e, 0x02dd}, {0x045e, 0x02e3}, {0x045e, 0x02ea}, {0x045e, 0x0b00}, {0x045e, 0x0b05},
            {0x045e, 0x0b12}, {0x045e, 0x0b13}, {0x045e, 0x0b20}, {0x045e, 0x0b22}, {0x28de, 0x11ff}};
    /** Camera to one side and to the other, and the two directions of the right stick. */
    private static final int CAMERA_A = 0x2a;
    private static final int CAMERA_B = 0x29;
    private static final int STICK_LEFT = 0x26;
    private static final int STICK_RIGHT = 0x27;

    /** The action each button and axis of a record belongs to. */
    private static final int[] ACTIONS = {0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 9, 8,
            0x0c, 0x0d, 0x0e, 0x0f, 0x27, 0x26, 0x28, 0x25, 0x2b, 0x2a, 0x2c, 0x29};
    /** What the game gives an unknown pad, in the same order. */
    static final int[] UNKNOWN_PAD = {0, 1, 3, 4, 5, 2, 6, 7, 9, 10, 8, 11,
            0x30, 0x33, 0x31, 0x32, 0x22, 0x21, 0x23, 0x20, 0x2c, 0x2b, 0x2d, 0x2a};

    private final Path table;
    private final GameProfiles profiles;

    public GamepadFix(Path gameDir) {
        this.table = gameDir.resolve("gamepads.dat");
        this.profiles = new GameProfiles(gameDir);
    }

    public void setEnabled(boolean enabled) throws IOException {
        if (Files.isRegularFile(table)) {
            byte[] before = Files.readAllBytes(table);
            byte[] after = enabled ? withPads(withoutPads(before)) : withoutPads(before);
            if (!Arrays.equals(after, before)) {
                Path temporary = table.resolveSibling("gamepads.dat.new");
                Files.write(temporary, after);
                Files.move(temporary, table, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        if (enabled) {
            for (Path profile : profiles.players()) {
                correct(profile);
            }
        }
    }

    private static void correct(Path profile) throws IOException {
        byte[] before = Files.readAllBytes(profile);
        byte[] after = corrected(before);
        if (after != before) {
            GameProfiles.replace(profile, after);
        }
    }

    private static byte[] withPads(byte[] table) {
        if (table.length % RECORD != 0) {
            return table;
        }
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        result.writeBytes(table);
        for (int[] pad : PADS) {
            byte[] record = record(pad);
            boolean known = false;
            for (int i = 0; i < table.length; i += RECORD) {
                known |= Arrays.equals(table, i, i + 4, record, 0, 4);
            }
            if (!known) {
                result.writeBytes(record);
            }
        }
        return result.toByteArray();
    }

    /** Takes our records off the end, also the one of earlier versions, which had the camera inverted. */
    private static byte[] withoutPads(byte[] table) {
        int end = table.length;
        while (end >= RECORD && ours(Arrays.copyOfRange(table, end - RECORD, end))) {
            end -= RECORD;
        }
        return end == table.length ? table : Arrays.copyOf(table, end);
    }

    private static boolean ours(byte[] record) {
        if (record[RECORD - 3] == STICK_LEFT && record[RECORD - 1] == STICK_RIGHT) {
            record[RECORD - 3] = STICK_RIGHT;
            record[RECORD - 1] = STICK_LEFT;
        }
        return Arrays.stream(PADS).anyMatch(pad -> Arrays.equals(record, record(pad)));
    }

    private static byte[] record(int[] pad) {
        byte[] record = PAD.clone();
        ByteBuffer.wrap(record).order(ByteOrder.LITTLE_ENDIAN).putShort((short) pad[0]).putShort((short) pad[1]);
        return record;
    }

    /** Turns the camera the way the right stick points, or the other way if the player wants that. */
    void turnCamera(boolean inverted) throws IOException {
        for (Path profile : profiles.players()) {
            byte[] before = Files.readAllBytes(profile);
            byte[] after = turned(before, inverted);
            if (after != before) {
                GameProfiles.replace(profile, after);
            }
        }
    }

    /** The same array when nothing had to change, or when the player put the camera on something else. */
    static byte[] turned(byte[] profile, boolean inverted) {
        try {
            ByteBuffer in = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
            int data = FIRST_SECTION + 12;
            if (in.getInt(0) != 0x34504f50 || in.getInt(FIRST_SECTION) != CONTROLS) { // "POP4"
                return profile;
            }
            int length = in.getInt(FIRST_SECTION + 4);
            int count = in.getInt(data + 2);
            if (in.getShort(data) != 0x101 || count < 0 || count > 1000 || length != 6 + BINDING * count + 8
                    || in.getInt(FIRST_SECTION + 8) != checksum(profile, data, length)) {
                return profile;
            }
            byte[] result = profile.clone();
            int found = 0;
            for (int at = data + 6; at < data + 6 + BINDING * count; at += BINDING) {
                boolean first = profile[at] == CAMERA_A;
                if (profile[at + 2] != GAMEPAD || !first && profile[at] != CAMERA_B) {
                    continue;
                }
                PadBrand.Id pad = new PadBrand.Id(in.getShort(at + 3) & 0xffff, in.getShort(at + 5) & 0xffff);
                byte code = profile[at + 7];
                if (pad.vendor() != 0x045e && !pad.equals(PadBrand.Id.STEAM)
                        || code != STICK_LEFT && code != STICK_RIGHT) {
                    return profile;
                }
                result[at + 7] = (byte) (first == inverted ? STICK_LEFT : STICK_RIGHT);
                found++;
            }
            if (found != 2 || Arrays.equals(result, profile)) {
                return profile;
            }
            ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(FIRST_SECTION + 8, checksum(result, data, length));
            return result;
        } catch (IndexOutOfBoundsException e) {
            return profile;
        }
    }

    /** Ties the pad buttons of every profile to the pad that is about to be used. */
    void follow(PadBrand.Id pad) throws IOException {
        for (Path profile : profiles.players()) {
            byte[] before = Files.readAllBytes(profile);
            byte[] after = following(before, pad);
            if (after != before) {
                GameProfiles.replace(profile, after);
            }
        }
    }

    /**
     * The profile with its pad buttons on this pad. The player's choice of buttons is kept when it was made on
     * an Xbox pad; a profile with no pad buttons, or with those of another kind of pad, gets the usual ones.
     * The same array when nothing had to change, or when it is not a profile we understand.
     */
    static byte[] following(byte[] profile, PadBrand.Id pad) {
        try {
            ByteBuffer in = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
            int data = FIRST_SECTION + 12;
            if (in.getInt(0) != 0x34504f50 || in.getInt(FIRST_SECTION) != CONTROLS) { // "POP4"
                return profile;
            }
            int length = in.getInt(FIRST_SECTION + 4);
            int count = in.getInt(data + 2);
            int bindings = data + 6;
            int end = bindings + BINDING * count;
            if (in.getShort(data) != 0x101 || count <= 0 || count > 1000 || length != 6 + BINDING * count + 8
                    || in.getInt(FIRST_SECTION + 8) != checksum(profile, data, length)) {
                return profile;
            }

            List<byte[]> kept = new ArrayList<>();
            Map<Integer, Integer> chosen = new TreeMap<>();
            boolean elsewhere = false;
            for (int at = bindings; at < end; at += BINDING) {
                byte[] binding = Arrays.copyOfRange(profile, at, at + BINDING);
                if (binding[2] != GAMEPAD) {
                    kept.add(binding);
                    continue;
                }
                int vendor = in.getShort(at + 3) & 0xffff;
                int product = in.getShort(at + 5) & 0xffff;
                elsewhere |= vendor != pad.vendor() || product != pad.product();
                if (vendor == 0x045e || new PadBrand.Id(vendor, product).equals(PadBrand.Id.STEAM)) {
                    chosen.put(binding[0] & 0xff, binding[7] & 0xff);
                }
            }
            boolean bound = kept.size() < count;
            if (bound && !elsewhere) {
                return profile;
            }
            // The layout for unknown pads is nobody's choice.
            boolean unknown = !chosen.isEmpty() && IntStream.range(0, ACTIONS.length)
                    .allMatch(i -> Integer.valueOf(UNKNOWN_PAD[i]).equals(chosen.get(ACTIONS[i])));
            if (chosen.isEmpty() || unknown) {
                chosen.clear();
                for (int i = 0; i < ACTIONS.length; i++) {
                    if ((PAD[8 + i] & 0xff) != NONE) {
                        chosen.put(ACTIONS[i], PAD[8 + i] & 0xff);
                    }
                }
            }
            chosen.forEach((action, code) -> kept.add(new byte[] {(byte) (int) action, 2, GAMEPAD,
                    (byte) pad.vendor(), (byte) (pad.vendor() >> 8),
                    (byte) pad.product(), (byte) (pad.product() >> 8), (byte) (int) code}));
            // The game lists them by action, and within one by slot.
            kept.sort(Comparator.<byte[]>comparingInt(b -> b[0] & 0xff).thenComparingInt(b -> b[1]));

            int newLength = 6 + BINDING * kept.size() + 8;
            byte[] result = new byte[profile.length - length + newLength];
            ByteBuffer out = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
            out.put(profile, 0, bindings);
            kept.forEach(out::put);
            out.put(profile, end, profile.length - end);
            out.putInt(FIRST_SECTION + 4, newLength);
            out.putInt(data + 2, kept.size());
            out.putInt(FIRST_SECTION + 8, checksum(result, data, newLength));
            return result;
        } catch (IndexOutOfBoundsException e) {
            return profile;
        }
    }

    /** The profile with the pad's proper buttons, or the same array when there is nothing to correct. */
    static byte[] corrected(byte[] profile) {
        try {
            ByteBuffer in = ByteBuffer.wrap(profile).order(ByteOrder.LITTLE_ENDIAN);
            int data = FIRST_SECTION + 12;
            if (in.getInt(0) != 0x34504f50 || in.getInt(FIRST_SECTION) != CONTROLS) { // "POP4"
                return profile;
            }
            int length = in.getInt(FIRST_SECTION + 4);
            int count = in.getInt(data + 2);
            int bindings = data + 6;
            int end = bindings + BINDING * count;
            if (in.getShort(data) != 0x101 || count < 0 || count > 1000 || length != 6 + BINDING * count + 8
                    || in.getInt(FIRST_SECTION + 8) != checksum(profile, data, length)) {
                return profile;
            }

            Map<Integer, Integer> unknown = new HashMap<>();
            Map<Integer, Integer> proper = new HashMap<>();
            for (int i = 0; i < ACTIONS.length; i++) {
                unknown.put(ACTIONS[i], UNKNOWN_PAD[i]);
                proper.put(ACTIONS[i], PAD[8 + i] & 0xff);
            }
            // A binding is: action, slot, device, vendor and product, code.
            Map<Integer, Integer> current = new HashMap<>();
            ByteArrayOutputStream kept = new ByteArrayOutputStream();
            for (int at = bindings; at < end; at += BINDING) {
                byte[] binding = Arrays.copyOfRange(profile, at, at + BINDING);
                if (binding[2] == GAMEPAD) {
                    int action = binding[0] & 0xff;
                    if (!Arrays.equals(binding, 3, 7, PAD, 0, 4)
                            || current.put(action, binding[7] & 0xff) != null) {
                        return profile;
                    }
                    int code = proper.getOrDefault(action, NONE);
                    if (code == NONE) {
                        continue;
                    }
                    binding[7] = (byte) code;
                }
                kept.writeBytes(binding);
            }
            if (!current.equals(unknown)) {
                return profile; // The player chose other buttons.
            }

            int newLength = 6 + kept.size() + 8;
            byte[] result = new byte[profile.length - length + newLength];
            ByteBuffer out = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
            out.put(profile, 0, bindings).put(kept.toByteArray()).put(profile, end, profile.length - end);
            out.putInt(FIRST_SECTION + 4, newLength);
            out.putInt(data + 2, kept.size() / BINDING);
            out.putInt(FIRST_SECTION + 8, checksum(result, data, newLength));
            return result;
        } catch (IndexOutOfBoundsException e) {
            return profile; // Not a profile we understand.
        }
    }

    /** CRC-32 without the final inversion. */
    static int checksum(byte[] data, int offset, int length) {
        CRC32 crc = new CRC32();
        crc.update(data, offset, length);
        return ~(int) crc.getValue();
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }

    static int[] actions() {
        return ACTIONS.clone();
    }
}
