# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `docs/mods.md`.

## Open items
- Confirmed in game: it starts and plays. Still to confirm: health bar (`HudFix`), pad buttons (`GamepadFix`),
  borderless, changed game options, Spanish text, English voices, EAX.
- The game crashes without `ImportFix`; a crash at `0x10f168` with no `popww.log` means it is missing.
- `launcher/cover.jpg` is the local artwork. It is ignored by git on purpose; do not commit it.
- Never modify `third_party/`. Only add mods whose license permits redistribution.

## Development
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
Test-scope tools: `Preview` draws the window to a PNG, `IconFile` regenerates `icon.ico`.
