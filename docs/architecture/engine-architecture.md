# engine-architecture

Source PDF: docs/architecture/engine-architecture.pdf

## Page 1

Engine Architecture
Purpose
The engine exists to execute game rules.
It should never contain logic specific to individual cards, abilities, species, classes, relics, enemies, or
bosses.
The engine should be capable of supporting thousands of content definitions without modification.
Core Principles
Data Driven
Everything should be data whenever possible.
Content should not require engine changes.
Event Driven
Nothing modifies game state directly.
Everything occurs because of an Event.
Composition
No inheritance trees.
Everything is composed from reusable pieces.
Pure Kotlin
The engine must have zero Android dependencies.
1

## Page 2

This allows:
Unit testing
Desktop simulation
Balance tools
AI testing
High Level Architecture
UI
↓
ViewModel
↓
Game Engine
↓
Event Bus
↓
Rule Engine
↓
Effects
↓
Game State
Engine Responsibilities
The engine is responsible for:
Managing GameState
Publishing Events
• 
• 
• 
• 
• 
• 
2

## Page 3

Resolving Effects
Processing Turns
Selecting AI Actions
Detecting Victory
Detecting Defeat
Nothing more.
GameState
GameState contains all mutable information.
GameState
Player
Enemies
Current Turn
Current Phase
Combat Log
Random Number Generator
Current Battle
Only Effects may mutate GameState.
Event Bus
Every meaningful action becomes an Event.
Examples
BattleStarted
TurnStarted
ActionStarted
• 
• 
• 
• 
• 
3

## Page 4

AbilityUsed
DamageCalculated
DamageApplied
HealApplied
StatusApplied
CharacterKilled
BattleWon
BattleLost
Events are immutable.
Events never modify state.
They only describe something that happened.
Rule Engine
Rules subscribe to Events.
When an Event occurs:
Engine publishes Event.
Rules determine whether they care.
Matching Rules create Effects.
Effects execute.
Effects may generate additional Events.
This creates a flexible chain of reactions.
Effect Pipeline
Example:
Player casts Fireball.
1. 
2. 
3. 
4. 
5. 
4

## Page 5

↓
AbilityUsed
↓
DealDamageEffect
↓
DamageApplied
↓
BurnApplied
↓
EnemyKilled
↓
OnKill passive activates
↓
GainArmorEffect
↓
ArmorChanged
Every step is deterministic and observable.
Determinism
Given:
Same GameState
Same Random Seed
Same Player Decisions
The battle must always produce identical results.
• 
• 
• 
5

## Page 6

This simplifies debugging, balancing, and replay support.
Design Rule
If a feature requires adding a special case inside the Combat Engine, reconsider the design. Prefer
implementing it as a new Rule or Effect.
6
