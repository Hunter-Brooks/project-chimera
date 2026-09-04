# Integration Notes — cmnd

Developer checklist to integrate command-mode into the existing codebase.

1) Create a `cmnd` feature branch
- Branch name: `cmnd` (fork work should target this branch until merged or maintained separately).

2) Add an entrypoint for cmnd mode
- Provide a launcher flag or Gradle task, e.g., `-Dmode=cmnd` or `:game-cli:run -Pmode=cmnd`.
- The cmnd entrypoint should boot the same engine modules as desktop but initialize a `TerminalController` UI layer instead of the desktop view.

3) Reuse engine components
- Reuse existing core game engine classes (rules, effects, deck, combat) — do not reimplement game logic in the UI layer.
- Implement a thin adapter layer that converts parsed commands to engine actions and serializes engine responses to human-readable strings.

4) Design the TerminalController responsibilities
- Command parsing and validation.
- Prompt, history, and minimal editing (line-history).
- Formatting engine events into concise messages.
- Error suggestions and `help` rendering.

5) Testing & automation
- Add an automated script mode: accept commands from a file and run them sequentially to enable CI smoke tests.
- Add unit tests for parser, command handlers, and adapter layer.

6) Optional additions (later)
- Persistence hooks: wire in `save`/`load` that serialize engine state to disk.
- Tab-completion, colored output, and optional curses/terminal libraries.

7) Developer notes
- Keep the command lexicon stable; change carefully to avoid breaking scripts/tests.
- Expose a `--dump` or `dump-state` command for deterministic test assertions.
