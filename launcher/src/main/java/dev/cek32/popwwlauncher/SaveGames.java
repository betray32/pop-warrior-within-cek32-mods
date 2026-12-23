package dev.cek32.popwwlauncher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Backs up and restores the player profiles, which hold the saved games. Steam has no cloud copy of them.
 * A backup is a zip file with the content of POPWWProfiles.
 */
final class SaveGames {

    record Profile(String name, Instant saved) {}

    static final int KEPT = 10;
    private static final String SHARED = "DefaultProfile.DAT";
    private static final int LIMIT = 32 * 1024 * 1024;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS");

    private final Path folder;
    private final Path backups;

    SaveGames(Path gameDir, Path backups) {
        this.folder = gameDir.resolve("POPWWProfiles");
        this.backups = backups;
    }

    /** Where the automatic copies go. */
    Path backups() {
        return backups;
    }

    List<Profile> profiles() throws IOException {
        List<Profile> profiles = new ArrayList<>();
        for (Path directory : list(folder)) {
            Path file = directory.resolve("Profile.DAT");
            if (Files.isRegularFile(file)) {
                profiles.add(new Profile(directory.getFileName().toString(),
                        Files.getLastModifiedTime(file).toInstant()));
            }
        }
        profiles.sort(Comparator.comparing(Profile::saved).reversed());
        return profiles;
    }

    void export(Path zip) throws IOException {
        if (profiles().isEmpty()) {
            throw new IOException("There are no saved games yet.");
        }
        write(zip, files());
    }

    /** Puts back the files of a backup. The saves of now are copied to the backups folder first. */
    void restore(Path zip) throws IOException {
        Map<String, byte[]> saved = read(zip);
        if (saved.keySet().stream().noneMatch(name -> name.endsWith("/Profile.DAT"))) {
            throw new IOException("That file is not a backup of Warrior Within saves.");
        }
        if (!profiles().isEmpty()) {
            write(backups.resolve("before-restore-" + STAMP.format(LocalDateTime.now()) + ".zip"), files());
        }
        // Everything is written beside its place first, so a full disk changes no save.
        for (Map.Entry<String, byte[]> entry : saved.entrySet()) {
            Path temporary = folder.resolve(entry.getKey() + ".new");
            Files.createDirectories(temporary.getParent());
            Files.write(temporary, entry.getValue());
        }
        for (String name : saved.keySet()) {
            Files.move(folder.resolve(name + ".new"), folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Removes a player's profile. A backup with only that profile is made first, so Restore brings it back. */
    void delete(String profile) throws IOException {
        Path directory = folder.resolve(profile);
        if (!isFileName(profile) || !Files.isRegularFile(directory.resolve("Profile.DAT"))) {
            throw new IOException("There is no profile with that name.");
        }
        List<Path> content = list(directory);
        if (content.stream().anyMatch(Files::isDirectory)) {
            throw new IOException("The profile's folder holds other folders; it was left as it is.");
        }
        Map<String, byte[]> files = new TreeMap<>();
        for (Path file : content) {
            String name = profile + "/" + file.getFileName();
            if (wanted(name)) {
                files.put(name, Files.readAllBytes(file));
            }
        }
        write(backups.resolve("deleted-" + STAMP.format(LocalDateTime.now()) + ".zip"), files);
        for (Path file : content) {
            Files.delete(file);
        }
        Files.delete(directory);
    }

    /** Keeps a copy when the saves changed since the last one, and only the newest copies. */
    void backUp() throws IOException {
        if (profiles().isEmpty()) {
            return;
        }
        Map<String, byte[]> now = files();
        List<Path> copies = new ArrayList<>(list(backups).stream()
                .filter(f -> f.getFileName().toString().matches("auto-[0-9_-]+\\.zip"))
                .sorted().toList());
        if (!copies.isEmpty() && holds(copies.get(copies.size() - 1), now)) {
            return;
        }
        Path copy = backups.resolve("auto-" + STAMP.format(LocalDateTime.now()) + ".zip");
        write(copy, now);
        copies.add(copy);
        for (int i = 0; i < copies.size() - KEPT; i++) {
            Files.delete(copies.get(i));
        }
    }

    private Map<String, byte[]> files() throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        if (Files.isRegularFile(folder.resolve(SHARED))) {
            files.put(SHARED, Files.readAllBytes(folder.resolve(SHARED)));
        }
        for (Profile profile : profiles()) {
            for (Path file : list(folder.resolve(profile.name()))) {
                String name = profile.name() + "/" + file.getFileName();
                if (Files.isRegularFile(file) && wanted(name)) {
                    files.put(name, Files.readAllBytes(file));
                }
            }
        }
        return files;
    }

    /** Only a file of a profile: nothing that could be written outside the profiles folder. */
    private static boolean wanted(String name) {
        if (name.equals(SHARED)) {
            return true;
        }
        String[] parts = name.split("/", -1);
        return parts.length == 2 && Arrays.stream(parts).allMatch(SaveGames::isFileName)
                && !name.endsWith(".new") && !name.endsWith(".cek32-backup");
    }

    /** A name Windows accepts, that stays inside its folder. */
    private static boolean isFileName(String name) {
        return !name.isBlank() && !name.startsWith(".") && !name.endsWith(".") && !name.endsWith(" ")
                && name.chars().noneMatch(c -> c < ' ' || "<>:\"|?*\\".indexOf(c) >= 0)
                && !name.matches("(?i)(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?");
    }

    /** False for a damaged copy too, so that a new one is made. */
    private static boolean holds(Path zip, Map<String, byte[]> files) {
        try {
            Map<String, byte[]> copy = read(zip);
            return copy.keySet().equals(files.keySet())
                    && copy.keySet().stream().allMatch(k -> Arrays.equals(copy.get(k), files.get(k)));
        } catch (IOException e) {
            return false;
        }
    }

    private static List<Path> list(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.toList();
        }
    }

    private static void write(Path zip, Map<String, byte[]> files) throws IOException {
        Files.createDirectories(zip.toAbsolutePath().getParent());
        Path temporary = zip.resolveSibling(zip.getFileName() + ".new");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temporary))) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                out.putNextEntry(new ZipEntry(file.getKey()));
                out.write(file.getValue());
            }
        }
        Files.move(temporary, zip, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Map<String, byte[]> read(Path zip) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        int total = 0;
        try (InputStream in = Files.newInputStream(zip); ZipInputStream entries = new ZipInputStream(in)) {
            for (ZipEntry entry; (entry = entries.getNextEntry()) != null; ) {
                if (!wanted(entry.getName())) {
                    continue;
                }
                ByteArrayOutputStream content = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = entries.read(buffer)) > 0; ) {
                    total += n;
                    if (total > LIMIT) {
                        throw new IOException("That file is too big to be a backup of saves.");
                    }
                    content.write(buffer, 0, n);
                }
                files.put(entry.getName(), content.toByteArray());
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("That file is damaged.", e); // unreadable entry names
        }
        return files;
    }
}
