package com.projectchimera.engine.core

import com.projectchimera.engine.events.Event
import com.projectchimera.engine.rules.Rule

class TurnProcessor<S>(
    rules: List<Rule<S>>
) {
    private val pipeline = EventPipeline(rules)

    fun run(initialState: S, initialEvents: List<Event>): PipelineResult<S> {
        return pipeline.process(initialState, initialEvents)
    }
}
