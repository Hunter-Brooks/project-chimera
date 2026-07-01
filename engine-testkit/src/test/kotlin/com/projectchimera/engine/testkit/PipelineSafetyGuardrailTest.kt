package com.projectchimera.engine.testkit

import com.projectchimera.engine.core.CombatantState
import com.projectchimera.engine.core.DeterministicRng
import com.projectchimera.engine.core.EventPipeline
import com.projectchimera.engine.core.GameState
import com.projectchimera.engine.core.PipelineCycleLimitExceededException
import com.projectchimera.engine.core.TurnPhase
import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.effects.EffectContext
import com.projectchimera.engine.effects.EffectPriority
import com.projectchimera.engine.effects.EffectResult
import com.projectchimera.engine.events.Event
import com.projectchimera.engine.events.TurnStarted
import com.projectchimera.engine.rules.Condition
import com.projectchimera.engine.rules.EffectFactory
import com.projectchimera.engine.rules.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PipelineSafetyGuardrailTest {

    @Test
    fun `pipeline aborts on non-terminating event chain`() {
        val initialState = baselineState()

        val loopRule = Rule<GameState>(
            name = "looping-rule",
            trigger = TurnStarted::class,
            conditions = listOf(Condition<GameState> { _, _ -> true }),
            effectFactories = listOf(
                EffectFactory<GameState> { _, _ ->
                    listOf<Effect<GameState>>(EmitTurnStartedEffect())
                }
            )
        )

        val pipeline = EventPipeline(
            rules = listOf(loopRule),
            maxEventsProcessed = 25
        )

        assertFailsWith<PipelineCycleLimitExceededException> {
            pipeline.process(initialState, listOf(TurnStarted(turnNumber = 1)))
        }
    }

    @Test
    fun `conditions and effect factories cannot mutate state without effects`() {
        val initialState = baselineState().copy(energy = 3)
        var conditionVisited = 0
        var factoryVisited = 0

        val noMutationRule = Rule<GameState>(
            name = "guardrail-no-outside-mutation",
            trigger = TurnStarted::class,
            conditions = listOf(
                Condition<GameState> { state, _ ->
                    conditionVisited += 1
                    state.copy(energy = 999)
                    true
                }
            ),
            effectFactories = listOf(
                EffectFactory<GameState> { state, _ ->
                    factoryVisited += 1
                    state.copy(energy = 777)
                    emptyList()
                }
            )
        )

        val result = EventPipeline(rules = listOf(noMutationRule)).process(
            initialState,
            listOf(TurnStarted(turnNumber = 1))
        )

        assertEquals(1, conditionVisited)
        assertEquals(1, factoryVisited)
        assertEquals(3, result.finalState.energy)
    }

    private fun baselineState(): GameState {
        return GameState(
            battleId = "battle-safety",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = listOf(CombatantState(id = "enemy", health = 12, maxHealth = 12)),
            phase = TurnPhase.TURN_START,
            rng = DeterministicRng(seed = 7)
        )
    }

    private class EmitTurnStartedEffect : Effect<GameState> {
        override val priority: EffectPriority = EffectPriority.CLEANUP

        override fun apply(
            state: GameState,
            triggeringEvent: Event,
            context: EffectContext
        ): EffectResult<GameState> {
            return EffectResult(
                state = state,
                emittedEvents = listOf(
                    TurnStarted(
                        turnNumber = state.turnNumber,
                        metadata = context.nextMetadata(source = "loop", target = state.player.id)
                    )
                )
            )
        }
    }
}
