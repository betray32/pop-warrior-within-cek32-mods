# Prince of Persia: Warrior Within — CEK32 Mods

A Windows launcher and mod pack for **Prince of Persia: Warrior Within** (PC, Steam, App ID 13500):
modern resolutions, true widescreen, controller support, EAX sound and the Spanish text hidden in the
game, in one window.

![CEK32 Launcher](docs/launcher.png)
![Graphics tab](docs/launcher-graphics.png)

## Mods in the pack

| Switch | What it does | From |
|---|---|---|
| Modern PC fix | Skips the 2004 launcher, any resolution, Xbox controllers, skippable cutscenes, shorter loading screens | revenant-popww |
| True widescreen | Shows more at the sides (Hor+) instead of cropping; HUD and menus keep their shape | revenant-popww |
| Smooth motion | Even frame timing at any refresh rate, with VSync on | revenant-popww |
| EAX surround sound | Reverb on any sound card. Also switch on EAX in the game's sound options | revenant-popww, DSOAL, OpenAL Soft |
| Skip intro logos | Straight to the menu; story videos still play | revenant-popww |
| Controller button icons | Messages show the buttons of your Xbox or PlayStation pad while it is connected, instead of the keyboard and mouse | CEK32 |
| Spanish text | Selects the translation the Steam release already ships | CEK32 |
| Saved games backup | Exports, restores and automatically copies your saves | CEK32 |

Modern PC fix also brings three corrections of our own, with nothing to set up:

- **Start-up crash:** the Steam `POP2.EXE` crashes at start with revenant-popww alone. Its header has no
  import address table entry, so Windows loads none of its libraries. The launcher fills it in.
- **Health bar:** revenant-popww v0.1 can tear it into long triangles. The launcher corrects 4 bytes in the
  installed `popww.dll`; the packaged file stays as released.
- **Xbox One and Series pads:** Windows shows some of them as 045E:02FF, which nothing listed, so the game put
  block on Start. They now have the same buttons as other Xbox pads, also in profiles you already have.

## Settings

| Tab | Settings |
|---|---|
| Graphics | Fullscreen, borderless fullscreen or window; resolution; shadows, special effects, texture filtering, water, VSync, brightness, contrast, gamma |
| Language and sound | Text language, subtitles, music, voices and effects volume |
| Saves | Export, restore and automatic backups of saved games |
| Game | Tutorials, blood, slow-motion shots, camera look, mouse speed, gamepad sensitivity |

Except for the screen mode, resolution and text language, these are the game's own options. The launcher
shows the values of the profile you played last and changes only what you move, in all profiles. They need a
profile, so on a new installation start the game once first.

[docs/mods.md](docs/mods.md) has the rules to join the pack and the other mods reviewed.

## Status

| Feature | State |
|---|---|
| Launcher window, finding the game | Confirmed |
| The game starts and plays at 1920 × 1080 fullscreen, with the start-up correction | Confirmed in game |
| Installing and removing on a copy of the Steam files | Confirmed; the original files come back byte for byte |
| Main code patches match the Steam `POP2.EXE` | Checked in the file |
| Health bar correction, block on RT with an Xbox Series pad, borderless fullscreen, Xbox button icons | Confirmed in game |
| Game options in profiles | Checked on copies of real profiles |
| Exporting and restoring saves | Covered by automated tests; **not yet confirmed with a game restart** |
| Undoing the button icons | Checked on a full copy of the Steam files; undone byte for byte |
| PlayStation button icons, Steam overlay and screenshots, other pad buttons, changed options, Spanish text, voices, EAX | **Not yet confirmed in game** |

Checked with the Steam build 252078, `POP2.EXE` SHA-256 `5559117d…b1cb`.

## Install

Needs Windows 10 or 11 and the game installed through Steam. To build: JDK 17+ and Maven.

1. Build: `powershell -ExecutionPolicy Bypass -File launcher\build.ps1`
   (output in `launcher\dist\PoPWWLauncher`).
2. Copy that folder somewhere permanent, for example `C:\Games\PoPWWLauncher`.
3. In Steam: right-click the game → **Properties → General → Launch options**:

       "C:\Games\PoPWWLauncher\PoPWWLauncher.exe" %command%

