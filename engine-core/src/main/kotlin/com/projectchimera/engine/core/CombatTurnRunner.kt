package com.projectchimera.engine.core

import com.projectchimera.engine.events.BattleStarted
import com.projectchimera.engine.events.TurnStarted

class CombatTurnRunner(
    private val pipeline: EventPipeline<GameState> = EventPipeline(CombatRulebook.defaultRules())
) {
    fun runBattleStart(state: GameState): PipelineResult<GameState> {
        return pipeline.process(
            state,
            listOf(BattleStarted(battleId = state.battleId))
        )
    }

    fun runSingleTurn(state: GameState): PipelineResult<GameState> {
        return pipeline.process(
            state,
            listOf(TurnStarted(turnNumber = state.turnNumber))
        )
    }

    fun runSingleTurn(state: GameState, decision: PlayerTurnDecision): PipelineResult<GameState> {
        val decidedState = state.copy(
            plannedPlayerActions = decision.plannedActions.map { command -> command.actionId },
            plannedTargetsByActionId = decision.plannedActions
                .mapNotNull { command -> command.targetId?.let { targetId -> command.actionId to targetId } }
                .toMap()
        )
        return pipeline.process(
            decidedState,
            listOf(TurnStarted(turnNumber = decidedState.turnNumber))
        )
    }
}
