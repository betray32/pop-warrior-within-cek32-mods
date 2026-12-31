package dev.cek32.popwwlauncher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowTest {

    @TempDir
    Path temp;

    @Test
    void everyPageFitsInEveryLanguageAlsoWithManyProfiles() throws Exception {
        Path game = temp.resolve("game");
        for (int i = 0; i < 7; i++) {
            Files.write(Files.createDirectories(game.resolve("POPWWProfiles/Player" + i)).resolve("Profile.DAT"),
                    new byte[1]);
        }
        Resolution desktop = new Resolution(2560, 1440);
        List<String> cut = new ArrayList<>();
        for (Language language : Language.values()) {
            AtomicReference<LauncherWindow> made = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                Language.use(language);
                made.set(new LauncherWindow(new LauncherWindow.Setup(List.of(desktop), desktop, desktop,
                        ScreenStyle.BORDERLESS, true, EnumSet.allOf(GameMod.class), Map.of(),
                        new SaveGames(game, temp.resolve("saves")), PadChoice.PLAYSTATION,
                        pad -> new ControllersPage.Status("", PadBrand.PLAYSTATION),
                        new ConfigBackup(game.resolve("popww.ini"), new GameProfiles(game), temp, desktop),
                        game, false, chosen -> {}), Optional.empty()));
            });
            Thread.sleep(300); // The pad is looked up in the background, and shows its steps.
            SwingUtilities.invokeAndWait(() -> {
                LauncherWindow window = made.get();
                // Windows makes the window smaller on a small screen, such as the one of the build server.
                window.dialog().setSize(1000, 600);
                Container content = window.dialog().getContentPane();
                content.setSize(content.getPreferredSize());
                content.invalidate();
                content.validate();
                look(content, language, cut);
                window.dialog().dispose();
                Language.use(Language.ENGLISH);
            });
        }
        assertEquals(List.of(), cut);
    }

    private static void look(Container container, Language language, List<String> cut) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && !label.getText().isEmpty() && !label.getText().startsWith("<html>")
                    && label.getWidth() > 0 // not one of a hidden card
                    && label.getPreferredSize().width > label.getWidth()) {
                cut.add(language + ": " + label.getText());
            }
            if (child instanceof JPanel pages && pages.getLayout() instanceof CardLayout) {
                for (int i = 0; i < pages.getComponentCount(); i++) {
                    // Below the last card there is only a gap.
                    int needed = pages.getComponent(i).getPreferredSize().height - LauncherWindow.GAP;
                    if (needed > pages.getHeight()) {
                        cut.add(language + " page " + i + " needs " + needed + " of " + pages.getHeight());
                    }
                }
            }
            if (child instanceof Container inner) {
                look(inner, language, cut);
            }
        }
    }

    @Test
    void theWarningAboutAWrongFolderGoesAwayWithTheRightOne() throws Exception {
        Path game = Files.createDirectories(temp.resolve("right"));
        Files.createFile(game.resolve("POP2.EXE"));
        Files.createFile(game.resolve("PrinceOfPersia.exe"));
        Path wrong = Files.createDirectories(temp.resolve("other/empty"));
        SwingUtilities.invokeAndWait(() -> {
            GameFolderDialog dialog = new GameFolderDialog(Optional.empty(), found -> {});
            dialog.choose(wrong);
            assertTrue(dialog.said().startsWith("That folder has no"));
            dialog.choose(game);
            assertTrue(dialog.said().startsWith("Found the game."), dialog.said());
            dialog.dialog().dispose();
        });
    }

    @Test
    void errorsSayMoreThanTheNameOfAFile() {
        assertTrue(MessageDialog.reason(new AccessDeniedException("POP2.EXE")).startsWith("Windows does not let"));
        assertEquals("That file is damaged.", MessageDialog.reason(new IOException("That file is damaged.")));
        assertTrue(MessageDialog.reason(new IllegalStateException()).contains("IllegalState"));
    }
}
