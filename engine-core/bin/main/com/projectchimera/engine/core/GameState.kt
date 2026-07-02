package com.projectchimera.engine.core

import com.projectchimera.engine.content.AppliedStatus
import com.projectchimera.engine.content.Keyword
import com.projectchimera.engine.content.StatusDefinition
import com.projectchimera.engine.events.Event
import com.projectchimera.engine.events.EventMetadata

enum class TurnPhase {
    BATTLE_START,
    TURN_START,
    PLAYER_ACTION,
    ENEMY_ACTION,
    TURN_END,
    BATTLE_END
}

data class CombatantState(
    val id: String,
    val health: Int,
    val maxHealth: Int,
    val armor: Int = 0,
    val shield: Int = 0,
    val statuses: List<String> = emptyList(),
    val appliedStatuses: List<AppliedStatus> = emptyList(),
    val keywords: Set<Keyword> = emptySet(),
    val isAlive: Boolean = health > 0
)

enum class ActionType {
    PRIMARY,
    FREE
}

data class ActionRuntimeDefinition(
    val actionId: String,
    val actionType: ActionType,
    val energyCost: Int = 0,
    val baseDamage: Int = 0
)

interface RandomProvider {
    val seed: Long
    val counter: Long

    fun nextInt(bound: Int): Pair<Int, RandomProvider>
}

data class DeterministicRng(
    override val seed: Long,
    override val counter: Long = 0
) : RandomProvider {
    fun nextDeterministicInt(bound: Int): Pair<Int, DeterministicRng> {
        require(bound > 0) { "bound must be > 0" }
        val mixed = mix64(seed + counter)
        val value = ((mixed ushr 1) % bound.toLong()).toInt()
        return value to copy(counter = counter + 1)
    }

    override fun nextInt(bound: Int): Pair<Int, RandomProvider> {
        val (value, next) = nextDeterministicInt(bound)
        return value to next
    }

    private fun mix64(value: Long): Long {
        var z = value + (-7046029254386353131L)
        z = (z xor (z ushr 30)) * (-4658895280553007687L)
        z = (z xor (z ushr 27)) * (-7723592293110705685L)
        return z xor (z ushr 31)
    }
}

data class GameState(
    val battleId: String,
    val player: CombatantState,
    val enemies: List<CombatantState>,
    val turnNumber: Int = 1,
    val phase: TurnPhase = TurnPhase.BATTLE_START,
    val energy: Int = 0,
    val maxEnergy: Int = 3,
    val primaryActionsUsed: Int = 0,
    val freeActionsUsed: Int = 0,
    val maxPrimaryActionsPerTurn: Int = 1,
    val maxFreeActionsPerTurn: Int = 1,
    val plannedPlayerActions: List<String> = listOf("action-free-1", "action-primary-1"),
    val plannedTargetsByActionId: Map<String, String> = emptyMap(),
    val playerActionDefinitions: Map<String, ActionRuntimeDefinition> = mapOf(
        "action-free-1" to ActionRuntimeDefinition(
            actionId = "action-free-1",
            actionType = ActionType.FREE,
            energyCost = 0,
            baseDamage = 0
        ),
        "action-primary-1" to ActionRuntimeDefinition(
            actionId = "action-primary-1",
            actionType = ActionType.PRIMARY,
            energyCost = 1,
            baseDamage = 6
        )
    ),
    val enemyActionDefinitions: Map<String, ActionRuntimeDefinition> = mapOf(
        "action-enemy-1" to ActionRuntimeDefinition(
            actionId = "action-enemy-1",
            actionType = ActionType.PRIMARY,
            energyCost = 0,
            baseDamage = 3
        ),
        "action-enemy-2" to ActionRuntimeDefinition(
            actionId = "action-enemy-2",
            actionType = ActionType.PRIMARY,
            energyCost = 0,
            baseDamage = 2
        )
    ),
    val statusDefinitionsById: Map<String, StatusDefinition> = emptyMap(),
    val cooldowns: Map<String, Int> = emptyMap(),
    val battleStatuses: List<String> = emptyList(),
    val combatLog: List<String> = emptyList(),
    val eventLog: List<EventMetadata> = emptyList(),
    val rng: DeterministicRng = DeterministicRng(seed = 0)
) {
    fun withLog(message: String): GameState = copy(combatLog = combatLog + message)

    fun withEvent(event: Event): GameState = copy(eventLog = eventLog + event.metadata)
}
