# content-system-overview

Source PDF: docs/reference/content-system-overview.pdf

## Page 1

Content System
Philosophy
The engine provides mechanics.
Content provides creativity.
Adding content should require little or no engine code.
Cards
Cards are immutable data objects.
A Card contains:
Metadata
Tags
Rules
Effects
Flavor Text
Art Reference
Cards never execute logic themselves.
Abilities
Abilities are reusable data definitions.
They consist of:
Cost
Cooldown
Target Type
Effects
Keywords
Abilities contain no gameplay logic.
Effects perform the work.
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
1

## Page 2

Species
Species are simply Cards with the Species tag.
Examples:
Goblin
Skeleton
Fairy
Human
Mushroom
Nothing special exists in the engine for Species.
Classes
Classes are also Cards.
Examples:
Knight
Mage
Necromancer
Engineer
Monk
Classes usually grant:
Starting Abilities
Passive Rules
Stat Changes
• 
• 
• 
2

## Page 3

Relics
Relics are permanent Cards for a Run.
They typically contain triggered Rules.
Example:
Whenever you Kill an Enemy:
Gain 2 Armor .
Mutations
Mutations modify Characters in unusual ways.
Examples:
Gain Wings.
Become Tiny.
Become Undead.
Grow Four Arms.
Again, these are simply Cards with Rules.
Enemies
Enemies are generated from the same systems as Players.
Each Enemy contains:
Species Card
Class Card
Ability Cards
Passive Cards
Equipment Cards
Bosses are simply larger builds with more Rules.
• 
• 
• 
• 
• 
3

## Page 4

Rule Definition
Every Rule consists of:
Trigger
Conditions
Effects
Example
Trigger:
OnAttack
Condition:
Weapon has Fire tag
Effects:
Apply Burn
Gain 1 Energy
Effects
Effects are the smallest executable unit.
Examples:
Deal Damage
Heal
Gain Armor
Modify Stat
Apply Status
4

## Page 5

Summon
Grant Ability
Draw Card
All gameplay ultimately reduces to executing Effects.
Keywords
Keywords allow emergent gameplay.
Example
Fireball
Keywords:
Fire
Spell
Projectile
Any future Rule that references Fire, Spell, or Projectile automatically interacts with Fireball.
This minimizes bespoke code while maximizing build variety.
Future Content
The engine should comfortably support:
1,000+ Cards
500+ Abilities
100+ Species
100+ Classes
200+ Enemies
Hundreds of Relics and Status Effects
The guiding principle is that expanding the game should primarily involve authoring new data rather than
modifying engine logic.
• 
• 
• 
• 
• 
• 
5
