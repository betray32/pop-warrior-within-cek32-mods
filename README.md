<div align="center">

<img src="launcher/src/main/resources/dev/cek32/popwwlauncher/icon.png" width="128" alt="Two crossed curved daggers">

# Prince of Persia: Warrior Within — CEK32 Launcher

Modern fixes for the Steam version of the 2004 game, installed from one window.

![The launcher](docs/launcher.png)

</div>

## What you get

| | |
|---|---|
| **Runs on a modern PC** | No start-up crash, no 2004 launcher, any resolution, borderless or window |
| **Picture** | True widescreen, smooth motion, fixed health bar, skippable intro logos and cutscenes |
| **Controllers** | Xbox pads with block on RT, and your pad's buttons (Xbox or PlayStation) in the messages |
| **Sound** | EAX surround on any sound card (also switch EAX on in the game's sound options) |
| **Saved games** | Export, restore and automatic backups, because Steam has no cloud saves for this game |
| **Options** | The game's own graphics, sound and gameplay settings, without starting it |

The launcher has four tabs: **Mods**, **Graphics**, **Game and sound** and **Saves**.

![Graphics settings](docs/launcher-graphics.png)

## Install

You need Windows 10 or 11 and the game on Steam. To build it: JDK 17+ and Maven.

1. Build. The result is in `launcher\dist\PoPWWLauncher`.

       powershell -ExecutionPolicy Bypass -File launcher\build.ps1

2. Copy that folder somewhere permanent, such as `C:\Games\PoPWWLauncher`.
3. In Steam, right-click the game → **Properties → General → Launch options**:

       "C:\Games\PoPWWLauncher\PoPWWLauncher.exe" %command%

4. Press **Play** in Steam.

## Good to know

- Changes are made when you press **PLAY** in the launcher. Saves tab buttons act at once.
- Game options come from the profile you played last and apply to all profiles. On a new installation, start
  the game once first.
- **Button icons:** connect the pad before pressing PLAY. Start, Back and the sticks stay as words.
  PlayStation pads need Steam Input. With both kinds connected, Xbox buttons are shown.
- **Changing pads:** if a profile made with another pad has no buttons on the new one, create a new profile.
- **Language:** choose it in Steam (right-click the game → **Properties → General → Language**).
- **Backups:** the last 10 are in `%LOCALAPPDATA%\PoPWWLauncher\saves`.

## If something goes wrong

- The game does not open: switch **Modern PC fix** off. `popww.log` in the game folder says what was applied.
- The health bar is torn: switch **True widescreen** off.
- Borderless does not work: see `%LOCALAPPDATA%\PoPWWLauncher\borderless.log`.

## What it changes in the game folder

| Change | Undone by |
|---|---|
| Adds the `popww*` files and `dsoal-aldrv.dll`; `PrinceOfPersia.exe` is not replaced | Switching Modern PC fix off |
| `POP2.EXE`: one empty 8-byte header entry, and 42 bytes of code for the button icons | Switching Modern PC fix off |
| `prince.bf`: 5 MB added at the end for the button icons | Switching the icons off |
| `gamepads.dat` and profiles: Xbox One and Series pads (045E:02FF) get the usual buttons | Switching the fix off; for profiles, `<name>.Profile.cek32-backup` in `POPWWProfiles` |
| Game options in `POPWWProfiles` | Changing them back, or the `.cek32-backup` files |

To uninstall: switch **Modern PC fix** off and press PLAY, then remove the Steam launch
option, the launcher folder and `popww.ini`.

## Status

Checked with Steam build 252078.

- **Confirmed in game:** start-up, health bar, block on RT with an Xbox Series pad, a PS5 pad through Steam Input,
  borderless, Xbox button icons.
- **Confirmed outside the game:** export and restore of saves; uninstalling returns the original files.
- **Not confirmed yet:** PlayStation icons, changed game options, EAX, Steam overlay
  and screenshots.

## Credits

- **[revenant-popww](https://github.com/Bytekeeper/revenant-popww)** v0.1 by **Dennis Waldherr (Bytekeeper)**,
  MIT, does the hard work. It includes [DSOAL](https://github.com/kcat/dsoal) and
  [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL). All are
  [included unmodified](third_party/revenant-popww).
- [poptools](https://github.com/Swyter/poptools) by Swyter documents the game's file formats.
- Other mods reviewed and the rules to add one: [docs/mods.md](docs/mods.md).

The window shows the artwork of your local Steam library. To use another image, put a `cover.jpg` or
`cover.png` next to `PoPWWLauncher.exe`. No game artwork is included as a file of its own.

## License

[MIT](LICENSE) for the code and documentation. It does not cover the game, its artwork (including the
screenshots) or the third-party files. Not affiliated with Ubisoft or any of these authors.
