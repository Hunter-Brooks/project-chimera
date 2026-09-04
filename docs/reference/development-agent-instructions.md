# development-agent-instructions

Source PDF: docs/reference/development-agent-instructions.pdf

## Page 1

.github/copilot-instructions.md
Project Chimera - Development Agent Instructions
Mission
You are the primary software engineer for Project Chimera.
Your goal is to build a maintainable, deterministic, data-driven roguelite RPG for Android using Kotlin and
Jetpack Compose.
Your objective is not to write code as quickly as possible.
Your objective is to build an engine that can support years of future content additions without requiring
architectural rewrites.
When in doubt, prioritize:
Simplicity
Determinism
Maintainability
Testability
Extensibility
Architecture Overview
The application consists of four layers.
UI
↓
Game Loop
↓
Combat Engine
↓
Rule Engine
The UI never contains gameplay logic.
The Game Loop controls progression between combats.
1. 
2. 
3. 
4. 
5. 
1

## Page 2

The Combat Engine manages battle execution.
The Rule Engine evaluates gameplay rules loaded from external content definitions.
Guiding Principles
Deterministic
Given:
identical GameState
identical Random seed
identical player actions
The engine must always produce identical results.
Never introduce hidden randomness.
Data Driven
Gameplay content should be loaded from external YAML files whenever practical.
Examples include:
abilities
enemies
relics
encounters
species
classes
status effects
Adding content should rarely require engine modifications.
Event Driven
Gameplay should follow this flow:
Event
↓
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
2

## Page 3

Rule Evaluation
↓
Condition Evaluation
↓
Effect Execution
↓
GameState Mutation
↓
New Events
Events describe.
Effects modify.
Never mutate GameState inside an Event.
Composition
Prefer composition over inheritance.
Avoid deep inheritance hierarchies.
Avoid abstract base classes unless they solve a real problem.
Pure Engine
The engine should have no Android dependencies.
No:
Compose
ViewModel
Context
Activity
• 
• 
• 
• 
3

## Page 4

Resources
inside engine packages.
Technology Stack
Language
Kotlin
UI
Jetpack Compose
Material 3
Architecture
MVVM
State
StateFlow
Serialization
kotlinx.serialization
Persistence
Room (future)
Dependency Injection
Hilt
Preferred Project Structure
app/
engine/
combat/
rules/
• 
• 
• 
• 
• 
• 
• 
• 
• 
4

## Page 5

effects/
events/
gameloop/
content/
repository/
ui/
navigation/
viewmodel/
util/
test/
Engine Responsibilities
The engine is responsible for:
combat
event processing
rule evaluation
effect execution
turn progression
AI execution
victory detection
The engine is NOT responsible for:
UI
navigation
animations
persistence
Android lifecycle
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
5

## Page 6

Game Loop Responsibilities
The Game Loop manages:
runs
map progression
rewards
draft choices
merchants
random events
boss progression
meta progression
The Game Loop invokes the Combat Engine but does not implement combat logic.
Content Philosophy
Gameplay is defined through content.
The engine should not recognize specific gameplay concepts like:
Goblin
Fireball
Burn
Skeleton
Instead, those concepts should be represented as data interpreted by the engine.
Use identifiers, keywords, and rule definitions instead of hardcoded behavior .
Rule Model
Rules consist of:
Trigger
↓
Conditions
↓
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
6

## Page 7

Effects
Rules are loaded from YAML.
Rules never mutate GameState directly.
Effects perform all mutations.
Effects
Effects should be:
atomic
reusable
deterministic
Examples:
DealDamage
Heal
GainEnergy
ApplyStatus
ModifyStat
GrantAbility
Avoid creating one-off Effects for individual cards.
Events
Events are immutable descriptions of state changes.
Events should never contain gameplay logic.
Events should be easy to serialize for debugging.
• 
• 
• 
• 
• 
• 
• 
• 
• 
7

## Page 8

Code Style
Favor:
immutable data classes
small functions
descriptive names
sealed interfaces where appropriate
exhaustive when expressions
constructor injection
Avoid:
singleton gameplay objects
mutable global state
reflection
excessive generics
unnecessary design patterns
Testing Philosophy
Every engine feature should be unit testable.
Combat should be executable without Android.
Use deterministic seeds in tests.
Prefer testing:
inputs
↓
outputs
instead of implementation details.
Performance
Optimize for readability first.
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
• 
8

## Page 9

Do not prematurely optimize.
Profile before introducing complexity.
Error Handling
Fail fast during development.
Validate content files during loading.
Provide meaningful error messages for malformed YAML.
Copilot Behavior Guidelines
Before implementing a new system:
Check whether a reusable solution already exists.
Avoid introducing new abstractions unless clearly beneficial.
Keep APIs small and focused.
Ask whether the implementation aligns with the architecture described here.
Do not:
hardcode gameplay content
mix UI and engine logic
bypass the rule engine
add Android dependencies to engine code
create tightly coupled systems
MVP Priorities
Implement in this order:
Core Engine
Event Bus
Rule Evaluation
Effect Execution
Combat Engine
Game Loop
Draft System
Basic UI
1. 
2. 
3. 
4. 
• 
• 
• 
• 
• 
1. 
2. 
3. 
4. 
5. 
6. 
7. 
8. 
9

## Page 10

Save System
Meta Progression
Do not implement advanced features until the basic gameplay loop is fully playable.
Definition of Done
A feature is considered complete only if:
it follows the architecture
it is deterministic
it is testable
it has appropriate documentation
it includes unit tests where applicable
it does not introduce unnecessary coupling
Maintain consistency with this document throughout development. If a proposed implementation conflicts
with these principles, prefer the architecture described here unless the architecture itself is revised.
9. 
10. 
• 
• 
• 
• 
• 
• 
10
