package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LauncherTest {

    static final Resolution QHD = new Resolution(2560, 1440);
    static final Resolution HD = new Resolution(1920, 1080);

    @TempDir Path temp;

    @Test
    void settingsRoundTripAndKeepTheRestOfTheFile() throws IOException {
        Path ini = temp.resolve("popww.ini");
        Files.writeString(ini, "; mine\r\n[Display]\r\nWidth=0\r\n\r\n[Hardware.CAPS]\r\nInvertFogRange=1\r\n");
        FixSettings wanted = new FixSettings(HD, ScreenStyle.WINDOW, EnumSet.of(GameMod.EAX), PadChoice.XBOX);
        wanted.write(ini, QHD);
        assertEquals(wanted, FixSettings.read(ini, QHD));
        String text = Files.readString(ini);
        assertTrue(text.contains("; mine\r\n") && text.contains("[Hardware.CAPS]\r\nInvertFogRange=1"));
        assertEquals(text.indexOf("Width="), text.lastIndexOf("Width="));
    }

    @Test
    void desktopResolutionIsStoredAsFollowTheDesktop() throws IOException {
        Path ini = temp.resolve("popww.ini");
        new FixSettings(QHD, ScreenStyle.FULLSCREEN, EnumSet.noneOf(GameMod.class), PadChoice.AUTOMATIC).write(ini, QHD);
        assertTrue(Files.readString(ini).contains("Width=0"));
        assertEquals(HD, FixSettings.read(ini, HD).resolution());
    }

    @Test
    void missingSettingsUseTheDefaultsOfTheFix() throws IOException {
        FixSettings settings = FixSettings.read(temp.resolve("none.ini"), QHD);
        assertEquals(ScreenStyle.FULLSCREEN, settings.style());
        assertEquals(EnumSet.complementOf(EnumSet.of(GameMod.REVENANT,
                GameMod.FIRST_BOSS_VIDEO, GameMod.INVERT_CAMERA,
                GameMod.LESS_HAZE)), settings.parts());
    }

    @Test
    void borderlessIsAWindowOfTheSizeOfTheDesktop() throws IOException {
        Path ini = temp.resolve("popww.ini");
        assertEquals(QHD, ScreenStyle.BORDERLESS.fit(HD, QHD, List.of(QHD, HD)));
        new FixSettings(QHD, ScreenStyle.BORDERLESS, EnumSet.noneOf(GameMod.class), PadChoice.AUTOMATIC).write(ini, QHD);
        assertEquals(ScreenStyle.BORDERLESS, FixSettings.read(ini, QHD).style());
        assertTrue(Files.readString(ini).contains("Fullscreen=0"));
    }

    @Test
    void windowNeedsAResolutionSmallerThanTheDesktop() {
        assertEquals(HD, ScreenStyle.WINDOW.fit(QHD, QHD, List.of(QHD, HD)));
        assertEquals(QHD, ScreenStyle.FULLSCREEN.fit(QHD, QHD, List.of(QHD, HD)));
    }

    @Test
    void keepsSteamArgumentsWhenStartingThroughTheFix() {
        GameCommand steam = GameCommand.from(new String[] {"C:\\Game\\PrinceOfPersia.exe", "-safe"},
                Path.of("C:\\Game"));
        assertEquals(List.of("C:\\Game\\popww-start.exe", "-safe"),
                steam.through(steam.gameDir().resolve(Revenant.STARTER)));
        assertEquals(Path.of("C:\\Game\\PrinceOfPersia.exe"),
                GameCommand.from(new String[0], Path.of("C:\\Game")).executable());
        // The folder the player chose wins over the one Steam starts.
        assertEquals(Path.of("D:\\Other\\PrinceOfPersia.exe"), GameCommand.from(
                new String[] {"C:\\Game\\PrinceOfPersia.exe"}, Path.of("D:\\Other")).executable());
    }

    @Test
    void readsSteamsLibraries() throws IOException {
        Path library = temp.resolve("library");
        Files.createDirectories(temp.resolve("steam/steamapps"));
        Files.writeString(temp.resolve("steam/steamapps/libraryfolders.vdf"),
                "\"path\"\t\t\"" + library.toString().replace("\\", "\\\\") + "\"");
        assertEquals(List.of(temp.resolve("steam"), library), SteamInstall.libraries(temp.resolve("steam")));
    }

    @Test
    void keepsAButtonSwitchOfEarlierVersions() throws IOException {
        Path ini = Files.writeString(temp.resolve("old.ini"), "[CEK32]\nButtonIcons=0\n");
        assertEquals(PadChoice.KEYBOARD, FixSettings.read(ini, QHD).pad());
        Files.writeString(ini, "[CEK32]\nButtonIcons=0\nController=2\n");
        assertEquals(PadChoice.PLAYSTATION, FixSettings.read(ini, QHD).pad());
        Files.writeString(ini, "[CEK32]\nController=9\n");
        assertEquals(PadChoice.AUTOMATIC, FixSettings.read(ini, QHD).pad());
    }
}
