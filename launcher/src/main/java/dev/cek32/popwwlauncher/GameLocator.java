package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Looks for the game: first where Steam keeps its games, then on every drive. It only reads folder names. */
final class GameLocator {

    /** Folders below a drive's root that are looked into. */
    private static final int DEPTH = 3;
    /** Neither games nor quick to read. */
    private static final Set<String> SKIPPED = Set.of("windows", "programdata", "users", "$recycle.bin",
            "system volume information", "recovery", "node_modules", "windowsapps", "windows.old");

    private final long deadline;

    /** @param patience how long the search on the drives may take, in milliseconds */
    GameLocator(long patience) {
        this.deadline = System.currentTimeMillis() + patience;
    }

    static boolean isGame(Path folder) {
        return Files.isRegularFile(folder.resolve("POP2.EXE"))
                && Files.isRegularFile(folder.resolve("PrinceOfPersia.exe"));
    }

    /** The game's folder when the player picked it, or one just above or below it. */
    static Path folderOf(Path picked) {
        if (isGame(picked)) {
            return picked;
        }
        if (picked.getParent() != null && isGame(picked.getParent())) {
            return picked.getParent();
        }
        return children(picked).stream().filter(GameLocator::isGame).findFirst().orElse(picked);
    }

    /**
     * @param libraries Steam's library folders
     * @param drives    where else to look
     * @param found     told about each game as soon as it turns up, once
     */
    void search(List<Path> libraries, Iterable<Path> drives, Consumer<Path> found) {
        Set<String> known = new LinkedHashSet<>();
        Consumer<Path> once = folder -> {
            if (known.add(folder.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT))) {
                found.accept(folder);
            }
        };
        libraries.forEach(library -> library(library, once));
        for (Path drive : drives) {
            // Deeper than the search below goes.
            children(drive.resolve("Program Files (x86)/Ubisoft/Ubisoft Game Launcher/games")).stream()
                    .filter(GameLocator::isGame).forEach(once);
            walk(drive, DEPTH, once);
        }
    }

    private static void library(Path library, Consumer<Path> found) {
        children(library.resolve("steamapps/common")).stream().filter(GameLocator::isGame).forEach(found);
    }

    private void walk(Path folder, int depth, Consumer<Path> found) {
        for (Path child : children(folder)) {
            if (System.currentTimeMillis() > deadline || Thread.currentThread().isInterrupted()) {
                return;
            }
            if (SKIPPED.contains(child.getFileName().toString().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (isGame(child)) {
                found.accept(child);
                continue;
            }
            library(child, found);
            if (depth > 1) {
                walk(child, depth - 1, found);
            }
        }
    }

    /** Empty when the folder is missing or may not be read. */
    private static List<Path> children(Path folder) {
        List<Path> children = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder,
                entry -> Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS))) {
            entries.forEach(children::add);
        } catch (IOException | java.nio.file.DirectoryIteratorException e) {
            // What was read so far is still good.
        }
        return children;
    }
}
