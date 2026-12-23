# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `docs/mods.md`.

## Open items
- Confirmed in game: it starts and plays, health bar (`HudFix`), block on RT (`GamepadFix`), a PS5 pad with Steam Input, borderless, Xbox button icons (`ButtonIcons`).
  Still to confirm: PlayStation button icons, Steam overlay and screenshots, changed game options, EAX.
- Keep Direct3D off in the launcher (`build.ps1`): with it, the launcher asks Steam for the overlay first.
- `prince.bf` has its own table of file sizes (key `0xfc000002`). The game hangs while loading if a replaced file is longer than its entry.
- Steam has no cloud saves for this game. The language is set in Steam, which replaces `POPData.BF`, the voices and the menus; the launcher leaves it alone.
- The game crashes without `ImportFix`; a crash at `0x10f168` with no `popww.log` means it is missing.
- `launcher/cover.jpg` is the local artwork. It is ignored by git on purpose; do not commit it.
- Never modify `third_party/`. Only add mods whose license permits redistribution.

- Pad bindings in a profile belong to one pad (vendor and product). With Steam Input the game sees `28de:11ff`.
  Without it a PS5 pad does nothing, and the game can save a profile with no pad bindings at all.
- A player's folder in `POPWWProfiles` must hold only the game's files, or the game cannot delete the profile.

## Development
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
Test-scope tools: `Preview` draws the window to a PNG, `IconFile` regenerates `icon.ico`.
