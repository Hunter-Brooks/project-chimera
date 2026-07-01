package com.projectchimera.engine.effects

import com.projectchimera.engine.events.Event
import com.projectchimera.engine.events.EventMetadata

data class EffectResult<S>(
    val state: S,
    val emittedEvents: List<Event> = emptyList()
)

fun interface EffectContext {
    fun nextMetadata(source: String?, target: String?): EventMetadata
}

interface Effect<S> {
    val priority: EffectPriority

    fun apply(
        state: S,
        triggeringEvent: Event,
        context: EffectContext
    ): EffectResult<S>
}
