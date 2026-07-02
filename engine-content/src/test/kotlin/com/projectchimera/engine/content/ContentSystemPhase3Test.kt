package com.projectchimera.engine.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ContentSystemPhase3Test {

    @Test
    fun `content loader reads equivalent bundle from kotlin json and yaml`() {
        val kotlinBundle = ContentLoader.fromKotlin(sampleBundle())
        val jsonBundle = ContentLoader.fromJson(sampleJson())
        val yamlBundle = ContentLoader.fromYaml(sampleYaml())

        assertEquals(kotlinBundle.cards.map { it.id }.toSet(), jsonBundle.cards.map { it.id }.toSet())
        assertEquals(kotlinBundle.cards.map { it.id }.toSet(), yamlBundle.cards.map { it.id }.toSet())
        assertEquals(kotlinBundle.statuses.map { it.id }.toSet(), jsonBundle.statuses.map { it.id }.toSet())
        assertEquals(kotlinBundle.statuses.map { it.id }.toSet(), yamlBundle.statuses.map { it.id }.toSet())
    }

    @Test
    fun `keyword index lets rules target content by tag without bespoke branching`() {
        val bundle = sampleBundle()
        val index = KeywordIndex.from(bundle)

        val fireTagged = index.contentIdsFor("fire")
        val poisonTagged = index.contentIdsFor("poison")

        assertTrue("card-flame-bolt" in fireTagged)
        assertTrue("ability-flame-bolt" in fireTagged)
        assertTrue("status-burn" in fireTagged)
        assertTrue("status-venom" in poisonTagged)
    }

    @Test
    fun `status lifecycle applies stacks triggers and expires deterministically`() {
        val bundle = sampleBundle()
        val engine = StatusLifecycleEngine(bundle.statuses.associateBy { it.id })

        val once = engine.applyStatus(emptyList(), "status-burn")
        val twice = engine.applyStatus(once, "status-burn")

        assertEquals(1, twice.size)
        assertEquals(2, twice.first().stacks)

        val firstTick = engine.tick(
            statuses = twice,
            context = LifecycleContext(
                eventName = "TurnStarted",
                ownerId = "player",
                ownerKeywords = setOf(Keyword("fire"))
            )
        )

        assertEquals(1, firstTick.nextStatuses.size)
        assertEquals(1, firstTick.nextStatuses.first().remainingDuration)
        assertTrue(firstTick.emittedEffects.any { it.startsWith("damage:1") })

        val secondTick = engine.tick(
            statuses = firstTick.nextStatuses,
            context = LifecycleContext(
                eventName = "TurnStarted",
                ownerId = "player",
                ownerKeywords = setOf(Keyword("fire"))
            )
        )

        assertTrue(secondTick.nextStatuses.isEmpty())

    val repeatTick = engine.tick(
      statuses = twice,
      context = LifecycleContext(
        eventName = "TurnStarted",
        ownerId = "player",
        ownerKeywords = setOf(Keyword("fire"))
      )
    )

    assertEquals(firstTick, repeatTick)
    }

    @Test
    fun `enemy composition uses same species and class primitives as player`() {
        val bundle = sampleBundle()
        val enemy = EnemyComposer(bundle).compose(
            id = "enemy-1",
            speciesId = "species-goblin",
            classId = "class-alchemist"
        )

        assertEquals("species-goblin", enemy.speciesId)
        assertEquals("class-alchemist", enemy.classId)
        assertEquals(14, enemy.health)
        assertEquals(listOf("ability-flame-bolt"), enemy.abilityIds)
        assertEquals(listOf("status-burn"), enemy.passiveStatusIds)
        assertTrue(enemy.keywords.any { it.normalized == "fire" })
    }

      @Test
      fun `validation rejects class passive references to missing status`() {
        val invalid = sampleBundle().copy(
          classes = listOf(
            ClassDefinition(
              id = "class-invalid",
              name = "Invalid",
              startingAbilityIds = listOf("ability-flame-bolt"),
              passiveStatusIds = listOf("status-missing")
            )
          )
        )

        assertFailsWith<IllegalArgumentException> {
          ContentLoader.fromKotlin(invalid)
        }
      }

      @Test
      fun `validation rejects unsupported status stack behavior`() {
        val invalid = sampleBundle().copy(
          statuses = listOf(
            StatusDefinition(
              id = "status-weird",
              name = "Weird",
              duration = 1,
              stackBehavior = "multiply"
            )
          )
        )

        assertFailsWith<IllegalArgumentException> {
          ContentLoader.fromKotlin(invalid)
        }
      }

    private fun sampleBundle(): ContentBundle {
        return ContentBundle(
            cards = listOf(
                CardDefinition(
                    id = "card-flame-bolt",
                    name = "Flame Bolt",
                    description = "Deal fire damage.",
                    keywords = setOf(Keyword("fire"))
                )
            ),
            abilities = listOf(
                AbilityDefinition(
                    id = "ability-flame-bolt",
                    name = "Flame Bolt",
                    energyCost = 1,
                    cooldown = 0,
                    targetType = "single-enemy",
                    keywords = setOf(Keyword("fire"))
                )
            ),
            species = listOf(
                SpeciesDefinition(
                    id = "species-goblin",
                    name = "Goblin",
                    baseHealth = 12,
                    baseArmor = 1,
                    keywords = setOf(Keyword("cunning"))
                )
            ),
            classes = listOf(
                ClassDefinition(
                    id = "class-alchemist",
                    name = "Alchemist",
                    startingAbilityIds = listOf("ability-flame-bolt"),
                    passiveStatusIds = listOf("status-burn"),
                    healthModifier = 2,
                    keywords = setOf(Keyword("fire"))
                )
            ),
            relics = listOf(
                RelicDefinition(
                    id = "relic-ember-ring",
                    name = "Ember Ring",
                    keywords = setOf(Keyword("fire"))
                )
            ),
            statuses = listOf(
                StatusDefinition(
                    id = "status-burn",
                    name = "Burn",
                    duration = 2,
                    stackBehavior = "stack",
                    maxStacks = 3,
                    keywords = setOf(Keyword("fire")),
                    rules = listOf(
                        StatusRuleDefinition(
                            triggerEvent = "TurnStarted",
                            requiredKeyword = Keyword("fire"),
                            effectType = "damage",
                            amount = 1
                        )
                    )
                ),
                StatusDefinition(
                    id = "status-venom",
                    name = "Venom",
                    duration = 1,
                    stackBehavior = "refresh",
                    keywords = setOf(Keyword("poison"))
                )
            )
        )
    }

    private fun sampleJson(): String {
        return """
        {
          "cards": [
            {
              "id": "card-flame-bolt",
              "name": "Flame Bolt",
              "description": "Deal fire damage.",
              "keywords": ["fire"]
            }
          ],
          "abilities": [
            {
              "id": "ability-flame-bolt",
              "name": "Flame Bolt",
              "energyCost": 1,
              "targetType": "single-enemy",
              "keywords": ["fire"]
            }
          ],
          "species": [
            {
              "id": "species-goblin",
              "name": "Goblin",
              "baseHealth": 12,
              "baseArmor": 1,
              "keywords": ["cunning"]
            }
          ],
          "classes": [
            {
              "id": "class-alchemist",
              "name": "Alchemist",
              "startingAbilityIds": ["ability-flame-bolt"],
              "passiveStatusIds": ["status-burn"],
              "healthModifier": 2,
              "keywords": ["fire"]
            }
          ],
          "relics": [
            {
              "id": "relic-ember-ring",
              "name": "Ember Ring",
              "keywords": ["fire"]
            }
          ],
          "statuses": [
            {
              "id": "status-burn",
              "name": "Burn",
              "duration": 2,
              "stackBehavior": "stack",
              "maxStacks": 3,
              "keywords": ["fire"],
              "rules": [
                {
                  "triggerEvent": "TurnStarted",
                  "requiredKeyword": "fire",
                  "effectType": "damage",
                  "amount": 1
                }
              ]
            },
            {
              "id": "status-venom",
              "name": "Venom",
              "duration": 1,
              "stackBehavior": "refresh",
              "keywords": ["poison"]
            }
          ]
        }
        """.trimIndent()
    }

    private fun sampleYaml(): String {
        return """
        cards:
          - id: card-flame-bolt
            name: Flame Bolt
            description: Deal fire damage.
            keywords: [fire]
        abilities:
          - id: ability-flame-bolt
            name: Flame Bolt
            energyCost: 1
            targetType: single-enemy
            keywords: [fire]
        species:
          - id: species-goblin
            name: Goblin
            baseHealth: 12
            baseArmor: 1
            keywords: [cunning]
        classes:
          - id: class-alchemist
            name: Alchemist
            startingAbilityIds: [ability-flame-bolt]
            passiveStatusIds: [status-burn]
            healthModifier: 2
            keywords: [fire]
        relics:
          - id: relic-ember-ring
            name: Ember Ring
            keywords: [fire]
        statuses:
          - id: status-burn
            name: Burn
            duration: 2
            stackBehavior: stack
            maxStacks: 3
            keywords: [fire]
            rules:
              - triggerEvent: TurnStarted
                requiredKeyword: fire
                effectType: damage
                amount: 1
          - id: status-venom
            name: Venom
            duration: 1
            stackBehavior: refresh
            keywords: [poison]
        """.trimIndent()
    }
}