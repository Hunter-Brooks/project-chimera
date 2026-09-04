# Project Chimera — Kotlin Engine Implementation Checklist

## Goal
Implement a deterministic, data-driven combat engine where all gameplay behavior is expressed through **Events, Rules, and Effects**.

## Module Layout (Pure Kotlin)

- `engine-core`
  - `GameState`
  - `GameLoop` / `TurnProcessor`
  - `RandomProvider` (seeded)
- `engine-events`
  - Event interfaces/base types
  - Event queue and event metadata (`id`, `source`, `target`, `sequence`)
- `engine-rules`
  - Rule definitions (`trigger`, `conditions`, `effects`)
  - Rule matcher/subscriber registry
- `engine-effects`
  - Effect interface + implementations (single responsibility only)
  - Effect priority sorter
- `engine-content`
  - Data models for Cards, Abilities, Species, Classes, Relics, Statuses
  - Keyword/tag model
- `engine-ai`
  - Enemy action selection
- `engine-testkit`
  - Determinism harness
  - Scenario fixtures

## Build Order (Do This In Sequence)

1. **Define core contracts**
   - `Event` is immutable and never mutates state.
   - `Effect` is the only mutable state boundary.
   - `Rule` maps matching events to effects.

2. **Implement deterministic queue pipeline**
   - Publish event → match rules → evaluate conditions → collect effects → sort by priority → execute effects → publish resulting events.
   - Ensure iterative queue processing only (no recursion).

3. **Implement baseline GameState**
   - Player, enemies, turn/phase, resources, status list, combat log, seeded RNG.
   - Enforce all mutation through effects.

4. **Implement core event set**
   - Battle: `BattleStarted`, `BattleEnded`, `Victory`, `Defeat`
   - Turn: `TurnStarted`, `TurnEnded`, `EnergyRestored`
   - Action/Ability: `ActionStarted`, `ActionCompleted`, `AbilityActivated`, `AbilityResolved`
   - Combat: `AttackDeclared`, `DamageCalculated`, `DamageApplied`, `CriticalHit`
   - Status/Resource: `StatusApplied`, `StatusRemoved`, `EnergyChanged`, `HealthChanged`

5. **Implement combat effects**
   - `ValidateResourceEffect`
   - `CalculateDamageEffect`
   - `ApplyArmorAndShieldEffect`
   - `ApplyHealthChangeEffect`
   - `RunDeathCheckEffect`
   - `ApplyStatusEffect`

6. **Add effect priority ordering**
   - Resource validation
   - Damage calculation
   - Armor/barrier
   - Health modification
   - Death checks
   - Status application
   - Passive triggers
   - Cleanup

7. **Implement turn framework**
   - Start-turn status/passive resolution
   - Cooldown reduction
   - Energy restoration
   - Player primary + free action handling
   - Enemy turn
   - End-turn

8. **Implement content ingestion (data only)**
   - Cards/abilities from JSON/YAML/Kotlin data files.
   - No card/species/class-specific `if` branches in combat engine.
   - Keywords drive interactions.

9. **Implement rule-driven status model**
   - Status = trigger + condition(s) + effect(s) + duration + stack behavior.
   - Example: Burn triggers on `TurnStarted` and applies HP loss effect.

10. **Implement enemy composition system**
   - Enemy built from same content primitives as player (species/class/abilities/passives/equipment).
   - Boss = larger composition, not custom engine path.

## Acceptance Criteria (Must Pass)

- Same `GameState` + same seed + same decisions = identical event log and final state.
- Every combat stage emits events in correct order.
- No engine-level special-cases for named content (`Fireball`, `Goblin`, `Poison`, etc.).
- Effects are single-purpose and independently testable.
- Rules are declarative and content-extensible.
- Core engine has zero Android dependencies.

## Test Checklist

- **Determinism tests**
  - Replay same battle input 100+ times with same seed, verify exact output equality.
- **Damage pipeline tests**
  - Validate order: attack → calculate → armor/shield → apply damage → death check → death events.
- **Rule matching tests**
  - Ensure only matching triggers/conditions generate effects.
- **Status lifecycle tests**
  - Apply, stack, expire, and remove behavior.
- **Turn economy tests**
  - Verify primary action limits and free action allowances.
- **Content scaling tests**
  - Load large card/ability datasets without engine code changes.

## Guardrails (Do Not Violate)

- Do not mutate state from event classes, rules, or content definitions.
- Do not add inheritance-heavy gameplay hierarchies when composition works.
- Do not use unseeded randomness.
- Do not let UI/ViewModel own gameplay logic.

## Definition of Done

- Minimal vertical slice battle works end-to-end with event log visibility.
- Determinism and combat pipeline tests pass.
- At least one status, one passive trigger, and one keyword interaction validated.
- New card/ability can be added via data only, with no combat engine modification.
