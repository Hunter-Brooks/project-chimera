package com.projectchimera.engine.core

import com.projectchimera.engine.effects.EffectContext
import com.projectchimera.engine.events.Event
import com.projectchimera.engine.events.EventMetadata
import com.projectchimera.engine.rules.Rule
import com.projectchimera.engine.rules.RuleRegistry

data class PipelineResult<S>(
    val finalState: S,
    val processedEvents: List<Event>
)

class PipelineCycleLimitExceededException(
    maxEventsProcessed: Int
) : IllegalStateException(
    "Pipeline aborted after processing $maxEventsProcessed events; possible non-terminating event/effect cycle detected"
)

class EventPipeline<S>(
    private val ruleRegistry: RuleRegistry<S>,
    private val maxEventsProcessed: Int = 10_000
) {
    constructor(
        rules: List<Rule<S>>,
        maxEventsProcessed: Int = 10_000
    ) : this(RuleRegistry(rules), maxEventsProcessed)

    fun process(initialState: S, initialEvents: List<Event>): PipelineResult<S> {
        val queue = ArrayDeque(initialEvents)
        val processedEvents = mutableListOf<Event>()
        var state = initialState
        var sequence = initialEvents.maxOfOrNull { event -> event.metadata.sequence } ?: 0L

        while (queue.isNotEmpty()) {
            if (processedEvents.size >= maxEventsProcessed) {
                throw PipelineCycleLimitExceededException(maxEventsProcessed)
            }

            val currentEvent = queue.removeFirst()
            processedEvents += currentEvent

            val effects = ruleRegistry
                .matchingRules(state, currentEvent)
                .asSequence()
                .flatMap { rule -> rule.effectFactories.asSequence() }
                .flatMap { factory -> factory.create(state, currentEvent).asSequence() }
                .sortedBy { effect -> effect.priority.order }
                .toList()

            for (effect in effects) {
                val context = EffectContext { source, target ->
                    sequence += 1
                    EventMetadata(
                        id = "evt-$sequence",
                        sequence = sequence,
                        source = source,
                        target = target
                    )
                }
                val result = effect.apply(state, currentEvent, context)
                state = result.state
                queue.addAll(result.emittedEvents)
            }
        }

        return PipelineResult(finalState = state, processedEvents = processedEvents)
    }
}
