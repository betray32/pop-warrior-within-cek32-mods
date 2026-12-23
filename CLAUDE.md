# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `docs/mods.md`.

## Open items
- Confirmed in game: it starts and plays, health bar (`HudFix`), block on RT (`GamepadFix`), a PS5 pad with Steam Input, borderless, Xbox and PlayStation button icons (`ButtonIcons`).
  Still to confirm: `CinematicFix`, the direction of the camera (`GamepadFix.turnCamera`), Steam overlay and screenshots, changed game options, EAX.
- Keep Direct3D off in the launcher (`build.ps1`): with it, the launcher asks Steam for the overlay first.
- `prince.bf` has its own table of file sizes (key `0xfc000002`). The game hangs while loading if a replaced file is longer than its entry.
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
