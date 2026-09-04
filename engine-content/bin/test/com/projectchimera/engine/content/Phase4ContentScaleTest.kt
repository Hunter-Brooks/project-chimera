package com.projectchimera.engine.content

import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Phase4ContentScaleTest {

    @Test
    fun `loads synthetic large content dataset from json`() {
        val cardCount = 1_200
        val abilityCount = 600
        val statusCount = 300

        val json = syntheticJson(cardCount = cardCount, abilityCount = abilityCount, statusCount = statusCount)
        lateinit var loaded: ContentBundle

        val elapsedMs = measureTimeMillis {
            loaded = ContentLoader.fromJson(json)
        }

        assertEquals(cardCount, loaded.cards.size)
        assertEquals(abilityCount, loaded.abilities.size)
        assertEquals(statusCount, loaded.statuses.size)
        assertTrue(elapsedMs < 20_000, "Large dataset load took too long: ${elapsedMs}ms")
    }

    @Test
    fun `loads medium large content dataset from yaml`() {
        val cardCount = 400
        val abilityCount = 250
        val statusCount = 120

        val yaml = syntheticYaml(cardCount = cardCount, abilityCount = abilityCount, statusCount = statusCount)
        lateinit var loaded: ContentBundle

        val elapsedMs = measureTimeMillis {
            loaded = ContentLoader.fromYaml(yaml)
        }

        assertEquals(cardCount, loaded.cards.size)
        assertEquals(abilityCount, loaded.abilities.size)
        assertEquals(statusCount, loaded.statuses.size)
        assertTrue(elapsedMs < 20_000, "Medium YAML dataset load took too long: ${elapsedMs}ms")
    }

    private fun syntheticJson(cardCount: Int, abilityCount: Int, statusCount: Int): String {
        val cards = (1..cardCount).joinToString(",") { idx ->
            """{"id":"card-$idx","name":"Card $idx","keywords":["keyword-${idx % 12}"]}"""
        }
        val abilities = (1..abilityCount).joinToString(",") { idx ->
            """{"id":"ability-$idx","name":"Ability $idx","energyCost":${idx % 3},"targetType":"single-enemy","keywords":["keyword-${idx % 12}"]}"""
        }
        val species = """[{"id":"species-load","name":"Load Species","baseHealth":40}]"""
        val classes = """[{"id":"class-load","name":"Load Class","startingAbilityIds":[${(1..abilityCount).joinToString(",") { "\"ability-$it\"" }}]}]"""
        val statuses = (1..statusCount).joinToString(",") { idx ->
            """{"id":"status-$idx","name":"Status $idx","duration":2,"stackBehavior":"stack","maxStacks":5,"keywords":["keyword-${idx % 12}"],"rules":[{"triggerEvent":"TurnStarted","effectType":"damage","amount":1}]}"""
        }

        return """
        {
          "cards": [$cards],
          "abilities": [$abilities],
          "species": $species,
          "classes": $classes,
          "statuses": [$statuses]
        }
        """.trimIndent()
    }

    private fun syntheticYaml(cardCount: Int, abilityCount: Int, statusCount: Int): String {
        val builder = StringBuilder()
        builder.appendLine("cards:")
        for (idx in 1..cardCount) {
            builder.appendLine("  - id: card-$idx")
            builder.appendLine("    name: Card $idx")
            builder.appendLine("    keywords: [keyword-${idx % 10}]")
        }

        builder.appendLine("abilities:")
        for (idx in 1..abilityCount) {
            builder.appendLine("  - id: ability-$idx")
            builder.appendLine("    name: Ability $idx")
            builder.appendLine("    energyCost: ${idx % 3}")
            builder.appendLine("    targetType: single-enemy")
            builder.appendLine("    keywords: [keyword-${idx % 10}]")
        }

        builder.appendLine("species:")
        builder.appendLine("  - id: species-yaml")
        builder.appendLine("    name: YAML Species")
        builder.appendLine("    baseHealth: 32")

        builder.appendLine("classes:")
        builder.appendLine("  - id: class-yaml")
        builder.appendLine("    name: YAML Class")
        builder.appendLine("    startingAbilityIds:")
        builder.appendLine("      - ability-1")
        builder.appendLine("      - ability-2")

        builder.appendLine("statuses:")
        for (idx in 1..statusCount) {
            builder.appendLine("  - id: status-$idx")
            builder.appendLine("    name: Status $idx")
            builder.appendLine("    duration: 2")
            builder.appendLine("    stackBehavior: refresh")
            builder.appendLine("    keywords: [keyword-${idx % 10}]")
            builder.appendLine("    rules:")
            builder.appendLine("      - triggerEvent: TurnStarted")
            builder.appendLine("        effectType: damage")
            builder.appendLine("        amount: 1")
        }

        return builder.toString().trimEnd()
    }
}
