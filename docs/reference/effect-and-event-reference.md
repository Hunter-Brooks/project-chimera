# effect-and-event-reference

Source PDF: docs/reference/effect-and-event-reference.pdf

## Page 1

08 - Effect & Event Reference
Purpose
This document defines the primitive instruction set used by the game engine.
Every mechanic in Project Chimera must ultimately reduce to a combination of Events and Effects.
No gameplay feature should bypass this system.
Philosophy
The engine has only two responsibilities:
Publish Events.
Execute Effects.
Everything else—including cards, species, abilities, relics, enemies, bosses, and status effects—is built on
top of these primitives.
Event Lifecycle
Every action follows the same pattern:
Player chooses action
↓
Engine validates action
↓
ActionStarted
↓
Effects execute
↓
1. 
2. 
1

## Page 2

GameState changes
↓
Events describing those changes are published
↓
Rules react
↓
More Effects
↓
Repeat until queue empty
↓
Next Turn
The engine processes this as a queue. Effects may enqueue more Events, and Events may trigger more
Effects, but all processing is sequential and deterministic.
Event Contract
Every Event must:
Be immutable.
Describe something that already happened or is about to happen.
Never modify GameState directly.
Contain only the information necessary for Rules to evaluate it.
Each Event should include:
Event ID
Source Character
Target Character(s)
Ability (if applicable)
Card (if applicable)
Timestamp / sequence number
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

Core Events
Battle
BattleStarted
BattleEnded
Victory
Defeat
Turn
TurnStarted
TurnEnded
EnergyRestored
Character
CharacterSpawned
CharacterSummoned
CharacterDied
CharacterRevived
Actions
ActionStarted
ActionCompleted
Abilities
AbilityActivated
AbilityResolved
CooldownStarted
CooldownFinished
Combat
AttackDeclared
DamageCalculated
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
• 
• 
• 
• 
• 
• 
3

## Page 4

DamageApplied
CriticalHit
ArmorChanged
HealingApplied
Status
StatusApplied
StatusRemoved
StatusExpired
StatusStackChanged
Cards
CardAdded
CardRemoved
CardUpgraded
Resources
EnergyChanged
HealthChanged
StatChanged
Miscellaneous
ItemUsed
RelicTriggered
PassiveTriggered
KeywordTriggered
Effect Contract
Effects are the only objects allowed to mutate GameState.
Every Effect must:
Accept GameState.
Perform exactly one responsibility.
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
• 
• 
• 
• 
• 
• 
• 
4

## Page 5

Return any generated Events.
Never execute another Effect directly.
Effects should be composable.
Primitive Effects
These are the building blocks of the engine.
Character
DealDamage
Heal
KillCharacter
ReviveCharacter
SummonCharacter
Resources
GainEnergy
SpendEnergy
ModifyHealth
ModifyArmor
ModifyStat
Status
ApplyStatus
RemoveStatus
RefreshStatus
ExtendStatus
Abilities
GrantAbility
RemoveAbility
UpgradeAbility
ReduceCooldown
ResetCooldown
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

Cards
AddCard
RemoveCard
UpgradeCard
Equipment
EquipItem
UnequipItem
Utility
DrawDraftChoices
AddRelic
RemoveRelic
LogCombatMessage
Rules
Rules connect Events to Effects.
A Rule consists of:
Trigger
↓
Conditions
↓
Effects
Rules never modify GameState themselves.
They only decide whether Effects should execute.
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

Example Rule
Name:
Flaming Blade
Trigger:
AttackDeclared
Conditions:
Weapon has Fire keyword
Effects:
Apply Burn
Example Rule
Name:
Battle Rage
Trigger:
CharacterKilled
Conditions:
Source == Player
Effects:
Gain 2 Strength
Restore 1 Energy
Conditions
Conditions determine whether a Rule activates.
7

## Page 8

Primitive Conditions:
Has Keyword
Has Status
Missing Status
Health Below %
Health Above %
Critical Hit
Ability Used
Card Owned
Species Is
Class Is
Enemy Count
Ally Count
Turn Number
Random Chance (modified by Luck)
Damage Type
Source Is Self
Source Is Ally
Source Is Enemy
Conditions should be composable with logical AND/OR operators.
Keywords
Keywords describe content. They have no inherent behavior .
Examples:
Fire
Ice
Lightning
Poison
Holy
Undead
Nature
Machine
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
• 
• 
• 
• 
• 
8

## Page 9

Summon
Spell
Melee
Projectile
Weapon
Passive
Healing
Shield
Future cards interact through Keywords rather than explicit references.
Execution Order
To ensure deterministic outcomes, the engine processes events in this order:
Publish Event
Find matching Rules
Evaluate Conditions
Collect Effects
Sort Effects (if priorities exist)
Execute Effects
Publish resulting Events
Repeat until no Events remain
No recursion. The queue must always be processed iteratively.
Effect Priorities
Some Effects require ordering.
Suggested priorities:
Resource validation
Damage calculation
Armor & Barrier
1. 
2. 
3. 
4. 
5. 
6. 
7. 
8. 
1. 
2. 
3. 
9

## Page 10

Health modification
Death checks
Status application
Passive triggers
Cleanup
This ordering should remain consistent throughout the engine.
Deterministic Randomness
The engine should own a single seeded Random instance.
All random operations must use it.
Examples:
Critical hits
Loot rolls
Draft selection
Random target selection
Event outcomes
This enables replayability, debugging, and reproducible tests.
Engine Constraints
The Combat Engine must never contain logic such as:
"If Fireball..."
"If Goblin..."
"If Poison..."
Those behaviors belong entirely in data (Rules, Effects, Conditions, Keywords).
If implementing a new card requires modifying CombatEngine, the design should be reconsidered.
Future Expansion
Because every gameplay mechanic is expressed through Events, Conditions, and Effects, the engine can
support future systems—including new keywords, relics, procedural enemies, challenge modifiers, or
4. 
5. 
6. 
7. 
8. 
• 
• 
• 
• 
• 
• 
• 
• 
10

## Page 11

entirely new archetypes—without fundamental changes to the core architecture. The engine remains stable
while content grows.
11
