<div align="center">

<img src="launcher/src/main/resources/dev/cek32/popwwlauncher/icon.png" width="128" alt="Two crossed curved daggers">

# Prince of Persia: Warrior Within — CEK32 Launcher

Modern fixes for the Steam version of the 2004 game, installed from one window.

![The launcher](docs/launcher.png)

</div>

## Improvements

**Starting and playing**
- Starts on a modern PC: no crash before the first screen, and no 2004 launcher.
- Leaves out the video after the first boss, where the Steam version closes for many players. A switch lets you try it.
- Skips the company logos. Cinematics can be skipped with Esc, Space or Enter, or A, B or Start on a pad.
- Loading screens end as soon as the level is ready.

**Picture and sound**
- Any resolution, in borderless fullscreen, exclusive fullscreen or a window.
- True widescreen, smooth motion at any refresh rate, and a health bar that is no longer torn.
- Letters of twice the resolution in subtitles, menus and messages.
- Floors and walls seen at an angle stay sharp (16x anisotropic filter).
- Less haze, if you like: a switch removes the blurred copy that the game lays over every picture.
- Improved textures for the whole game, when there is a folder with them beside the launcher. None are included, because they are made from the game's own.
- EAX surround on any sound card (also switch EAX on in the game's sound options).

**Controllers**
- Xbox One and Series pads work, with block on RT, rewind on LT and the camera on the right stick.
- The camera turns the way the right stick points. The original game has left and right inverted; you can choose that too.
- Choose what you play with: Xbox, PlayStation, keyboard and mouse, or automatic. Messages show those buttons.
- Your profile follows the pad you connect, so you can change pads halfway through the game.
- The steps for the pad you chose, and a check that says if it will not work and why.

**Launcher**
- Opens when you press Play in Steam, and finds the game on your drives by itself.
- The game's graphics, sound and gameplay options, without starting the game.
- Export, restore and delete saved games.
- Export and restore the configuration as one file.
- Automatic backups of both, because Steam has no cloud saves for this game.
- In English, Spanish or Portuguese, with a switch in the top left corner.
- Every fix has its own switch, and switching the main one off returns the original game files.

The launcher has five tabs: **Mods**, **Graphics**, **Game and sound**, **Controllers** and **Files and backups**.

![Graphics settings](docs/launcher-graphics.png)

## Install

You need Windows 10 or 11 and the game on Steam. To build it: JDK 17+ and Maven.

1. Build. The result is in `launcher\dist\PoPWWLauncher`.

       powershell -ExecutionPolicy Bypass -File launcher\build.ps1

2. Copy that folder somewhere permanent, such as `C:\Games\PoPWWLauncher`.
3. In Steam, right-click the game → **Properties → General → Launch options**:

       "C:\Games\PoPWWLauncher\PoPWWLauncher.exe" %command%

4. Press **Play** in Steam. The launcher asks where the game is, with the folder it found already chosen.
   Confirm it, or press **Browse** to choose another. All the fixes go into the game at that moment.

It asks only once; a new version updates the fixes in the same folder. To change it later, use the **Files and backups** tab.

## Good to know

- The fixes go in when you confirm the folder. Later changes are made when you press **PLAY**. The buttons in **Files and backups** act at once.
- Game options come from the profile you played last and apply to all profiles. On a new installation, start
  the game once first.
- **Controllers:** the Controllers tab has the steps for the pad you choose and says if it would not work. In short, turn
  Steam Input off for an Xbox pad; for a PlayStation pad turn it on, with the **Gamepad** layout.
- **Button icons:** connect the pad before pressing PLAY. Start, Back and the sticks stay as words.
  With both kinds connected, Automatic shows Xbox buttons; choose PlayStation to see those.
- **Changing pads:** on PLAY, the launcher moves your profiles to the connected pad, keeping your button
  choices. Plug the pad in before pressing PLAY.
- **Deleting a profile:** in the Files and backups tab. A copy stays in the backups folder.
- **Screenshots:** the game takes its own with Print Screen (BMP) or Ctrl + Print Screen (PNG), in the game folder.
  The Steam overlay does not open because its publisher switched it off for this game.
- **Language of the launcher:** it follows Windows until you choose one. More can be added like `spanish.txt`.
- **Language of the game:** choose it in Steam (right-click the game → **Properties → General → Language**).
- **First boss video:** the scene is only left out, not repaired. If you own a copy that works, such as the one from
  the DVD, put it in `Video\Cine` as `CINE0102.BIK`; the launcher leaves other copies alone.
- **Configuration file:** it holds your mods, screen settings and game options, but not the game's folder, so it also
  works on another PC. Restoring keeps a copy of the current settings first.
- **Backups:** the last 10 of each kind are in `%LOCALAPPDATA%\PoPWWLauncher\backups`, in `saves` and `config`.
  They stay when you replace or delete the launcher.

## If something goes wrong

- The game does not open: switch **Modern PC fix** off. `popww.log` in the game folder says what was applied.
- The health bar is torn: switch **True widescreen** off.
- Borderless does not work: see `%LOCALAPPDATA%\PoPWWLauncher\borderless.log`.

## What it changes in the game folder

| Change | Undone by |
|---|---|
| Adds the `popww*` files and `dsoal-aldrv.dll`; `PrinceOfPersia.exe` is not replaced | Switching Modern PC fix off |
| `POP2.EXE`: one empty 8-byte header entry, 42 bytes of code for the button icons, two numbers for the size of the letters, 57 bytes of code and 16 calls to it for the texture filter, one byte for Less haze, and one bit that allows 4 GB of memory | Switching Modern PC fix off |
| `prince.bf`: up to 10 MB added at the end for the button icons and the sharp letters, and about 850 MB with textures for the whole game | Switching all of them off |
| `gamepads.dat` and profiles: Xbox pads and Steam's virtual pad get the usual buttons and a camera that is not inverted | Switching the fix off; for profiles, `<name>.Profile.cek32-backup` in `POPWWProfiles` |
| The pad that the buttons in `POPWWProfiles` belong to | Pressing PLAY with the other pad |
| `Video\Cine\CINE0102.BIK` is renamed to `CINE0102.BIK.off` | Setting Video after the first boss to Play it |
| Game options in `POPWWProfiles` | Changing them back, or the `.cek32-backup` files |

To uninstall: switch **Modern PC fix** off and press PLAY, then remove the Steam launch
option, the launcher folder and `popww.ini`.

## Status

Checked with Steam build 252078.

- **Confirmed in game:** start-up, health bar, block on RT with an Xbox Series pad, a PS5 pad through Steam Input,
  borderless, Xbox and PlayStation button icons, sharp letters, the texture filter, improved textures in the first levels.
- **Confirmed outside the game:** export and restore of saves and of the configuration; uninstalling returns the original files.
- **Not confirmed yet:** improved textures beyond the first levels, less haze, hiding the mouse pointer in borderless, 4 GB of memory, the first boss fix, the camera's direction, changed game options, EAX, Steam overlay
  and screenshots.

## Credits

Also in the launcher, under **About and credits**.

- **[revenant-popww](https://github.com/Bytekeeper/revenant-popww)** v0.1 by **Dennis Waldherr (Bytekeeper)**,
  MIT, does the hard work. It includes [DSOAL](https://github.com/kcat/dsoal) and
  [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL). All are
  [included unmodified](third_party/revenant-popww).
- [poptools](https://github.com/Swyter/poptools) by Swyter documents the game's file formats.
- [Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN) by Xintao Wang and others (BSD-3-Clause) improved the textures. It is not included.
- Other mods reviewed and the rules to add one: [docs/mods.md](docs/mods.md).

The window shows the artwork of your local Steam library. To use another image, put a `cover.jpg` or
`cover.png` next to `PoPWWLauncher.exe`. No game artwork is included as a file of its own.

## License

[MIT](LICENSE) for the code and documentation. It does not cover the game, its artwork (including the
screenshots) or the third-party files. Not affiliated with Ubisoft or any of these authors.
