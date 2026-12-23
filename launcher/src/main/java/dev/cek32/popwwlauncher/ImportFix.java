package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Fills in the "import address table" entry that the header of POP2.EXE leaves empty.
 *
 * <p>The fix loads its library by moving the game's import table outside the program. Without that entry
 * Windows then loads no library at all, and the game crashes as soon as it starts. The entry is set to the
 * section that holds the imports, as Microsoft Detours does. Only these 8 bytes of the header change.
 */
public final class ImportFix {

    private static final int IMPORTS = 1;
    private static final int IAT = 12;

    private final Path executable;

    public ImportFix(Path gameDir) {
        this.executable = gameDir.resolve("POP2.EXE");
    }

    public void setEnabled(boolean enabled) throws IOException {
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
            int directories = nt + 24 + 96;
            int imports = file.getInt(directories + 8 * IMPORTS);
            int entry = directories + 8 * IAT;
            int section = nt + 24 + file.getShort(nt + 20);
            for (int i = file.getShort(nt + 6); i > 0; i--, section += 40) {
                int size = file.getInt(section + 8);
                int start = file.getInt(section + 12);
                if (imports < start || imports >= start + size) {
                    continue;
                }
                boolean empty = file.getInt(entry) == 0 && file.getInt(entry + 4) == 0;
                boolean ours = file.getInt(entry) == start && file.getInt(entry + 4) == size;
                if (enabled ? !empty : !ours) {
                    return;
                }
                file.putInt(entry, enabled ? start : 0).putInt(entry + 4, enabled ? size : 0);
                Path temporary = executable.resolveSibling("POP2.EXE.new");
                Files.write(temporary, bytes);
                Files.move(temporary, executable, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
        } catch (IndexOutOfBoundsException e) {
            // Not a program we understand; leave it alone.
        }
    }
}
