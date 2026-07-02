package com.projectchimera.engine.testkit

import com.projectchimera.engine.core.CombatantState
import com.projectchimera.engine.core.DeterministicRng
import com.projectchimera.engine.core.EventPipeline
import com.projectchimera.engine.core.GameState
import com.projectchimera.engine.core.TurnPhase
import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.effects.EffectContext
import com.projectchimera.engine.effects.EffectPriority
import com.projectchimera.engine.effects.EffectResult
import com.projectchimera.engine.events.EnergyRestored
import com.projectchimera.engine.events.Event
import com.projectchimera.engine.events.TurnStarted
import com.projectchimera.engine.rules.Condition
import com.projectchimera.engine.rules.EffectFactory
import com.projectchimera.engine.rules.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class PipelineDeterminismTest {

    @Test
    fun `same state and seed produce identical output over repeated runs`() {
        val initialState = GameState(
            battleId = "battle-1",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = listOf(CombatantState(id = "enemy-1", health = 10, maxHealth = 10)),
            turnNumber = 1,
            phase = TurnPhase.TURN_START,
            energy = 0,
            rng = DeterministicRng(seed = 42)
        )

        val rule = Rule<GameState>(
            name = "restore-energy-on-turn-start",
            trigger = TurnStarted::class,
            conditions = listOf(Condition<GameState> { _, _ -> true }),
            effectFactories = listOf(
                EffectFactory<GameState> { _, _ ->
                    listOf<Effect<GameState>>(RestoreEnergyEffect())
                }
            )
        )

        val harness = DeterminismHarness {
            EventPipeline(listOf(rule))
        }

        val initialEvents = listOf(TurnStarted(turnNumber = 1))
        val results = harness.runRepeated(initialState, initialEvents, iterations = 100)
        harness.assertDeterministic(results)

        assertEquals(1, results.first().finalState.energy)
        assertEquals(2, results.first().processedEvents.size)
    }

    @Test
    fun `effects execute in declared priority order`() {
        val initialState = GameState(
            battleId = "battle-2",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = emptyList(),
            phase = TurnPhase.TURN_START,
            rng = DeterministicRng(seed = 99)
        )

        val rule = Rule<GameState>(
            name = "priority-order-check",
            trigger = TurnStarted::class,
            effectFactories = listOf(
                EffectFactory<GameState> { _, _ ->
                    listOf<Effect<GameState>>(LogCleanupEffect(), LogResourceValidationEffect())
                }
            )
        )

        val pipeline = EventPipeline(listOf(rule))
        val result = pipeline.process(initialState, listOf(TurnStarted(turnNumber = 1)))

        assertEquals(
            listOf("resource-validation", "cleanup"),
            result.finalState.combatLog
        )
    }

    private class RestoreEnergyEffect : Effect<GameState> {
        override val priority: EffectPriority = EffectPriority.RESOURCE_VALIDATION

        override fun apply(
            state: GameState,
            triggeringEvent: Event,
            context: EffectContext
        ): EffectResult<GameState> {
            val nextState = state.copy(energy = state.energy + 1)
            val emitted = EnergyRestored(
                amount = 1,
                metadata = context.nextMetadata(source = "engine", target = state.player.id)
            )
            return EffectResult(nextState, emittedEvents = listOf(emitted))
        }
    }

    private class LogResourceValidationEffect : Effect<GameState> {
        override val priority: EffectPriority = EffectPriority.RESOURCE_VALIDATION

        override fun apply(
            state: GameState,
            triggeringEvent: Event,
            context: EffectContext
        ): EffectResult<GameState> {
            return EffectResult(state.withLog("resource-validation"))
        }
    }

    private class LogCleanupEffect : Effect<GameState> {
        override val priority: EffectPriority = EffectPriority.CLEANUP

        override fun apply(
            state: GameState,
            triggeringEvent: Event,
            context: EffectContext
        ): EffectResult<GameState> {
            return EffectResult(state.withLog("cleanup"))
        }
    }
}
