package com.projectchimera.engine.events

data class BattleStarted(
    val battleId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class BattleEnded(
    val battleId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class Victory(
    val battleId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class Defeat(
    val battleId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class TurnStarted(
    val turnNumber: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class TurnEnded(
    val turnNumber: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class EnergyRestored(
    val amount: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class ActionStarted(
    val actorId: String,
    val actionId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class ActionCompleted(
    val actorId: String,
    val actionId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class AbilityActivated(
    val actorId: String,
    val abilityId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class AbilityResolved(
    val actorId: String,
    val abilityId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class AttackDeclared(
    val sourceId: String,
    val targetId: String,
    val baseDamage: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class DamageCalculated(
    val sourceId: String,
    val targetId: String,
    val calculatedDamage: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class DamageApplied(
    val targetId: String,
    val amount: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class ArmorChanged(
    val targetId: String,
    val amount: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class CriticalHit(
    val sourceId: String,
    val targetId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class CharacterDied(
    val characterId: String,
    val sourceId: String? = null,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class StatusApplied(
    val targetId: String,
    val statusId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class StatusRemoved(
    val targetId: String,
    val statusId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class EnergyChanged(
    val actorId: String,
    val amount: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class CooldownsReduced(
    val actorId: String,
    val reducedAbilityIds: List<String>,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class PassiveTriggered(
    val actorId: String,
    val passiveId: String,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event

data class HealthChanged(
    val actorId: String,
    val amount: Int,
    override val metadata: EventMetadata = EventMetadata.pending()
) : Event
