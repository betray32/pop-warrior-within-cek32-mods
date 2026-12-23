package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;

/** Decides where the game is: the remembered choice, the Steam scan, or asking the player. */
public final class GameLocator {

    private GameLocator() {}

    /**
     * @param remembered path the player picked earlier, or null
     * @param askPlayer  only called when nothing else works; empty means they cancelled
     */
    public static Optional<Path> locate(String remembered, Optional<Path> detected,
                                        Supplier<Optional<Path>> askPlayer) throws IOException {
        if (remembered != null && Files.isRegularFile(Path.of(remembered))) {
            return Optional.of(Path.of(remembered));
        }
        if (detected.isPresent()) {
            return detected;
        }
        Optional<Path> picked = askPlayer.get();
        if (picked.isPresent() && !isGame(picked.get())) {
            throw new IOException("That is not POP2.EXE:\n" + picked.get());
        }
        return picked;
    }

    static boolean isGame(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().equalsIgnoreCase("POP2.EXE");
    }
}
