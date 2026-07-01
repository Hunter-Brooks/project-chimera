package com.projectchimera.engine.testkit

import com.projectchimera.engine.core.EventPipeline
import com.projectchimera.engine.core.PipelineResult
import com.projectchimera.engine.events.Event

class DeterminismHarness<S>(
    private val pipelineFactory: () -> EventPipeline<S>
) {
    fun runRepeated(
        initialState: S,
        initialEvents: List<Event>,
        iterations: Int
    ): List<PipelineResult<S>> {
        require(iterations > 0) { "iterations must be > 0" }
        return (1..iterations).map {
            pipelineFactory().process(initialState, initialEvents)
        }
    }

    fun assertDeterministic(results: List<PipelineResult<S>>) {
        require(results.isNotEmpty()) { "results cannot be empty" }
        val baselineState = results.first().finalState
        val baselineEvents = results.first().processedEvents

        results.drop(1).forEach { result ->
            check(result.finalState == baselineState) {
                "Final states differ across deterministic runs"
            }
            check(result.processedEvents == baselineEvents) {
                "Processed event logs differ across deterministic runs"
            }
        }
    }
}
