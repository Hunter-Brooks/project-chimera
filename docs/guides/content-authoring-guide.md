# Project Chimera Content Authoring Guide

This guide explains how to add gameplay content without changing combat engine code.

## Supported Content Types

`ContentBundle` supports:

- cards
- abilities
- species
- classes
- relics
- statuses

## Authoring Workflow

1. Add or edit content in YAML using the schemas in `engine-content`.
2. Ensure all IDs are unique and non-blank.
3. Ensure each class references existing ability IDs.
4. Ensure each class `passiveStatusIds` references existing status IDs.
5. Keep status definitions valid:
   - `duration > 0`
   - `maxStacks > 0`
   - `stackBehavior` in `refresh | stack | replace`
   - status rule `triggerEvent` and `effectType` are non-blank
6. Run tests:
   - `:engine-content:test`
   - `:engine-testkit:test`

## Ability/Data Model Notes

All content types share base metadata through `ContentDefinition`:

- id
- name
- description
- keywords
- ruleRefs
- tags

Abilities are modeled as data and resolved through action runtime definitions.
A typical ability payload includes:

- id
- name
- energyCost
- targetType
- keywords

Keywords enable interactions without content-name branching.

## Status Rules

Statuses are data-driven and include:

- duration
- stackBehavior
- optional keywords
- rules (`triggerEvent`, optional `requiredKeyword`, `effectType`, `amount`)

During combat, status rules trigger from events (for example `TurnStarted`) and emit effect descriptors that resolve to events.

## Example: Add a New Card and Ability

1. Add card:
   - `id: card-frost-bolt`
   - keywords: `cold`, `spell`
2. Add ability:
   - `id: ability-frost-bolt`
   - `energyCost: 1`
   - keywords: `cold`, `spell`
3. Add the ability ID to a class `startingAbilityIds`.
4. Verify via tests that:
   - content loads
   - keyword index finds card/ability by `cold`
   - no engine-core code changed

## Guardrails

Do not add named-content branching in engine code (examples: `if cardId == \"Fireball\"`, keyword hardcoding by content name).
All behavior should be represented by data + rules + effects.

## Validation Checklist for Authors

- IDs are unique and non-empty.
- References are resolvable.
- Keywords are normalized and intentional.
- Status stack behavior is valid.
- Tests are green.
