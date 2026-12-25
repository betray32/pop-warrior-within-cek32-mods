package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Lets the game use 4 GB of memory instead of 2, with one bit in the header of POP2.EXE ("large address aware"). */
final class MemoryFix {

    private static final int LARGE = 0x20;

    private final Path executable;

    MemoryFix(Path gameDir) {
        this.executable = gameDir.resolve("POP2.EXE");
    }

    void setEnabled(boolean enabled) throws IOException {
        if (!Files.isRegularFile(executable)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(executable);
        ByteBuffer file = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        try {
            int nt = file.getInt(0x3c);
            if (file.getInt(nt) != 0x4550 || file.getShort(nt + 24) != 0x10b) {
                return; // not a 32-bit program
            }
            short before = file.getShort(nt + 22);
            short after = (short) (enabled ? before | LARGE : before & ~LARGE);
            if (before == after) {
                return;
            }
            file.putShort(nt + 22, after);
        } catch (IndexOutOfBoundsException e) {
            return; // Not a program we understand.
        }
        Path temporary = executable.resolveSibling("POP2.EXE.new");
        Files.write(temporary, bytes);
        Files.move(temporary, executable, StandardCopyOption.REPLACE_EXISTING);
    }
}
