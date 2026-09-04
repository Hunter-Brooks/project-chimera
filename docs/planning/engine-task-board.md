# Project Chimera — Kotlin Engine Task Board

## Planning Assumptions

- Team velocity target: 1–2 engineers.
- Estimate unit: **ideal engineering days**.
- Goal: ship a deterministic turn-based combat engine vertical slice first, then scale content.

## Parallel Roadmaps

### Engine Roadmap

- Engine Phase 1
- Engine Phase 2
- Engine Phase 3
- Engine Phase 4
- Engine Stable (v1.0)

### Game Roadmap

- Vertical Slice
- Content Expansion
- Meta Progression
- Polish
- Release

## Phase 1 — Engine Skeleton & Deterministic Core (Week 1)

### Objective

Establish the non-negotiable architecture: immutable events, effect-only mutation, iterative event queue.

### Tasks

| ID    | Task                                                                                                                                        | Estimate | Depends On   | Done When                                                                       |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------- | -------: | ------------ | ------------------------------------------------------------------------------- |
| P1-01 | Create module structure (`engine-core`, `engine-events`, `engine-rules`, `engine-effects`, `engine-content`, `engine-ai`, `engine-testkit`) |     0.5d | —            | Modules build and are dependency-clean                                          |
| P1-02 | Define core contracts (`Event`, `Rule`, `Effect`, `Condition`)                                                                              |     1.0d | P1-01        | Interfaces finalized and documented                                             |
| P1-03 | Implement `GameState` baseline + seeded RNG provider                                                                                        |     1.0d | P1-02        | GameState compiles and RNG is injectable/seeded                                 |
| P1-04 | Implement iterative event queue pipeline                                                                                                    |     1.5d | P1-02, P1-03 | Event publish->match->conditions->effects->execute loop works without recursion |
| P1-05 | Add effect priority ordering strategy                                                                                                       |     0.5d | P1-04        | Priority ordering test passes                                                   |
| P1-06 | Add determinism harness in `engine-testkit`                                                                                                 |     1.0d | P1-04        | Same input+seed gives identical event log/state                                 |

**Phase Estimate:** 5.5 days

**Phase Exit Criteria**

- Determinism test passes over repeated runs.
- No state mutation outside effects.
- Engine has zero Android dependency.

## Phase 2 — Combat Vertical Slice (Week 2)

### Objective

Deliver a playable single-battle loop with fully observable event chain and deterministic outcomes.

### Tasks

| ID    | Task                                                                                                                             | Estimate | Depends On   | Done When                                         |
| ----- | -------------------------------------------------------------------------------------------------------------------------------- | -------: | ------------ | ------------------------------------------------- |
| P2-01 | Implement core event set (battle/turn/action/combat/status/resource)                                                             |     1.0d | P1-04        | Event definitions complete and immutable          |
| P2-02 | Implement combat effects (`ValidateResource`, `CalculateDamage`, `ApplyArmorShield`, `ApplyHealth`, `DeathCheck`, `ApplyStatus`) |     2.0d | P2-01        | All core effects unit-tested                      |
| P2-03 | Implement turn processor (start turn, cooldowns, energy restore, action windows, enemy turn, end turn)                           |     1.5d | P2-01, P2-02 | Turn lifecycle emits expected events              |
| P2-04 | Implement basic AI action selection (simple deterministic heuristic)                                                             |    0.75d | P2-03        | Enemy takes valid actions each turn               |
| P2-05 | Build combat log/event trace output                                                                                              |     0.5d | P2-03        | Full event chain is inspectable                   |
| P2-06 | Write damage pipeline and turn economy tests                                                                                     |     1.0d | P2-02, P2-03 | Tests assert exact event ordering and constraints |

**Phase Estimate:** 6.75 days

**Phase Exit Criteria**

- One complete battle runs end-to-end.
- Damage pipeline order is correct.
- Player action economy constraints are enforced.

## Phase 3 — Data-Driven Content System (Week 3)

### Objective

Move mechanics expression into data so adding content requires no engine code changes.

### Tasks

| ID    | Task                                                                            | Estimate | Depends On   | Done When                                                    |
| ----- | ------------------------------------------------------------------------------- | -------: | ------------ | ------------------------------------------------------------ |
| P3-01 | Define content schemas for cards, abilities, species, classes, relics, statuses |     1.0d | P1-02        | Schema validated with sample datasets                        |
| P3-02 | Implement content loader (YAML/Kotlin data; JSON optional internal)             |     1.5d | P3-01        | Content loads into runtime models                            |
| P3-03 | Implement keyword/tag interaction model                                         |     1.0d | P3-01        | Rules can target keywords without bespoke code               |
| P3-04 | Implement rule-driven status lifecycle (duration/stack/expire)                  |     1.5d | P2-02, P3-02 | Burn-like status example works end-to-end                    |
| P3-05 | Implement enemy composition from same primitives as player                      |     1.0d | P3-02, P2-04 | Enemy can be assembled from species+class+abilities+passives |
| P3-06 | Add “new card via data only” integration test                                   |    0.75d | P3-02, P3-03 | New content added without engine changes                     |

**Phase Estimate:** 6.75 days

**Phase Exit Criteria**

