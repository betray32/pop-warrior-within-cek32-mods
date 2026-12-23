package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ControllersPageTest {

    private static final String SONY = "HID\\VID_054C&PID_0CE6&MI_03\\a";
    private static final String XBOX = "HID\\VID_045E&PID_02FF&IG_00\\b";
    private static final String BLUETOOTH = "HID\\{00001124}_VID&0002045E_PID&0B13&IG_00\\c";

    @Test
    void tellsWhatIsWrong() {
        assertTrue(ControllersPage.status("", true, false).startsWith("No pad"));
        assertTrue(ControllersPage.status(XBOX, false, true).endsWith("Nothing looks wrong."));
        assertTrue(ControllersPage.status(XBOX, true, true).contains("keyboard keys"));
        assertTrue(ControllersPage.status(SONY, false, false).contains("Steam Input looks off"));
        assertTrue(ControllersPage.status(SONY, true, false).startsWith("PlayStation pad found. "));
        assertTrue(ControllersPage.status(BLUETOOTH + "\n" + SONY, false, false).startsWith("Xbox pad found. "));
    }

    @Test
    void readsTheLayoutSteamLoadedLast(@TempDir Path steam) throws IOException {
        assertFalse(SteamLayout.sendsKeys(steam, 13500));
        assertFalse(SteamLayout.off(steam, 13500));
        Path keys = Files.writeString(steam.resolve("wasd.vdf"), "\"binding\" \"key_press W, , \"");
        Path pad = Files.writeString(steam.resolve("gamepad.vdf"), "\"binding\" \"xinput_button a, , \"");
        Path log = Files.createDirectories(steam.resolve("logs")).resolve("controller_ui.txt");
        String line = "[x] Loaded Config for Local Selection Path for App ID 13500, Controller 0: ";
        Files.writeString(log, line + pad + "\r\n" + line + keys + "\r\n");
        assertTrue(SteamLayout.sendsKeys(steam, 13500));
        Files.writeString(log, line + keys + "\r\n" + line + pad + "\r\n");
        assertFalse(SteamLayout.sendsKeys(steam, 13500));
        Files.writeString(log, line + keys + "\r\n" + line + steam.resolve("empty.vdf") + "\r\n");
        assertFalse(SteamLayout.sendsKeys(steam, 13500));
        assertTrue(SteamLayout.off(steam, 13500));
        // Another entry has settings of its own.
        assertFalse(SteamLayout.off(steam, 3000000000L));
    }

    @Test
    void knowsTheEntryOfTheLibrary() {
        assertEquals(13500, SteamLayout.entry(Map.of()));
        assertEquals(13500, SteamLayout.entry(Map.of("SteamGameId", "13500")));
        long added = 3000000000L << 32 | 0x02000000L;
        assertEquals(3000000000L, SteamLayout.entry(Map.of("SteamGameId", Long.toUnsignedString(added))));
    }
}
