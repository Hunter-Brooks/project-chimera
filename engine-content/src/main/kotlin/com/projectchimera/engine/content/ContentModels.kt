package com.projectchimera.engine.content

data class Keyword(
    val value: String
)

data class RuleRef(
    val ruleId: String
)

data class CardDefinition(
    val id: String,
    val name: String,
    val keywords: Set<Keyword> = emptySet(),
    val ruleRefs: List<RuleRef> = emptyList()
)

data class AbilityDefinition(
    val id: String,
    val name: String,
    val keywords: Set<Keyword> = emptySet(),
    val ruleRefs: List<RuleRef> = emptyList()
)

data class SpeciesDefinition(
    val id: String,
    val name: String,
    val keywords: Set<Keyword> = emptySet(),
    val ruleRefs: List<RuleRef> = emptyList()
)

data class ClassDefinition(
    val id: String,
    val name: String,
    val keywords: Set<Keyword> = emptySet(),
    val ruleRefs: List<RuleRef> = emptyList()
)

data class RelicDefinition(
    val id: String,
    val name: String,
    val ruleRefs: List<RuleRef> = emptyList()
)

data class StatusDefinition(
    val id: String,
    val name: String,
    val duration: Int,
    val stackBehavior: String,
    val keywords: Set<Keyword> = emptySet(),
    val ruleRefs: List<RuleRef> = emptyList()
)
