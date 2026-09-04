package com.projectchimera.game.core

import java.nio.file.Path

enum class RunFlowScreen {
    MAIN_MENU,
    RUN_STATUS,
    REWARD_DRAFT,
    RUN_COMPLETE
}

data class RunFlowState(
    val screen: RunFlowScreen,
    val session: RunSession?,
    val message: String? = null
)

class RunFlowFacade(
    private val runController: RunController = RunController(),
    private val persistence: RunSessionPersistence = RunSessionPersistence()
) {
    private var session: RunSession? = null
    private var activeCombat: CombatSession? = null

    fun state(message: String? = null): RunFlowState {
        val current = session
        val screen = when {
            current == null -> RunFlowScreen.MAIN_MENU
            current.status != RunStatus.IN_PROGRESS -> RunFlowScreen.RUN_COMPLETE
            current.pendingReward != null -> RunFlowScreen.REWARD_DRAFT
            else -> RunFlowScreen.RUN_STATUS
        }

        return RunFlowState(screen = screen, session = current, message = message)
    }

    fun startNewRun(seed: Long = 42L): RunFlowState {
        session = runController.startRun(seed)
        return state("Started run with seed=$seed")
    }

    fun playEncounter(): RunFlowState {
        val current = requireNotNull(session) { "No active run" }
        require(current.status == RunStatus.IN_PROGRESS) { "Run already complete" }
        require(current.pendingReward == null) { "Draft reward before continuing" }

        val encounter = requireNotNull(current.currentEncounter) { "No encounter remaining" }
        val result = runController.playCurrentEncounter(current)
        session = result.session

        val message = "Played $encounter | won=${result.wonEncounter} | turns=${result.turnsExecuted}"
        return state(message)
    }

    fun chooseDraftByIndex(index: Int): RunFlowState {
        val current = requireNotNull(session) { "No active run" }
        val reward = requireNotNull(current.pendingReward) { "No pending reward" }
        val card = reward.draftOptions.getOrNull(index)
            ?: throw IllegalArgumentException("Invalid draft index '$index'")

        session = runController.chooseDraftCard(current, card.id)
        return state("Drafted '${card.id}'")
    }

    fun chooseDraftByCardId(cardId: String): RunFlowState {
        val current = requireNotNull(session) { "No active run" }
        session = runController.chooseDraftCard(current, cardId)
        return state("Drafted '$cardId'")
    }

    fun save(path: Path): RunFlowState {
        val current = requireNotNull(session) { "No active run" }
        persistence.saveToFile(current, path)
        return state("Saved run to ${path.toAbsolutePath()}")
    }

    fun load(path: Path): RunFlowState {
        session = persistence.loadFromFile(path)
        return state("Loaded run from ${path.toAbsolutePath()}")
    }

    fun clearToMenu(): RunFlowState {
        session = null
        return state("Returned to main menu")
    }
    
    fun updateSession(newSession: RunSession): RunFlowState {
        session = newSession
        return state(null)
    }

    // ========== Interactive combat wrappers ==========

    fun startInteractiveCombatSession(): RunFlowState {
        val current = requireNotNull(session) { "No active run" }
        val combat = runController.startInteractiveCombat(current)
        activeCombat = combat
        return state("Interactive combat started")
    }

    fun getActiveCombat(): CombatSession? = activeCombat

    fun executeCombatAction(actionId: String, targetId: String?): RunFlowState {
        val combat = requireNotNull(activeCombat) { "No active combat" }
        return when (val result = runController.executePlayerAction(combat, CombatCommand(actionId, targetId))) {
            is CombatStepResult.ActionExecuted -> {
                activeCombat = result.session
                state("Action executed: ${result.eventsEmitted.joinToString("; ")}")
            }
            is CombatStepResult.TurnAdvanced -> {
                activeCombat = result.session
                state("Turn advanced: ${result.eventsEmitted.joinToString("; ")}")
            }
            is CombatStepResult.BattleComplete -> {
                // Finalize: update run session and clear active combat
                activeCombat = null
                session = result.updatedRunSession
                state("Battle complete (victory=${result.victory})")
            }
            is CombatStepResult.InvalidAction -> {
                state("Invalid action: ${result.message}")
            }
        }
    }

    fun endPlayerTurnCombat(): RunFlowState {
        val combat = requireNotNull(activeCombat) { "No active combat" }
        return when (val result = runController.endPlayerTurn(combat)) {
            is CombatStepResult.ActionExecuted -> {
                activeCombat = result.session
                state("Action executed: ${result.eventsEmitted.joinToString("; ")}")
            }
            is CombatStepResult.TurnAdvanced -> {
                activeCombat = result.session
                state("Turn advanced: ${result.eventsEmitted.joinToString("; ")}")
            }
            is CombatStepResult.BattleComplete -> {
                activeCombat = null
                session = result.updatedRunSession
                state("Battle complete (victory=${result.victory})")
            }
            is CombatStepResult.InvalidAction -> state("Invalid action: ${result.message}")
        }
    }

    fun autoResolveCombat(): RunFlowState {
        val combat = requireNotNull(activeCombat) { "No active combat" }
        val result = runController.instantVictory(combat)
        // instantVictory returns a BattleComplete result
        activeCombat = null
        session = result.updatedRunSession
        return state("Auto-resolve: instant victory applied")
    }
}