4. Press **Play** in Steam. You can also run `PoPWWLauncher.exe` directly.

## Game files the launcher changes

| Switch or setting | Change | Undone by |
|---|---|---|
| Modern PC fix | Adds `popww*` files and `dsoal-aldrv.dll`. `PrinceOfPersia.exe` is not replaced | Switching it off |
| Modern PC fix | Fills one empty 8-byte entry in the header of `POP2.EXE` | Switching it off |
| Modern PC fix | Adds wired Xbox One and Series pads (045E:02FF) to `gamepads.dat` | Switching it off |
| Modern PC fix | Corrects the pad buttons in profiles that have the layout for unknown pads (block on Start) | Restoring `Profile.cek32-backup` over `Profile.DAT` |
| Game options | Values in `POPWWProfiles`, only those you change. `SafeProfile.DAT` is never touched | Changing them back, or the `.cek32-backup` file beside each profile |
| Controller button icons | Adds 5 MB at the end of `prince.bf` and points 7 index entries to it; 42 bytes of code in `POP2.EXE`; 8 button names in the installed `popww.dll` | Switching it off, or Modern PC fix |
| Other switches, display | `popww.ini`, which only the fix reads | Kept as your settings; safe to delete |
| Text | The language name in `POPData.BF` and the voice folder names in `Sound\soundlocal.fat` | Choosing English |

Changes are made when you press PLAY. If the game folder has another version of revenant-popww, the
launcher leaves it alone. Launcher preferences are in `%LOCALAPPDATA%\PoPWWLauncher`.

## Uninstall

Switch **Modern PC fix** off, choose **English** and press PLAY once. Then remove the Steam launch
option, the launcher folder and `popww.ini`.

## Spanish text

`prince.bf` contains the Spanish translation, but the English installation asks for English in `POPData.BF`.
The launcher swaps the name, which has the same length. The engine looks for voices in a folder named after
the language, so those entries are renamed to match. This changes the text only.

Choosing Spanish in Steam (the game's Properties, General, Language) downloads Spanish voices and menus. The
launcher cannot do that: it has no copy of those files. With another Steam language it leaves the text alone.

## Saved games

Steam has no cloud copy of this game's saves, which live in `POPWWProfiles` in the game folder. The **Saves**
tab exports them to a zip file and restores one. The launcher also copies them to
`%LOCALAPPDATA%\PoPWWLauncher\saves` before and after you play, when something changed, and keeps the last
10 copies. Restoring copies your current saves there first.

## If something goes wrong

- `popww.log` in the game folder says which fixes were applied.
- The button icons need the pad connected before you press PLAY. There is room for eight, so Start, Back and the
  sticks stay as words. PlayStation pads (DualShock 4, DualSense) need Steam Input, because the game and the fix
  only know them as Xbox pads. With both kinds connected, Xbox buttons are shown.
- If the health bar is still torn, switch True widescreen off.
- Borderless fullscreen writes its errors to `%LOCALAPPDATA%\PoPWWLauncher\borderless.log`.
- One user [reported](https://github.com/Bytekeeper/revenant-popww/issues/1) that the fix does not open
  the game on Steam, without details. If that happens to you, switch Modern PC fix off.

## Credits

**[revenant-popww](https://github.com/Bytekeeper/revenant-popww)** v0.1 by **Dennis Waldherr
(Bytekeeper)**, MIT, does the hard work. It includes
[DSOAL](https://github.com/kcat/dsoal) and [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL).
All are included unmodified in [`third_party/revenant-popww`](third_party/revenant-popww).
[poptools](https://github.com/Swyter/poptools) by Swyter documents the
`POPData.BF` and profile formats.

The launcher shows the artwork in your local Steam library. To use another image, put a `cover.jpg` or
`cover.png` next to `PoPWWLauncher.exe`, or a `cover.jpg` in `launcher` before building. No game artwork is
included as a file of its own. The icon is original.

## License

[MIT](LICENSE) for the code and documentation. It does not cover the game, its artwork (including the
screenshots) or the third-party files. Not affiliated with Ubisoft or any of these authors.
