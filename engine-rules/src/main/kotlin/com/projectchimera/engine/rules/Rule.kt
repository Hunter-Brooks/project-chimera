package com.projectchimera.engine.rules

import com.projectchimera.engine.effects.Effect
import com.projectchimera.engine.events.Event
import kotlin.reflect.KClass

fun interface Condition<S> {
    fun matches(state: S, event: Event): Boolean
}

fun interface EffectFactory<S> {
    fun create(state: S, event: Event): List<Effect<S>>
}

data class Rule<S>(
    val name: String,
    val trigger: KClass<out Event>,
    val conditions: List<Condition<S>> = emptyList(),
    val effectFactories: List<EffectFactory<S>>
) {
    fun matches(state: S, event: Event): Boolean {
        return trigger.isInstance(event) && conditions.all { condition ->
            condition.matches(state, event)
        }
    }
}
