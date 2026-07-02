package com.projectchimera.engine.ai

import com.projectchimera.engine.core.DeterministicRng
import kotlin.test.Test
import kotlin.test.assertEquals

class DeterministicHeuristicEnemyAiTest {

    @Test
    fun `selects highest scoring action deterministically`() {
        val ai = DeterministicHeuristicEnemyAi()
        val options = listOf(
            EnemyActionOption(id = "enemy-jab", expectedDamage = 2, executionPriority = 1),
            EnemyActionOption(id = "enemy-strike", expectedDamage = 4, executionPriority = 0),
            EnemyActionOption(id = "enemy-guard", expectedDamage = 0, executionPriority = 9)
        )

        val (picked, _) = ai.selectAction(options, DeterministicRng(seed = 9))

        assertEquals("enemy-strike", picked.id)
    }

    @Test
    fun `same seed and options produce identical tie-break result`() {
        val ai = DeterministicHeuristicEnemyAi()
        val options = listOf(
            EnemyActionOption(id = "enemy-a", expectedDamage = 3, executionPriority = 1),
            EnemyActionOption(id = "enemy-b", expectedDamage = 3, executionPriority = 1)
        )

        val (pickA, _) = ai.selectAction(options, DeterministicRng(seed = 42))
        val (pickB, _) = ai.selectAction(options, DeterministicRng(seed = 42))

        assertEquals(pickA.id, pickB.id)
    }
}
