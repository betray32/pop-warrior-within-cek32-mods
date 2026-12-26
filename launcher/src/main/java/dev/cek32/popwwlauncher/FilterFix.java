package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HexFormat;
import java.util.function.Predicate;

/**
 * Anisotropic filtering, which the game does not have: textures seen at an angle stay sharp.
 *
 * <p>Wherever POP2.EXE sets how a texture is made smaller, it now calls a few bytes of ours in the empty end of
 * its code. They turn "linear" into "anisotropic, 16 times" and pass everything else on as it is.
 */
final class FilterFix {

    private static final HexFormat HEX = HexFormat.of();

    /** Positions in this file equal positions in memory less 0x400000. */
    static final int ROOM = 0x4ba200;
    /** Each is "call [register + 0x114]", SetSamplerState, with D3DSAMP_MINFILTER. */
    static final int[] CALLS = {0x342eb1, 0x3430dd, 0x350103, 0x35014e, 0x3508bd, 0x3508f0, 0x350923, 0x3524f1,
            0x352ea5, 0x35716c, 0x35a313, 0x35a365, 0x35abfd, 0x35aca6, 0x3679a2, 0x3dec55};
    /** Which register each call uses. */
    private static final int[] REGISTERS = {2, 2, 2, 2, 2, 1, 2, 1, 2, 1, 1, 2, 2, 2, 0, 2};

    static final byte[] CODE = HEX.parseHex(
            "837c240c06" // cmp dword [esp + 12], D3DSAMP_MINFILTER
            + "7526" // jne pass
            + "837c241002" // cmp dword [esp + 16], D3DTEXF_LINEAR
            + "751f" // jne pass
            + "c744241003000000" // mov dword [esp + 16], D3DTEXF_ANISOTROPIC
            + "6a10" // push 16
            + "6a0a" // push D3DSAMP_MAXANISOTROPY
            + "ff742410" // push the sampler
            + "ff742410" // push the device
            + "8b0424" // mov eax, [esp]
            + "8b00" // mov eax, [eax]
            + "ff9014010000" // call [eax + 0x114]
            + "8b442404" // pass: mov eax, [esp + 4]
            + "8b00" // mov eax, [eax]
            + "ffa014010000"); // jmp [eax + 0x114]

    private final Path gameDir;

    FilterFix(Path gameDir) {
        this.gameDir = gameDir;
    }

    void setEnabled(boolean enabled) throws IOException {
        rewrite(gameDir, bytes -> change(bytes, enabled));
    }

    /** Writes POP2.EXE again if the change was made. */
    static void rewrite(Path gameDir, Predicate<byte[]> change) throws IOException {
        Path executable = gameDir.resolve("POP2.EXE");
        if (!Files.isRegularFile(executable)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(executable);
        if (!change.test(bytes)) {
            return;
        }
        Path temporary = executable.resolveSibling("POP2.EXE.new");
        Files.write(temporary, bytes);
        Files.move(temporary, executable, StandardCopyOption.REPLACE_EXISTING);
    }

    /** All of it or nothing: any byte that is not as expected means another version of the game. */
    static boolean change(byte[] bytes, boolean enabled) {
        if (!is(bytes, ROOM, enabled ? new byte[CODE.length] : CODE)) {
            return false;
        }
        for (int i = 0; i < CALLS.length; i++) {
            if (!is(bytes, CALLS[i], enabled ? original(i) : ours(i))) {
                return false;
            }
        }
        put(bytes, ROOM, enabled ? CODE : new byte[CODE.length]);
        for (int i = 0; i < CALLS.length; i++) {
            put(bytes, CALLS[i], enabled ? ours(i) : original(i));
        }
        return true;
    }

    static byte[] original(int i) {
        return new byte[] {(byte) 0xff, (byte) (0x90 + REGISTERS[i]), 0x14, 1, 0, 0};
    }

    /** A call of the same length: 5 bytes and one that does nothing. */
    private static byte[] ours(int i) {
        return ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
                .put((byte) 0xe8).putInt(ROOM - CALLS[i] - 5).put((byte) 0x90).array();
    }

    private static boolean is(byte[] bytes, int at, byte[] expected) {
        return at + expected.length <= bytes.length
                && java.util.Arrays.equals(bytes, at, at + expected.length, expected, 0, expected.length);
    }

    private static void put(byte[] bytes, int at, byte[] what) {
        System.arraycopy(what, 0, bytes, at, what.length);
    }
}
