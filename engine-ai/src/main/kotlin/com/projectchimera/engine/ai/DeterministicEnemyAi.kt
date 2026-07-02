package com.projectchimera.engine.ai

import com.projectchimera.engine.core.DeterministicRng

fun interface EnemyActionSelector {
    fun selectAction(availableActions: List<String>, rng: DeterministicRng): Pair<String, DeterministicRng>
}

data class EnemyActionOption(
    val id: String,
    val expectedDamage: Int,
    val executionPriority: Int = 0
)

fun interface HeuristicEnemyActionSelector {
    fun selectAction(options: List<EnemyActionOption>, rng: DeterministicRng): Pair<EnemyActionOption, DeterministicRng>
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

class DeterministicHeuristicEnemyAi : HeuristicEnemyActionSelector {
    override fun selectAction(
        options: List<EnemyActionOption>,
        rng: DeterministicRng
    ): Pair<EnemyActionOption, DeterministicRng> {
        require(options.isNotEmpty()) { "options cannot be empty" }

        val maxScore = options.maxOf { (it.expectedDamage * 10) + it.executionPriority }
        val topCandidates = options.filter { ((it.expectedDamage * 10) + it.executionPriority) == maxScore }
            .sortedBy { it.id }

        val (index, nextRng) = rng.nextDeterministicInt(topCandidates.size)
        return topCandidates[index] to nextRng
    }
}
