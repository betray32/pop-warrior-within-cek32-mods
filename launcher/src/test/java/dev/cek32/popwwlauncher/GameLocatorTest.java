package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameLocatorTest {

    @TempDir
    Path temp;

    @Test
    void findsTheGameInLibrariesAndOnDrivesOnce() throws IOException {
        Path steam = game("drive/SteamLibrary/steamapps/common/Prince of Persia The Warrior Within");
        Path copy = game("drive/Games/Old/PoP WW");
        Path ubisoft = game("drive/Program Files (x86)/Ubisoft/Ubisoft Game Launcher/games/Warrior Within");
        game("drive/Windows/Game");
        game("drive/a/b/c/too deep");
        Files.createDirectories(temp.resolve("drive/Half")); // Only one of the two programs.
        Files.writeString(temp.resolve("drive/Half/POP2.EXE"), "");
        List<Path> found = new ArrayList<>();
        new GameLocator(20_000).search(List.of(temp.resolve("drive/SteamLibrary"), temp.resolve("gone")),
                List.of(temp.resolve("drive"), temp.resolve("no disc")), found::add);
        assertEquals(steam, found.get(0));
        assertEquals(3, found.size());
        assertEquals(Set.of(steam, copy, ubisoft), Set.copyOf(found));
    }

    @Test
    void acceptsAFolderNextToTheGame() throws IOException {
        Path game = game("common/Warrior Within");
        assertEquals(game, GameLocator.folderOf(game));
        assertEquals(game, GameLocator.folderOf(temp.resolve("common")));
        assertEquals(game, GameLocator.folderOf(Files.createDirectories(game.resolve("Video"))));
        assertEquals(temp, GameLocator.folderOf(temp));
    }

    private Path game(String name) throws IOException {
        Path folder = Files.createDirectories(temp.resolve(name));
        Files.writeString(folder.resolve("POP2.EXE"), "");
        Files.writeString(folder.resolve("PrinceOfPersia.exe"), "");
        return folder;
    }
}
