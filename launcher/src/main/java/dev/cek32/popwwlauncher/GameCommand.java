package dev.cek32.popwwlauncher;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The command Steam hands us through %command%, or the game in the folder the player chose. */
public record GameCommand(List<String> command) {

    /** @param folder the player's choice; Steam's command is only used when it starts the same game */
    static GameCommand from(String[] args, Path folder) {
        if (args.length > 0) {
            GameCommand steam = new GameCommand(List.of(args));
            if (folder.toAbsolutePath().normalize().equals(steam.gameDir().normalize())) {
                return steam;
            }
        }
        return new GameCommand(List.of(folder.resolve("PrinceOfPersia.exe").toString()));
    }

    public Path executable() {
        return Path.of(command.get(0)).toAbsolutePath();
    }

    public Path gameDir() {
        return executable().getParent();
    }

    /** The same command, started through another program. */
    public List<String> through(Path starter) {
        List<String> result = new ArrayList<>(command);
        result.set(0, starter.toString());
        return result;
    }
}
