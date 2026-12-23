package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds Steam and the game, which may live in any Steam library. */
public final class SteamInstall {

    private static final String GAME = "steamapps/common/Prince of Persia The Warrior Within/POP2.EXE";

    private SteamInstall() {}

    public static Optional<Path> steamDir(CommandRunner runner) throws IOException {
        CommandRunner.Result result =
                runner.run(List.of("reg", "query", "HKCU\\Software\\Valve\\Steam", "/v", "SteamPath"));
        Matcher matcher = Pattern.compile("SteamPath\\s+REG_SZ\\s+(.+)").matcher(result.output());
        return matcher.find() ? Optional.of(Path.of(matcher.group(1).strip())) : Optional.empty();
    }

    public static Optional<Path> findGame(Path steamDir) throws IOException {
        List<Path> libraries = new ArrayList<>(List.of(steamDir));
        Path index = steamDir.resolve("steamapps/libraryfolders.vdf");
        if (Files.isRegularFile(index)) {
            Matcher matcher = Pattern.compile("\"path\"\\s+\"([^\"]+)\"")
                    .matcher(Files.readString(index, StandardCharsets.UTF_8));
            while (matcher.find()) {
                libraries.add(Path.of(matcher.group(1).replace("\\\\", "\\")));
            }
        }
        return libraries.stream().map(l -> l.resolve(GAME)).filter(Files::isRegularFile).findFirst();
    }
}
