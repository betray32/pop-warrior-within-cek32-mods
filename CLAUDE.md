# Context for Claude Code sessions

Reply to the user in Spanish. Everything committed to the repository is in English.
Read `README.md` and `docs/mods.md`.

## Open items
- Nothing has been confirmed in game yet. First check: the game starts, Spanish text, English voices, EAX.
- Never modify `third_party/`. Only add mods whose license permits redistribution.

## Development
`cd launcher && mvn package` (Java 17+). `launcher/build.ps1` produces the Windows executable.
Test-scope tools: `Preview` draws the window to a PNG, `IconFile` regenerates `icon.ico`.
