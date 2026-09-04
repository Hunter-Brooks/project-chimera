# pre-freeze-architecture-review

Source PDF: docs/architecture/pre-freeze-architecture-review.pdf

## Page 1

Architecture Review – Suggested Changes Before
Engine v1.0 Freeze
Document Version: 1.0
Status: Review Required
Scope: Combat Engine and Supporting Architecture
Purpose
The current engine architecture is well designed and successfully achieves the original objective of creating
a deterministic, event-driven combat engine.
This review is not intended to redesign the project. Instead, it documents architectural refinements that
should be completed before declaring the engine stable and shifting development toward the Game Layer .
The goal is to minimize future technical debt while avoiding unnecessary feature creep.
Overall Assessment
Current engine status:
✅ Event-driven architecture established
✅ Rule engine implemented conceptually
✅ Deterministic execution model
✅ Content-driven philosophy
✅ Clear module boundaries
✅ Strong testing strategy
Overall assessment:
The combat engine architecture is mature enough to begin game development.
Future work should primarily focus on building the game that uses the engine rather than expanding
engine capabilities.
Recommended Changes
• 
• 
• 
• 
• 
• 
1

## Page 2

1. Separate Engine Development from Game Development
Issue
Current documentation refers to overall project phases as though the engine represents the entire game.
Example:
Phase 4 Complete
This can become confusing once gameplay systems begin development.
Recommendation
Maintain two independent roadmaps.
Engine Roadmap
Engine Phase 1
Engine Phase 2
Engine Phase 3
Engine Phase 4
Engine Stable (v1.0)
Game Roadmap
Vertical Slice
Content Expansion
Meta Progression
Polish
Release
Reason
The combat engine should eventually become a relatively stable platform.
Future development should primarily occur in the Game Layer .
2

## Page 3

2. Update Engine Terminology
Issue
Several documents refer to the engine as a tactical combat engine.
The current design no longer supports tactical mechanics such as:
movement
positioning
range
cover
terrain
Recommendation
Rename references to:
Deterministic Turn-Based Combat Engine
This more accurately reflects the implemented design.
3. Standardize YAML as the Authoring Format
Issue
Some documentation still presents JSON examples.
Earlier architectural decisions established YAML as the canonical content format.
Recommendation
Use YAML for all documentation examples.
JSON may still be used internally where appropriate (serialization, caching, networking), but content authors
should only work with YAML.
• 
• 
• 
• 
• 
3

## Page 4

4. Simplify Content Definitions
Issue
Current documentation introduces multiple parallel definition models.
Example:
CardDefinition
AbilityDefinition
SpeciesDefinition
StatusDefinition
RelicDefinition
Most of these objects share identical metadata.
Recommendation
Create a shared base content model.
Example:
ContentDefinition
├── CardDefinition
├── AbilityDefinition
├── StatusDefinition
├── SpeciesDefinition
├── RelicDefinition
Shared properties should include:
id
name
description
keywords
rules
tags
Only unique fields should exist in specialized definitions.
• 
• 
• 
• 
• 
• 
4

## Page 5

Benefit
Reduced duplication
Easier serialization
Consistent tooling
Simpler content pipeline
5. Replace EnemyComposer with CharacterFactory
Issue
EnemyComposer is overly specific.
The runtime should construct all playable entities using the same pipeline.
Recommendation
Replace:
EnemyComposer
with:
CharacterFactory
The factory should construct:
Players
Enemies
Bosses
NPCs
Summons
Temporary Units
Mirror Copies
This provides a single runtime creation path.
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

6. Reconsider AI Module Placement
Issue
Current architecture places AI inside the combat engine.
The engine should execute actions—not decide them.
Recommendation
Move AI into the Game Layer .
The combat engine should expose an interface such as:
interfaceActionProvider{
funchooseAction(state: GameState):Action
}
Implementations may include:
HumanPlayerController
BasicEnemyAI
BossAI
ReplayController
NetworkController
AutomatedTests
Benefit
The engine becomes agnostic to where actions originate.
7. Freeze Engine Scope
Issue
As the project grows, there is a risk of continuously expanding the engine.
This often results in overengineering.
• 
• 
• 
• 
• 
• 
6

## Page 7

Recommendation
Declare Engine v1.0 feature complete once the Vertical Slice requirements are met.
Future engine modifications should only occur if:
a gameplay feature cannot be implemented using existing systems
a defect exists
performance requires architectural changes
Gameplay content should never require engine rewrites.
Strategic Recommendation
Development effort should now transition toward the Game Layer .
Upcoming systems include:
RunController
Map Generation
Node Progression
Reward Pipeline
Draft System
Economy
Shop
Boss Flow
Save/Load
Meta Progression
These systems should compose the existing engine rather than extending it whenever possible.
Long-Term Repository Structure
project-chimera/
app/
    Android application
    Compose UI
    Navigation
    Settings
game/
    RunController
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
• 
7

## Page 8

Map System
    Rewards
    Draft
    Shops
    Meta Progression
    Save System
engine/
    Combat Engine
    Event System
    Rule Engine
    Effect Engine
content/
    YAML gameplay definitions
docs/
    Specifications
    PRDs
    Architecture
This separation clearly distinguishes:
platform-specific code
gameplay systems
simulation engine
game content
documentation
Definition of Engine Completion
The engine should be considered stable when:
Combat executes deterministically.
Event processing is reliable.
Rule evaluation is complete.
Effect execution is reusable.
Content loads entirely from YAML.
Unit tests validate deterministic behavior .
New gameplay content can be added without modifying engine logic.
At this point, development focus should shift from building engine features to building player
experiences.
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
8

## Page 9

Final Recommendation
Freeze the combat engine once the above refinements are complete and tag it as engine-v1.0.
Subsequent milestones should prioritize delivering a playable game through the Game Layer rather than
introducing additional engine abstractions. The engine should become a stable foundation that changes
infrequently while gameplay systems, content, and UI evolve rapidly.
9
