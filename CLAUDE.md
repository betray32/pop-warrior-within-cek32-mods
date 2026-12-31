# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `docs/mods.md`.

## Open items
- Confirmed in game: it starts and plays, health bar (`HudFix`), block on RT (`GamepadFix`), a PS5 pad with Steam Input, borderless, Xbox and PlayStation button icons (`ButtonIcons`), sharp letters, `FilterFix`,
  improved textures in the first levels.
  Still to confirm: `HazeFix` (its second version), the pointer in `borderless.ps1`, `CinematicFix`, the direction of the camera (`GamepadFix.turnCamera`), Steam overlay and screenshots, changed game options, EAX.
- Keep Direct3D off in the launcher (`build.ps1`): with it, the launcher asks Steam for the overlay first.
- `prince.bf` has its own table of file sizes (key `0xfc000002`). The game hangs while loading if a replaced file is longer than its entry.
- The game unpacks archive files into a buffer of 1,572,864 bytes (`0x420c3d` in `POP2.EXE`) and, by its code, loops for ever on
  a single entry that does not fit. The sharp letters are DXT5 for that reason. A texture has an entry with only its
  head before the one with its pixels; both hold the size and must agree.
- It first reads 0x20000 bytes of a file and crashes (`0x844313`) unless a whole block is in them, so a block stored unpacked must
  be smaller than 0x20000. `GameArchive` uses 0x10000.
- `textures/` beside the launcher (`TexturePack`) is made from the game's artwork: never commit or ship it.
  The only full copy is `textures/local` (ignored by git); `build.ps1` puts it in `dist`. `tools/pack-extras.ps1` packs it, or
  uploads it to a private repository. The public release, made on this PC by `tools/release.ps1`, must never have it. The player
  does not want GitHub Actions.
- `install.cmd` must work on a PC with nothing but Windows, Steam and the game. Windows PowerShell 5.1 runs it: no newer syntax, ASCII only.
- The window is 680 high to fit 1080 lines at 150%. `WindowTest` fails if a page or a text is cut in any language.
- `FilterFix` sends the 16 places that set `D3DSAMP_MINFILTER` through a routine at file offset `0x4ba200`, in the empty end of `.text`.
- The effects over the finished picture are drawn at `0x7536e0`; `0x742480` says which are on (table at `0x742540`). `HazeFix` makes
  number 22, SmartBlur, transparent (`0x75bbf0`). With that effect off in the table, the world stayed black in two launches. Its last step (`0x75bbfc`) draws the blurred copy over the scene with shader 4 (`0x922dd0`), whose opacity is only the alpha of the vertex color, so 0 leaves the scene as it is. The player wants few switches in the Mods tab: options go beside those they belong to.
- Credits belong in `AboutDialog` and the README, not in the tabs. `PadChoice` is kept as `Controller` in `popww.ini`.
- The game crashed inside `BinkW32.dll` (`0x3001dd7a`, see `Crash.log`) 15 s into `CINE0102.BIK`, as Steam players report.
  Outside the game the file decodes to the end without a bad read, so the cause is not known; two threads decoding at once
  break it in a similar way. Players report that removing the file, or using the DVD's copy, avoids the crash.
- The launcher asks for the game's folder only when it knows none. When its jar changed (`installation` in
  `launcher.properties`) it puts the fixes in again without asking.
- Steam has no cloud saves for this game. The language is set in Steam, which replaces `POPData.BF`, the voices and the menus; the launcher leaves it alone.
- The game crashes without `ImportFix`; a crash at `0x10f168` with no `popww.log` means it is missing.
- `launcher/cover.jpg` is the local artwork. It is ignored by git on purpose; do not commit it.
- Never modify `third_party/`. Only add mods whose license permits redistribution.

- Pad bindings in a profile belong to one pad (vendor and product). With Steam Input the game sees `28de:11ff`.
  Without it a PS5 pad does nothing, and the game can save a profile with no pad bindings at all.
- The publisher switched the Steam overlay off for this game (`extended/disableoverlay` in Steam's app info): Steam
  hooks the game but never opens the overlay. To test: add the launcher to Steam as a non-Steam game, whose entry
  lacks that mark. `POP2.EXE` has no Steam wrapper; `PrinceOfPersia.exe` does.
- The game has its own screenshots: Print Screen, with Ctrl for PNG (`0x742180` in `POP2.EXE`, key check at `0x421870`).
- Steam's log says `empty.vdf` when Steam Input is off for the game (`SteamLayout.off`).
  The launcher rebinds profiles on PLAY (`GamepadFix.follow`); `pad.log` in its state folder says what it saw.
  Confirmed in a real launch: Steam's environment variables give `28de:11ff` with a PS5 pad.
- Steam's `*_wasd` templates and some community layouts turn the pad into keys; the game then has no pad.
- A player's folder in `POPWWProfiles` must hold only the game's files, or the game cannot delete the profile.

## Development
Texts of the window are written in English in the code and translated by `Language.tr`; a new text also needs its line in
`spanish.txt` and `portuguese.txt`, or `LanguageTest` fails.
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
Test-scope tools: `Preview` draws the window to a PNG, `IconFile` regenerates `icon.ico`.
