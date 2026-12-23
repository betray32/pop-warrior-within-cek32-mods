package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The game crashes in Steam's copy of the video after the first boss. It goes on without a video that is missing,
 * so this one is renamed. Another copy, such as the one from the DVD, is left alone.
 */
final class CinematicFix {

    static final long STEAM_SIZE = 119_639_906;

    private final Path video;
    private final Path aside;
    private final long size;

    CinematicFix(Path gameDir) {
        this(gameDir, STEAM_SIZE);
    }

    CinematicFix(Path gameDir, long size) {
        this.video = gameDir.resolve("Video/Cine/CINE0102.BIK");
        this.aside = video.resolveSibling("CINE0102.BIK.off");
        this.size = size;
    }

    void setEnabled(boolean enabled) throws IOException {
        if (enabled) {
            if (Files.isRegularFile(video) && Files.size(video) == size) {
                Files.move(video, aside, StandardCopyOption.REPLACE_EXISTING);
            }
        } else if (Files.isRegularFile(aside) && !Files.exists(video)) {
            Files.move(aside, video);
        }
    }
}
