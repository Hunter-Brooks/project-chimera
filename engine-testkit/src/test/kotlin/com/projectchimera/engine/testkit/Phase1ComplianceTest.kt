package com.projectchimera.engine.testkit

import com.projectchimera.engine.core.CombatantState
import com.projectchimera.engine.core.DeterministicRng
import com.projectchimera.engine.core.GameState
import com.projectchimera.engine.core.RandomProvider
import com.projectchimera.engine.core.TurnPhase
import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.events.TurnStarted
import com.projectchimera.engine.rules.Condition
import com.projectchimera.engine.rules.EffectFactory
import com.projectchimera.engine.rules.Rule
import com.projectchimera.engine.rules.RuleRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Phase1ComplianceTest {

    @Test
    fun `rule registry returns only matching subscribers`() {
        val state = baselineState()
        val turnRule = Rule<GameState>(
            name = "turn-rule",
            trigger = TurnStarted::class,
            conditions = listOf(Condition<GameState> { _, _ -> true }),
            effectFactories = listOf(EffectFactory<GameState> { _, _ -> emptyList<Effect<GameState>>() })
        )
        val conditionalRule = Rule<GameState>(
            name = "conditional-rule",
            trigger = TurnStarted::class,
            conditions = listOf(Condition<GameState> { s, _ -> s.energy > 0 }),
            effectFactories = listOf(EffectFactory<GameState> { _, _ -> emptyList<Effect<GameState>>() })
        )

        val registry = RuleRegistry<GameState>()
            .register(turnRule)
            .register(conditionalRule)

        val matches = registry.matchingRules(state.copy(energy = 0), TurnStarted(turnNumber = 1))

        assertEquals(1, matches.size)
        assertEquals("turn-rule", matches.first().name)
    }

    @Test
    fun `seeded random provider is deterministic and injectable`() {
        val providerA: RandomProvider = DeterministicRng(seed = 1234)
        val providerB: RandomProvider = DeterministicRng(seed = 1234)

        val sequenceA = mutableListOf<Int>()
        val sequenceB = mutableListOf<Int>()

        var nextA = providerA
        var nextB = providerB
        repeat(20) {
            val (valueA, updatedA) = nextA.nextInt(50)
            val (valueB, updatedB) = nextB.nextInt(50)
            sequenceA += valueA
            sequenceB += valueB
            nextA = updatedA
            nextB = updatedB
        }

        assertEquals(sequenceA, sequenceB)
        assertTrue(sequenceA.all { it in 0 until 50 })
    }

    private fun baselineState(): GameState {
        return GameState(
            battleId = "phase1",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = emptyList(),
            phase = TurnPhase.TURN_START,
            rng = DeterministicRng(seed = 1234)
        )
    }
}
