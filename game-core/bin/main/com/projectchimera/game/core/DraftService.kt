package com.projectchimera.game.core

import com.projectchimera.engine.core.DeterministicRng

class DraftService(
    private val draftPool: List<DraftCard>
) {
    fun generateOptions(
        rng: DeterministicRng,
        optionCount: Int = 3
    ): Pair<List<DraftCard>, DeterministicRng> {
        require(optionCount > 0) { "optionCount must be > 0" }
        if (draftPool.isEmpty()) return emptyList<DraftCard>() to rng

        val remaining = draftPool.toMutableList()
        val chosen = mutableListOf<DraftCard>()
        var nextRng = rng

        repeat(optionCount.coerceAtMost(remaining.size)) {
            val totalWeight = remaining.sumOf { card -> card.weight.coerceAtLeast(1) }
            val (roll, updatedRng) = nextRng.nextDeterministicInt(totalWeight)
            nextRng = updatedRng

            var running = 0
            var selectedIndex = 0
            for (index in remaining.indices) {
                running += remaining[index].weight.coerceAtLeast(1)
                if (roll < running) {
                    selectedIndex = index
                    break
                }
            }

            chosen += remaining.removeAt(selectedIndex)
        }

        return chosen to nextRng
    }
}
