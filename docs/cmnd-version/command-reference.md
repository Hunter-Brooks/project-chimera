# Command Reference — cmnd

This file lists the initial recommended command set, syntax, and short examples. Commands are shown in `verb` form; arguments follow in angle brackets.

Core commands
- `new` — Start a new game session.
  - Example: `new`
- `quit` — Exit the session.
  - Example: `quit`
- `help [topic]` — Show help. `help` or `help commands` lists available commands.
  - Example: `help combat`

Deck & hand
- `draw [n]` — Draw `n` cards (default 1).
  - Example: `draw 3`
- `show-hand` — List cards currently in hand with short IDs.
  - Example: `show-hand`
- `inspect <cardId|entityId>` — Show detailed info about a card, item, or enemy.
  - Example: `inspect strike_02`
- `shuffle` — Shuffle the deck.
  - Example: `shuffle`

Combat actions
- `use <cardId> [target]` — Play a card from hand. Target optional for single-target cards.
  - Example: `use strike_02 goblin-1`
- `endturn` — End the current player's turn.
  - Example: `endturn`
- `actions` — Show current energy, armor, hand, and deck/discard counts.
  - Example: `actions`
- `auto` — Fast-forward combat (developer/test convenience).
  - Example: `auto`

Campaign & meta
- `status` — Show current campaign node, player HP, and resources.
  - Example: `status`
- `shop` — Open the in-session shop UI (text list of purchasable items).
  - Example: `shop`
- `equip <itemId>` — Equip an item from inventory.
  - Example: `equip ash-amulet`

Developer / debug
- `dump-state` — Print a compact JSON/state dump for debugging.
  - Example: `dump-state`
- `spawn <enemyId>` — Spawn a named enemy for testing.
  - Example: `spawn goblin-elite`

Notes
- Command IDs (like `strike_02` or `goblin-1`) should be stable short identifiers surfaced by `show-hand`, `inspect`, or enemy lists.
- Keep responses concise and machine-parseable where appropriate (for `dump-state` and automated tests).
