package com.projectchimera.engine.rules

import com.projectchimera.engine.events.Event

data class RuleRegistry<S>(
    private val rules: List<Rule<S>> = emptyList()
) {
    fun all(): List<Rule<S>> = rules

    fun register(rule: Rule<S>): RuleRegistry<S> = copy(rules = rules + rule)

    fun registerAll(newRules: Collection<Rule<S>>): RuleRegistry<S> = copy(rules = rules + newRules)

    fun matchingRules(state: S, event: Event): List<Rule<S>> {
        return rules.filter { rule -> rule.matches(state, event) }
    }
}
