package dev.cek32.popwwlauncher;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The command Steam hands us through %command%, or the installed game if opened by hand. */
public record GameCommand(List<String> command) {

    /** @param installedGame POP2.EXE, only used when Steam gave no command */
    public static GameCommand from(String[] args, Path installedGame) {
        return new GameCommand(args.length > 0
                ? List.of(args)
                : List.of(installedGame.resolveSibling("PrinceOfPersia.exe").toString()));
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
