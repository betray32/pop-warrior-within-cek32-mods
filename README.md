# Prince of Persia: Warrior Within — CEK32 Mods

A Windows launcher and mod pack for **Prince of Persia: Warrior Within** (PC, Steam, App ID 13500):
modern resolutions, true widescreen, controller support, EAX sound and the Spanish text hidden in the
game, in one window.

![CEK32 Launcher](docs/launcher.png)

## Mods in the pack

| Switch | What it does | From |
|---|---|---|
| Modern PC fix | Skips the 2004 launcher, any resolution, Xbox controllers, skippable cutscenes, shorter loading screens | revenant-popww |
| True widescreen | Shows more at the sides (Hor+) instead of cropping; HUD and menus keep their shape | revenant-popww |
| Smooth motion | Even frame timing at any refresh rate, with VSync on | revenant-popww |
| EAX surround sound | Reverb on any sound card. Also switch on EAX in the game's sound options | revenant-popww, DSOAL, OpenAL Soft |
| Skip intro logos | Straight to the menu; story videos still play | revenant-popww |
| Spanish text | Selects the translation the Steam release already ships | CEK32 |

[docs/mods.md](docs/mods.md) has the rules to join the pack and the other mods reviewed.

## Status

| Feature | State |
|---|---|
| Launcher window, finding the game | Confirmed |
| Installing and removing on a copy of the Steam files | Confirmed; the original files come back byte for byte |
| Main code patches match the Steam `POP2.EXE` | Checked in the file |
| Everything in the game itself, including Spanish text and voices | **Not yet confirmed in game** |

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
| Other switches, display | `popww.ini`, which only the fix reads | Kept as your settings; safe to delete |
| Text | The language name in `POPData.BF` and the voice folder names in `Sound\soundlocal.fat` | Choosing English |

Changes are made when you press PLAY. If the game folder has another version of revenant-popww, the
launcher leaves it alone. Launcher preferences are in `%LOCALAPPDATA%\PoPWWLauncher`.

## Uninstall

Switch **Modern PC fix** off, choose **English** and press PLAY once. Then remove the Steam launch
option, the launcher folder and `popww.ini`.

## Spanish text

`prince.bf` contains the Spanish translation, but `POPData.BF` always asks for English. The launcher
swaps the name, which has the same length. The engine looks for voices in a folder named after the
language and only the English ones are shipped, so those entries are renamed to match. The PC-only menu
strings in `POPData.BF` exist only in English.

## If something goes wrong

- `popww.log` in the game folder says which fixes were applied.
- One user [reported](https://github.com/Bytekeeper/revenant-popww/issues/1) that the fix does not open
  the game on Steam, without details. If that happens to you, switch Modern PC fix off.

## Credits

**[revenant-popww](https://github.com/Bytekeeper/revenant-popww)** v0.1 by **Dennis Waldherr
(Bytekeeper)**, MIT, does the hard work. It includes
[DSOAL](https://github.com/kcat/dsoal) and [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL).
All are included unmodified in [`third_party/revenant-popww`](third_party/revenant-popww).
[poptools](https://github.com/Swyter/poptools) by Swyter documents the `POPData.BF` format.

The launcher shows the artwork in your local Steam library; put a `cover.jpg` or `cover.png` next to
`PoPWWLauncher.exe` to use another image. The icon is original.

## License

[MIT](LICENSE) for the code and documentation. It does not cover the game, its artwork (including the
screenshot) or the third-party files. Not affiliated with Ubisoft or any of these authors.
