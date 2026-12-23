package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads and changes single values of an INI file. Comments and unknown keys are kept. */
public final class IniFile {

    private final Path file;
    private final List<String> lines;

    private IniFile(Path file, List<String> lines) {
        this.file = file;
        this.lines = lines;
    }

    public static IniFile open(Path file) throws IOException {
        // Latin-1 keeps every byte, whatever the player typed in it.
        return new IniFile(file, Files.isRegularFile(file)
                ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.ISO_8859_1))
                : new ArrayList<>());
    }

    public Optional<Integer> number(String section, String key) {
        int line = find(section, key);
        if (line < 0) {
            return Optional.empty();
        }
        String text = lines.get(line);
        try {
            return Optional.of(Integer.parseInt(text.substring(text.indexOf('=') + 1).strip()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public void set(String section, String key, int value) {
        String text = key + "=" + value;
        int line = find(section, key);
        if (line >= 0) {
            lines.set(line, text);
            return;
        }
        int header = header(section);
        if (header < 0) {
            if (!lines.isEmpty() && !lines.get(lines.size() - 1).isBlank()) {
                lines.add("");
            }
            lines.add("[" + section + "]");
            header = lines.size() - 1;
        }
        lines.add(header + 1, text);
    }

    public void save() throws IOException {
        Files.writeString(file, String.join("\r\n", lines) + "\r\n", StandardCharsets.ISO_8859_1);
    }

    private int header(String section) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).strip().equalsIgnoreCase("[" + section + "]")) {
                return i;
            }
        }
        return -1;
    }

    private int find(String section, String key) {
        int header = header(section);
        for (int i = header + 1; header >= 0 && i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.startsWith("[")) {
                return -1;
            }
            int equals = line.indexOf('=');
            if (equals > 0 && line.substring(0, equals).strip().equalsIgnoreCase(key)) {
                return i;
            }
        }
        return -1;
    }
}
