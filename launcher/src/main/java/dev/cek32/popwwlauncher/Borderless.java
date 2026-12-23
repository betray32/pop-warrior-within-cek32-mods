package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Runs borderless.ps1 beside the game. revenant-popww itself only knows fullscreen and a normal window. */
final class Borderless {

    private Borderless() {}

    static Process start(Path stateDir, Path gameDir) throws IOException {
        Path script = stateDir.resolve("borderless.ps1");
        Files.createDirectories(stateDir);
        try (InputStream in = Borderless.class.getResourceAsStream("borderless.ps1")) {
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
        }
        return new ProcessBuilder(List.of("powershell.exe", "-NoProfile", "-NonInteractive",
                "-WindowStyle", "Hidden", "-ExecutionPolicy", "Bypass", "-File", script.toString(),
                "-Game", gameDir.resolve("pop2.exe").toString()))
                .redirectErrorStream(true)
                .redirectOutput(stateDir.resolve("borderless.log").toFile())
                .start();
    }
}
