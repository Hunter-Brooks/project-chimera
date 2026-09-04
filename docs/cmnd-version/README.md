# Command-Mode (cmnd) — Overview

This folder captures the design for the "command-mode" (cmnd) fork of Project Chimera: a terminal-like interface that drives the game via typed commands instead of the Desktop UI.

Summary
- Goal: provide a single-player, terminal-driven game experience that mirrors the desktop gameplay but operates through a command prompt and typed commands.
- Initial scope: Full game surface (deck-building, interactive combat, campaign flows) implemented incrementally; first milestone should reach parity for Interactive Combat.
- Command style: Terminal-native (concise CLI verbs such as `use`, `draw`, `inspect`, `help`).
- Persistence: Ephemeral sessions by default (no persistence). Persistence can be added later as an optional enhancement (manual save/load or autosave).
- Repo/branch: This design will live under `docs/cmnd-version` and the working branch for the fork should be named `cmnd`.

What’s in this folder
- `command-mode-design.md` — detailed UX and system design for the terminal-mode UI.
- `command-reference.md` — canonical list of commands, syntax, and examples.
- `integration-notes.md` — developer integration guidance to wire this mode into the existing engine.

Next steps
- Review and confirm design choices in this doc set.
- Start implementation in a feature branch `cmnd` using the integration notes as a checklist.
