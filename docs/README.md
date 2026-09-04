# Project Chimera Docs

This directory is organized by document purpose.

**Last Updated:** January 2025
**Status:** Phases 1–4 Complete | Phase 5 M5-A Complete (Interactive Combat + Deck-Building System)

## Quick Start

- Start with [System Overview](PROJECT_CHIMERA_SYSTEM_OVERVIEW.md)
- Use [Task Board](planning/engine-task-board.md) for delivery phases
- Use [Interactive Combat Playable-Gate Plan](planning/interactive-combat-playable-gate-plan.md) for current Phase 5 execution intent
- Use [Content Authoring Guide](guides/content-authoring-guide.md) for data-first additions

## Run MVP Apps

- CLI: `./gradlew :game-cli:run --console=plain` (or `.\gradlew.bat :game-cli:run --console=plain` on Windows)
- Desktop UI: `./gradlew :game-desktop:run` (or `.\gradlew.bat :game-desktop:run` on Windows)

## Quick CLI Usage (Interactive Combat)

- Start the CLI and enter combat mode via the run command above.
- Common interactive commands available in combat:
  - `actions` — show current hand (draw 3 each turn), energy, armor, deck/discard counts
  - `use <cardId> [target]` — play a card from your hand (damage or block applies immediately)
  - `endturn` — manually end your turn (no longer requires actions taken)
  - `auto` — instant victory testing shortcut (fast-forward node progression)

Notes: the combat system uses a deck-building model (draw/discard/shuffle). Starter deck: 2× Strike (6 dmg, 1 cost) + 1× Defend (5 armor, 0 cost). Armor blocks incoming damage until the start of your next turn.

## Structure

- [architecture/](architecture)
  - [engine-architecture.md](architecture/engine-architecture.md)
  - [pre-freeze-architecture-review.md](architecture/pre-freeze-architecture-review.md)
- [guides/](guides)
  - [content-authoring-guide.md](guides/content-authoring-guide.md)
- [planning/](planning)
  - [engine-implementation-checklist.md](planning/engine-implementation-checklist.md)
  - [engine-task-board.md](planning/engine-task-board.md)
  - [interactive-combat-playable-gate-plan.md](planning/interactive-combat-playable-gate-plan.md)
- [reference/](reference)
  - [combat-rules.md](reference/combat-rules.md)
  - [content-system-overview.md](reference/content-system-overview.md)
  - [effect-and-event-reference.md](reference/effect-and-event-reference.md)
  - [development-agent-instructions.md](reference/development-agent-instructions.md)
- [reports/](reports)
  - [phases-1-4-completion-report.md](reports/phases-1-4-completion-report.md)
- [PROJECT_CHIMERA_SYSTEM_OVERVIEW.md](PROJECT_CHIMERA_SYSTEM_OVERVIEW.md)

## Maintenance Rules

- Keep file names lowercase-kebab-case.
- Put process docs in `planning/`, operational docs in `guides/`, and completed milestone writeups in `reports/`.
- Prefer linking with relative paths from the current file.
- Architecture/reference source material is maintained as Markdown for quick text access/searchability.
