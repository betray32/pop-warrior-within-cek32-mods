package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Installs or removes revenant-popww, by Dennis Waldherr (MIT), which ships unmodified with the launcher.
 * The installed popww.dll gets {@link HudFix} and, when wanted, the names of {@link ButtonIcons}.
 * Its starter goes in under its own name, so the game's PrinceOfPersia.exe is never replaced.
 * A file that is there already but is not ours is never touched.
 */
public final class Revenant {

    static final String STARTER = "popww-start.exe";
    static final String SETTINGS = "popww.ini";
    private static final String LOG = "popww.log";
    /** Name in the package, and name in the game folder. */
    private static final Map<String, String> FILES = new LinkedHashMap<>();

    static {
        FILES.put("popww.dll", "popww.dll");
        FILES.put("popww-dsoal.dll", "popww-dsoal.dll");
        FILES.put("dsoal-aldrv.dll", "dsoal-aldrv.dll");
        FILES.put("LICENSE", "popww-LICENSE.txt");
        // Last, because isInstalled() looks for it: a half-finished install does not count.
        FILES.put("PrinceOfPersia.exe", STARTER);
    }

    private final Path bundled;
    private final Path gameDir;

    public Revenant(Path launcherDir, Path gameDir) {
        this.bundled = launcherDir.resolve("revenant-popww");
        this.gameDir = gameDir;
    }

    public Path starter() {
        return gameDir.resolve(STARTER);
    }

    public Path settings() {
        return gameDir.resolve(SETTINGS);
    }

    public boolean isInstalled() {
        return Files.isRegularFile(starter());
    }

    /** True when the package is complete and no other copy of these files is in the way. */
    public boolean canToggle() throws IOException {
        for (Map.Entry<String, String> file : FILES.entrySet()) {
            Path ours = bundled.resolve(file.getKey());
            Path theirs = gameDir.resolve(file.getValue());
            if (!Files.isRegularFile(ours) || Files.exists(theirs) && Files.mismatch(ours, theirs) >= 0
                    && !Arrays.equals(installed(file.getKey(), false), Files.readAllBytes(theirs))
                    && !Arrays.equals(installed(file.getKey(), true), Files.readAllBytes(theirs))) {
                return false;
            }
        }
        return true;
    }

    /** What a packaged file looks like in the game folder. */
    private byte[] installed(String name, boolean buttonIcons) throws IOException {
        byte[] content = Files.readAllBytes(bundled.resolve(name));
        if (!name.equals("popww.dll")) {
            return content;
        }
        byte[] corrected = HudFix.apply(content);
        return buttonIcons ? ButtonIcons.nameSigns(corrected) : corrected;
    }

    /** @param buttonIcons whether the game's font has the buttons */
    public void setEnabled(boolean enabled, boolean buttonIcons) throws IOException {
        if (!canToggle()) {
            return;
        }
        if (enabled) {
            for (Map.Entry<String, String> file : FILES.entrySet()) {
                Path target = gameDir.resolve(file.getValue());
                byte[] content = installed(file.getKey(), buttonIcons);
                // Also changes popww.dll between its versions above.
                if (!Files.exists(target) || !Arrays.equals(content, Files.readAllBytes(target))) {
                    Files.write(target, content);
                }
            }
        } else {
            Files.deleteIfExists(starter());
            for (String name : FILES.values()) {
                Files.deleteIfExists(gameDir.resolve(name));
            }
            // popww.ini stays: it is the player's settings, and the game itself never reads it.
            Files.deleteIfExists(gameDir.resolve(LOG));
        }
    }
}
