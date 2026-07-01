package com.projectchimera.engine.ai

import com.projectchimera.engine.core.DeterministicRng

fun interface EnemyActionSelector {
    fun selectAction(availableActions: List<String>, rng: DeterministicRng): Pair<String, DeterministicRng>
}

class DeterministicEnemyAi : EnemyActionSelector {
    override fun selectAction(
        availableActions: List<String>,
        rng: DeterministicRng
    ): Pair<String, DeterministicRng> {
        require(availableActions.isNotEmpty()) { "availableActions cannot be empty" }
        val (index, nextRng) = rng.nextDeterministicInt(availableActions.size)
        return availableActions[index] to nextRng
    }
}
