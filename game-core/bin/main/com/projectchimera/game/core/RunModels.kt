package com.projectchimera.game.core

import com.projectchimera.engine.core.ActionRuntimeDefinition
import com.projectchimera.engine.core.ActionType
import com.projectchimera.engine.core.DeterministicRng

enum class EncounterType {
    COMBAT,
    ELITE,
    BOSS
}

enum class RunStatus {
    IN_PROGRESS,
    VICTORY,
    DEFEAT
}

enum class CardType {
    ATTACK,    // Deals damage to enemies
    SKILL      // Utility (defend, buff, debuff, etc)
}

data class DraftCard(
    val id: String,
    val name: String,
    val cardType: CardType,
    val energyCost: Int,
    val damage: Int = 0,
    val block: Int = 0,  // Armor gained
    val weight: Int = 100  // For draft pool randomization
)

data class RunReward(
    val gold: Int,
    val draftOptions: List<DraftCard>,
    val relicId: String? = null
)

data class RunSession(
    val runId: String,
    val map: List<EncounterType>,
    val currentNodeIndex: Int,
    val status: RunStatus,
    val playerHealth: Int,
    val playerMaxHealth: Int,
    val gold: Int,
    val deck: List<DraftCard>,
    val relics: Set<String>,
    val rng: DeterministicRng,
    val pendingReward: RunReward? = null,
    val lastEncounter: EncounterType? = null
) {
    val currentEncounter: EncounterType?
        get() = map.getOrNull(currentNodeIndex)

    fun isTerminal(): Boolean = status == RunStatus.VICTORY || status == RunStatus.DEFEAT
}

data class EncounterResolution(
    val session: RunSession,
    val wonEncounter: Boolean,
    val turnsExecuted: Int
)

object MvpRunDefaults {
    val linearMap: List<EncounterType> = listOf(
        EncounterType.COMBAT,
        EncounterType.COMBAT,
        EncounterType.ELITE,
        EncounterType.COMBAT,
        EncounterType.BOSS
    )

    val starterDeck: List<DraftCard> = listOf(
        DraftCard(
            id = "card-strike",
            name = "Strike",
            cardType = CardType.ATTACK,
            energyCost = 1,
            damage = 6,
            weight = 100
        ),
        DraftCard(
            id = "card-strike",
            name = "Strike",
            cardType = CardType.ATTACK,
            energyCost = 1,
            damage = 6,
            weight = 100
        ),
        DraftCard(
            id = "card-defend",
            name = "Defend",
            cardType = CardType.SKILL,
            energyCost = 0,
            block = 5,
            weight = 100
        )
    )

    val draftPool: List<DraftCard> = listOf(
        DraftCard(
            id = "card-heavy-strike",
            name = "Heavy Strike",
            cardType = CardType.ATTACK,
            energyCost = 2,
            damage = 10,
            weight = 30
        ),
        DraftCard(
            id = "card-quick-slash",
            name = "Quick Slash",
            cardType = CardType.ATTACK,
            energyCost = 0,
            damage = 3,
            weight = 45
        ),
        DraftCard(
            id = "card-power-strike",
            name = "Power Strike",
            cardType = CardType.ATTACK,
            energyCost = 3,
            damage = 15,
            weight = 20
        ),
        DraftCard(
            id = "card-bash",
            name = "Bash",
            cardType = CardType.ATTACK,
            energyCost = 1,
            damage = 8,
            weight = 35
        ),
        DraftCard(
            id = "card-defend",
            name = "Defend",
            cardType = CardType.SKILL,
            energyCost = 0,
            block = 5,
            weight = 40
        ),
        DraftCard(
            id = "card-iron-wall",
            name = "Iron Wall",
            cardType = CardType.SKILL,
            energyCost = 1,
            block = 8,
            weight = 25
        ),
        DraftCard(
            id = "card-cleave",
            name = "Cleave",
            cardType = CardType.ATTACK,
            energyCost = 1,
            damage = 5,
            weight = 40
        )
    )

    val eliteRelics: List<String> = listOf(
        "relic-iron-emblem",
        "relic-fanged-idol",
        "relic-ember-charm"
    )

    fun playerActionDefinition(deck: List<DraftCard>): ActionRuntimeDefinition {
        // Note: This function is deprecated as cards now define complete actions
        // Keeping it for compatibility with the engine's expectation of action definitions
        return ActionRuntimeDefinition(
            actionId = "action-primary-1",
            actionType = ActionType.PRIMARY,
            energyCost = 1,
            baseDamage = 6
        )
    }
}

// ========== Interactive Combat Models ==========

/**
 * Represents an active combat session with turn-by-turn player control.
 * Contains the current battle state and context needed for interactive decision making.
 */
data class CombatSession(
    val runSession: RunSession,
    val battleState: com.projectchimera.engine.core.GameState,
    val turnCount: Int = 0,
    val eventLog: List<String> = emptyList(),
    val accumulatedActions: List<com.projectchimera.engine.core.PlayerActionCommand> = emptyList(),
    val drawPile: List<DraftCard> = emptyList(),
    val hand: List<DraftCard> = emptyList(),
    val discardPile: List<DraftCard> = emptyList(),
    val playerArmor: Int = 0
) {
    val isComplete: Boolean
        get() = battleState.phase == com.projectchimera.engine.core.TurnPhase.BATTLE_END
    
    val isPlayerTurn: Boolean
        get() = battleState.phase == com.projectchimera.engine.core.TurnPhase.PLAYER_ACTION
    
    val playerWon: Boolean
        get() = isComplete && battleState.player.isAlive && battleState.enemies.none { it.isAlive }
}

/**
 * Represents a player action that can be taken during combat.
 */
data class AvailableAction(
    val actionId: String,
    val name: String,
    val actionType: ActionType,
    val energyCost: Int,
    val damage: Int,
    val isAffordable: Boolean,
    val requiresTarget: Boolean
)

/**
 * Represents a valid target for an action.
 */
data class CombatTarget(
    val id: String,
    val name: String,
    val health: Int,
    val maxHealth: Int,
    val isAlive: Boolean
)

/**
 * Player's command to execute an action in combat.
 */
data class CombatCommand(
    val actionId: String,
    val targetId: String?
)

/**
 * Result of executing a player action or advancing combat state.
 */
sealed class CombatStepResult {
    data class ActionExecuted(
        val session: CombatSession,
        val eventsEmitted: List<String>
    ) : CombatStepResult()
    
    data class TurnAdvanced(
        val session: CombatSession,
        val eventsEmitted: List<String>
    ) : CombatStepResult()
    
    data class BattleComplete(
        val session: CombatSession,
        val victory: Boolean,
        val updatedRunSession: RunSession
    ) : CombatStepResult()
    
    data class InvalidAction(
        val message: String
    ) : CombatStepResult()
}
