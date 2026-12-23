package dev.cek32.popwwlauncher;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the game image on the player's machine. No artwork is shipped in the repo:
 * a cover.jpg/png next to the launcher wins, otherwise Steam's own library cache is used.
 */
public final class CoverArt {

    private static final String APP_ID = "13500";

    private CoverArt() {}

    public static Optional<BufferedImage> load(Path launcherDir, Optional<Path> steamDir) {
        return find(launcherDir, steamDir).flatMap(file -> {
            try {
                return Optional.ofNullable(ImageIO.read(file.toFile()));
            } catch (IOException e) {
                return Optional.empty();
            }
        });
    }

    static Optional<Path> find(Path launcherDir, Optional<Path> steamDir) {
        for (String name : new String[] {"cover.jpg", "cover.png"}) {
            Path custom = launcherDir.resolve(name);
            if (Files.isRegularFile(custom)) {
                return Optional.of(custom);
            }
        }
        if (steamDir.isEmpty()) {
            return Optional.empty();
        }
        Path cache = steamDir.get().resolve("appcache").resolve("librarycache");
        Path legacy = cache.resolve(APP_ID + "_library_hero.jpg");
        if (Files.isRegularFile(legacy)) {
            return Optional.of(legacy);
        }
        Path appCache = cache.resolve(APP_ID);
        if (!Files.isDirectory(appCache)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.walk(appCache, 2)) {
            return files.filter(f -> f.getFileName().toString().equals("library_hero.jpg")).findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
