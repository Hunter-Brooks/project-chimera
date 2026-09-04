package com.projectchimera.engine.content

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory

data class Keyword(
    val value: String
) {
    val normalized: String = value.trim().lowercase()
}

data class StatusRuleDefinition(
    val triggerEvent: String,
    val requiredKeyword: Keyword? = null,
    val effectType: String,
    val amount: Int = 0
)

data class RuleRef(
    val ruleId: String
)

interface ContentDefinition {
    val id: String
    val name: String
    val description: String
    val keywords: Set<Keyword>
    val ruleRefs: List<RuleRef>
    val tags: Set<String>
}

data class CardDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    override val keywords: Set<Keyword> = emptySet(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class AbilityDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    val energyCost: Int = 0,
    val cooldown: Int = 0,
    val targetType: String = "single-enemy",
    override val keywords: Set<Keyword> = emptySet(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class SpeciesDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    val baseHealth: Int = 10,
    val baseArmor: Int = 0,
    val baseShield: Int = 0,
    override val keywords: Set<Keyword> = emptySet(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class ClassDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    val startingAbilityIds: List<String> = emptyList(),
    val passiveStatusIds: List<String> = emptyList(),
    val healthModifier: Int = 0,
    override val keywords: Set<Keyword> = emptySet(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class RelicDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    override val keywords: Set<Keyword> = emptySet(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class StatusDefinition(
    override val id: String,
    override val name: String,
    override val description: String = "",
    val duration: Int,
    val stackBehavior: String,
    val maxStacks: Int = 1,
    override val keywords: Set<Keyword> = emptySet(),
    val rules: List<StatusRuleDefinition> = emptyList(),
    override val ruleRefs: List<RuleRef> = emptyList(),
    override val tags: Set<String> = emptySet()
) : ContentDefinition

data class ContentBundle(
    val cards: List<CardDefinition> = emptyList(),
    val abilities: List<AbilityDefinition> = emptyList(),
    val species: List<SpeciesDefinition> = emptyList(),
    val classes: List<ClassDefinition> = emptyList(),
    val relics: List<RelicDefinition> = emptyList(),
    val statuses: List<StatusDefinition> = emptyList()
) {
    fun validate(): ContentBundle {
        val allIds = listOf(cards.map { it.id }, abilities.map { it.id }, species.map { it.id }, classes.map { it.id }, relics.map { it.id }, statuses.map { it.id })

        val blankIds = allIds.flatten().filter { it.isBlank() }
        require(blankIds.isEmpty()) { "Content ids must not be blank" }

        val duplicateIds = listOf(cards.map { it.id }, abilities.map { it.id }, species.map { it.id }, classes.map { it.id }, relics.map { it.id }, statuses.map { it.id })
            .flatMap { ids -> ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys }

        require(duplicateIds.isEmpty()) { "Duplicate content ids found: ${duplicateIds.joinToString()}" }

        val abilityIds = abilities.map { it.id }.toSet()
        val statusIds = statuses.map { it.id }.toSet()
        classes.forEach { clazz ->
            val missing = clazz.startingAbilityIds.filterNot { it in abilityIds }
            require(missing.isEmpty()) { "Class ${clazz.id} references missing abilities: ${missing.joinToString()}" }

            val missingPassives = clazz.passiveStatusIds.filterNot { it in statusIds }
            require(missingPassives.isEmpty()) {
                "Class ${clazz.id} references missing passive statuses: ${missingPassives.joinToString()}"
            }
        }

        statuses.forEach { status ->
            require(status.duration > 0) { "Status ${status.id} must have duration > 0" }
            require(status.maxStacks > 0) { "Status ${status.id} must have maxStacks > 0" }

            val behavior = status.stackBehavior.trim().lowercase()
            require(behavior in setOf("refresh", "stack", "replace")) {
                "Status ${status.id} has invalid stackBehavior: ${status.stackBehavior}"
            }

            status.rules.forEach { rule ->
                require(rule.triggerEvent.isNotBlank()) {
                    "Status ${status.id} has rule with blank triggerEvent"
                }
                require(rule.effectType.isNotBlank()) {
                    "Status ${status.id} has rule with blank effectType"
                }
                require(rule.requiredKeyword?.normalized?.isNotBlank() ?: true) {
                    "Status ${status.id} has rule with blank requiredKeyword"
                }
            }
        }

        return this
    }
}

class KeywordIndex private constructor(
    private val byKeyword: Map<String, Set<String>>
) {
    fun contentIdsFor(keyword: String): Set<String> = byKeyword[keyword.trim().lowercase()].orEmpty()

    companion object {
        fun from(bundle: ContentBundle): KeywordIndex {
            val mapping = mutableMapOf<String, MutableSet<String>>()

            fun add(id: String, keywords: Set<Keyword>) {
                keywords.forEach { kw ->
                    mapping.getOrPut(kw.normalized) { mutableSetOf() }.add(id)
                }
            }

            bundle.cards.forEach { add(it.id, it.keywords) }
            bundle.abilities.forEach { add(it.id, it.keywords) }
            bundle.species.forEach { add(it.id, it.keywords) }
            bundle.classes.forEach { add(it.id, it.keywords) }
            bundle.relics.forEach { add(it.id, it.keywords) }
            bundle.statuses.forEach { add(it.id, it.keywords) }

            return KeywordIndex(mapping.mapValues { it.value.toSet() })
        }
    }
}

data class AppliedStatus(
    val statusId: String,
    val remainingDuration: Int,
    val stacks: Int
)

data class LifecycleContext(
    val eventName: String,
    val ownerId: String,
    val ownerKeywords: Set<Keyword> = emptySet()
)

data class LifecycleTickResult(
    val nextStatuses: List<AppliedStatus>,
    val emittedEffects: List<String>
)

class StatusLifecycleEngine(
    private val statusById: Map<String, StatusDefinition>
) {
    fun applyStatus(
        statuses: List<AppliedStatus>,
        statusId: String
    ): List<AppliedStatus> {
        val definition = requireNotNull(statusById[statusId]) { "Unknown status: $statusId" }
        val existing = statuses.firstOrNull { it.statusId == statusId }
        if (existing == null) {
            return statuses + AppliedStatus(statusId, definition.duration, 1)
        }

        val next = when (definition.stackBehavior.trim().lowercase()) {
            "refresh" -> existing.copy(remainingDuration = definition.duration)
            "stack" -> existing.copy(
                remainingDuration = definition.duration,
                stacks = (existing.stacks + 1).coerceAtMost(definition.maxStacks.coerceAtLeast(1))
            )
            "replace" -> AppliedStatus(statusId, definition.duration, 1)
            else -> existing
        }

        return statuses.map { if (it.statusId == statusId) next else it }
    }

    fun tick(
        statuses: List<AppliedStatus>,
        context: LifecycleContext
    ): LifecycleTickResult {
        val emitted = mutableListOf<String>()
        val nextStatuses = mutableListOf<AppliedStatus>()

        statuses.forEach { applied ->
            val definition = statusById[applied.statusId] ?: return@forEach
            definition.rules
                .filter { it.triggerEvent == context.eventName }
                .filter { rule -> rule.requiredKeyword == null || context.ownerKeywords.any { it.normalized == rule.requiredKeyword.normalized } }
                .forEach { rule ->
                    emitted += "${rule.effectType}:${rule.amount}:status=${definition.id}:owner=${context.ownerId}:stacks=${applied.stacks}"
                }

            val decayed = applied.copy(remainingDuration = applied.remainingDuration - 1)
            if (decayed.remainingDuration > 0) {
                nextStatuses += decayed
            }
        }

        return LifecycleTickResult(nextStatuses = nextStatuses, emittedEffects = emitted)
    }
}

data class CharacterComposition(
    val id: String,
    val speciesId: String,
    val classId: String,
    val health: Int,
    val armor: Int,
    val shield: Int,
    val abilityIds: List<String>,
    val passiveStatusIds: List<String>,
    val keywords: Set<Keyword>
)

typealias EnemyComposition = CharacterComposition

class CharacterFactory(
    private val bundle: ContentBundle
) {
    fun create(id: String, speciesId: String, classId: String): CharacterComposition {
        val species = requireNotNull(bundle.species.firstOrNull { it.id == speciesId }) { "Unknown species: $speciesId" }
        val clazz = requireNotNull(bundle.classes.firstOrNull { it.id == classId }) { "Unknown class: $classId" }

        return CharacterComposition(
            id = id,
            speciesId = species.id,
            classId = clazz.id,
            health = (species.baseHealth + clazz.healthModifier).coerceAtLeast(1),
            armor = species.baseArmor,
            shield = species.baseShield,
            abilityIds = clazz.startingAbilityIds,
            passiveStatusIds = clazz.passiveStatusIds,
            keywords = species.keywords + clazz.keywords
        )
    }

    fun createEnemy(id: String, speciesId: String, classId: String): CharacterComposition =
        create(id = id, speciesId = speciesId, classId = classId)

    fun createPlayer(id: String, speciesId: String, classId: String): CharacterComposition =
        create(id = id, speciesId = speciesId, classId = classId)
}

@Deprecated("Use CharacterFactory instead")
class EnemyComposer(
    private val bundle: ContentBundle
) {
    private val factory = CharacterFactory(bundle)

    fun compose(id: String, speciesId: String, classId: String): EnemyComposition {
        return factory.createEnemy(id = id, speciesId = speciesId, classId = classId)
    }
}

object ContentLoader {
    private val jsonMapper = jacksonObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    private val yamlMapper = ObjectMapper(YAMLFactory())
        .registerKotlinModule()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    fun fromKotlin(bundle: ContentBundle): ContentBundle = bundle.validate()

    fun fromJson(json: String): ContentBundle {
        val dto = jsonMapper.readValue<ContentBundleDto>(json)
        return dto.toDomain().validate()
    }

    fun fromYaml(yaml: String): ContentBundle {
        val dto = yamlMapper.readValue<ContentBundleDto>(yaml)
        return dto.toDomain().validate()
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ContentBundleDto(
    val cards: List<CardDto> = emptyList(),
    val abilities: List<AbilityDto> = emptyList(),
    val species: List<SpeciesDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val relics: List<RelicDto> = emptyList(),
    val statuses: List<StatusDto> = emptyList()
) {
    fun toDomain(): ContentBundle {
        return ContentBundle(
            cards = cards.map { it.toDomain() },
            abilities = abilities.map { it.toDomain() },
            species = species.map { it.toDomain() },
            classes = classes.map { it.toDomain() },
            relics = relics.map { it.toDomain() },
            statuses = statuses.map { it.toDomain() }
        )
    }
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class CardDto(
    val id: String,
    val name: String,
    val description: String = "",
    val keywords: List<String> = emptyList(),
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): CardDefinition = CardDefinition(
        id = id,
        name = name,
        description = description,
        keywords = keywords.map(::Keyword).toSet(),
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class AbilityDto(
    val id: String,
    val name: String,
    val description: String = "",
    val energyCost: Int = 0,
    val cooldown: Int = 0,
    val targetType: String = "single-enemy",
    val keywords: List<String> = emptyList(),
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): AbilityDefinition = AbilityDefinition(
        id = id,
        name = name,
        description = description,
        energyCost = energyCost,
        cooldown = cooldown,
        targetType = targetType,
        keywords = keywords.map(::Keyword).toSet(),
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class SpeciesDto(
    val id: String,
    val name: String,
    val description: String = "",
    val baseHealth: Int = 10,
    val baseArmor: Int = 0,
    val baseShield: Int = 0,
    val keywords: List<String> = emptyList(),
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): SpeciesDefinition = SpeciesDefinition(
        id = id,
        name = name,
        description = description,
        baseHealth = baseHealth,
        baseArmor = baseArmor,
        baseShield = baseShield,
        keywords = keywords.map(::Keyword).toSet(),
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class ClassDto(
    val id: String,
    val name: String,
    val description: String = "",
    val startingAbilityIds: List<String> = emptyList(),
    val passiveStatusIds: List<String> = emptyList(),
    val healthModifier: Int = 0,
    val keywords: List<String> = emptyList(),
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): ClassDefinition = ClassDefinition(
        id = id,
        name = name,
        description = description,
        startingAbilityIds = startingAbilityIds,
        passiveStatusIds = passiveStatusIds,
        healthModifier = healthModifier,
        keywords = keywords.map(::Keyword).toSet(),
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class RelicDto(
    val id: String,
    val name: String,
    val keywords: List<String> = emptyList(),
    val description: String = "",
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): RelicDefinition = RelicDefinition(
        id = id,
        name = name,
        description = description,
        keywords = keywords.map(::Keyword).toSet(),
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class StatusRuleDto(
    val triggerEvent: String,
    val requiredKeyword: String? = null,
    val effectType: String,
    val amount: Int = 0
) {
    fun toDomain(): StatusRuleDefinition = StatusRuleDefinition(
        triggerEvent = triggerEvent,
        requiredKeyword = requiredKeyword?.let(::Keyword),
        effectType = effectType,
        amount = amount
    )
}

@JsonIgnoreProperties(ignoreUnknown = true)
private data class StatusDto(
    val id: String,
    val name: String,
    val description: String = "",
    val duration: Int,
    val stackBehavior: String,
    val maxStacks: Int = 1,
    val keywords: List<String> = emptyList(),
    val rules: List<StatusRuleDto> = emptyList(),
    val ruleRefs: List<String> = emptyList(),
    val tags: List<String> = emptyList()
) {
    fun toDomain(): StatusDefinition = StatusDefinition(
        id = id,
        name = name,
        description = description,
        duration = duration,
        stackBehavior = stackBehavior,
        maxStacks = maxStacks,
        keywords = keywords.map(::Keyword).toSet(),
        rules = rules.map { it.toDomain() },
        ruleRefs = ruleRefs.map(::RuleRef),
        tags = tags.toSet()
    )
}