- New card/ability added without touching combat engine.
- Keywords drive interactions correctly.
- Status lifecycle behavior is deterministic.

## Phase 4 — Scale, Validation, and Hardening (Week 4)

### Objective

Ensure architecture remains stable at larger content scale and under replay/testing pressure.

### Tasks

| ID    | Task                                                                        | Estimate | Depends On | Done When                                           |
| ----- | --------------------------------------------------------------------------- | -------: | ---------- | --------------------------------------------------- |
| P4-01 | Build replay test suite (same seed + decisions = same outputs)              |     1.0d | P3-06      | Replay equality validated across multiple scenarios |
| P4-02 | Add content scale loading tests (1000+ cards, 500+ abilities synthetic set) |     1.0d | P3-02      | Data load performance and memory are acceptable     |
| P4-03 | Add architecture guardrail tests (forbidden named-content branching)        |    0.75d | P3-06      | CI fails on anti-pattern assertions                 |
| P4-04 | Add regression pack for event ordering edge cases                           |     1.0d | P2-06      | Event sequence regressions are caught               |
| P4-05 | Produce developer docs + examples for content authors                       |     1.0d | P3-06      | Contributors can author content from docs only      |

**Phase Estimate:** 4.75 days

**Phase Exit Criteria**

- Determinism guaranteed by automated tests.
- Engine scales with content growth.
- Content authoring workflow is documented and repeatable.

## Milestones & Timeline

- **M1 (End Week 1):** Deterministic engine skeleton complete.
- **M2 (End Week 2):** Playable combat vertical slice complete.
- **M3 (End Week 3):** Data-driven content system complete.
- **M4 (End Week 4):** Validation, scale testing, and hardening complete.

## Engine Scope Freeze (v1.0)

Declare the deterministic turn-based combat engine feature-complete once Phase 4 exit criteria are satisfied.

After v1.0, engine changes should only happen when:

- a gameplay feature cannot be implemented with existing engine systems
- a defect exists
- performance or stability requires architectural changes

New gameplay content should not require engine rewrites.

## Game Layer Transition Targets

Primary post-engine systems should live in the game layer and compose the engine:

- RunController
- Map Generation
- Node Progression
- Reward Pipeline
- Draft System
- Economy
- Shop
- Boss Flow
- Save/Load
- Meta Progression

## Phase 5 Intended Execution (Current)

**Status:** M5-A Complete (January 2025) | M5-B/C/D In Progress

The full Phase 5 plan is documented in:

- [interactive-combat-playable-gate-plan.md](interactive-combat-playable-gate-plan.md)

### ✅ M5-A Complete: Interactive Combat Session API + Deck-Building System

**Deliverables Achieved:**
- Interactive combat API with 6 methods in `RunController` (start, getActions, getTargets, execute, endTurn, instantVictory)
- Full deck-building card system (draw/discard/shuffle cycle, Slay-the-Spire style)
- Armor system (blocks damage, clears at player turn start)
- CLI integration with turn-by-turn commands
- Testing utility (auto-resolve as instant victory)

**Card System:**
- Complete card definitions (CardType: ATTACK/SKILL, energyCost, damage, block)
- Starter deck: 2× Strike + 1× Defend
- Draft pool: 7 varied cards
- Draw 3 at turn start, discard all at turn end

**Combat Flow:**
- Player turn: Draw 3 → use cards (immediate effects) → auto-end when hand empty or manual endturn
- Enemy turn: All alive enemies attack → armor blocks damage → armor clears → draw 3 new cards

**Next Steps:** M5-B (Desktop UI integration), M5-C (Android MVVM), M5-D (End-to-end validation)

Release-gate policy for playable app status:

- ✅ Interactive turn-by-turn combat is required before playable sign-off.
- ✅ Deterministic replay behavior must remain intact for fixed seed + decisions.
- ⚠️ End-to-end run continuity (combat -> reward/draft -> progression -> save/load continue) must pass. (Pending M5-D)

## Risk Register (Top 5)

| Risk                                 | Impact                      | Mitigation                                                   |
| ------------------------------------ | --------------------------- | ------------------------------------------------------------ |
| Mutation leaks outside effects       | Breaks determinism          | Enforce via code review + tests around state boundary        |
| Hidden recursion in event processing | Non-terminating chains      | Single iterative queue implementation + max cycle safeguards |
| Content schema drift                 | Authoring instability       | Versioned schema + validation at load time                   |
| Priority ordering ambiguity          | Inconsistent combat results | Centralized priority table + ordering tests                  |
| RNG misuse                           | Non-reproducible behavior   | Single seeded RNG provider injected everywhere               |

## Suggested Sprint Backlog (First 10 Tickets)

1. P1-01 Module structure scaffolding
2. P1-02 Core contracts
3. P1-03 GameState + seeded RNG
4. P1-04 Event queue pipeline
5. P1-05 Effect priorities
6. P1-06 Determinism harness
7. P2-01 Core event set
8. P2-02 Combat effects
9. P2-03 Turn processor
10. P2-06 Damage/turn tests

## Quick Capacity Math

- Total estimate: **23.75 ideal days**.
- With 1 engineer: ~5 working weeks (with overhead).
- With 2 engineers and minimal contention: ~3 working weeks.
