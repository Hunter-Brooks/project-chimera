# Command-Mode Design

Purpose
- Provide a deterministic, text-driven interface that feels like a terminal to players but is implemented as an in-game UI layer. The interface is single-player and controls the full game flow through typed commands.

Startup & session lifecycle
- When launched in `cmnd` mode the program initializes the game engine and presents a single prompt:

  > Chimera> 

- The session is ephemeral by default: state is held in memory and discarded when the process exits.
- Optional persistence: add `save`/`load` commands or autosave extension later.

Input model and parsing
- Commands are whitespace-delimited tokens: `verb [args...]`.
- Command parsing should be case-insensitive for verbs, case-preserving for IDs.
- Support tab-complete and history locally in the UI (optional enhancement) to emulate terminal ergonomics.

Prompt & UX
- Prompt: `Chimera> ` (configurable by `prompt` setting).
- Show short contextual hints after major events, e.g., after drawing cards show `actions` hint.
- Provide a `help` command with subtopics: `help commands`, `help combat`, `help deck`.

Core command categories
- Game control: `new`, `quit`, `help`, `auto`, `seed <n>`
- Deck & hand: `draw [n]`, `show-hand`, `inspect <cardId>`, `shuffle`, `discard <cardId>`
- Combat actions: `use <cardId> [target]`, `endturn`, `actions` (show current energy/armor/hand)
- Campaign / meta: `status`, `inventory`, `shop`, `equip <itemId>`
- Debug / developer: `tick`, `dump-state`, `spawn <enemyId>`

Feedback and formatting
- Output lines are human-readable with minimal ANSI styling (optional). Keep messages concise and structured:
- Example: `You used Strike (6 dmg) against Goblin-1 -> Goblin-1: -6 HP (HP 4/10)`

Error handling
- Unknown command: suggest closest match (Levenshtein) and show `help` hint.
- Invalid args: show usage and a short example.

Extensibility
- Add sub-command namespaces for modules (e.g., `deck add <cardId>`). Keep parsing simple and deterministic.
- Allow a `script` mode to read multiple commands from a file for automated testing.

Accessibility & localization
- Keep prompts and messages short for screen-readers.
- Externalize user-facing strings for localization.

Security
- As a single-user local program, no network access by default. If enabling remote control later, require auth tokens.
