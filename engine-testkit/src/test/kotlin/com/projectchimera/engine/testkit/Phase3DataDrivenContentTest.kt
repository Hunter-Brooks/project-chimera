package com.projectchimera.engine.testkit

import com.projectchimera.engine.content.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Phase3DataDrivenContentTest {

    @Test
    fun `new card via data only is loadable and targetable by keyword`() {
        val baseline = """
        {
          "cards": [
            {
              "id": "card-strike",
              "name": "Strike",
              "keywords": ["physical"]
            }
          ],
          "abilities": [
            {
              "id": "ability-strike",
              "name": "Strike",
              "energyCost": 1,
              "targetType": "single-enemy",
              "keywords": ["physical"]
            }
          ],
          "species": [
            { "id": "species-human", "name": "Human", "baseHealth": 20 }
          ],
          "classes": [
            {
              "id": "class-fighter",
              "name": "Fighter",
              "startingAbilityIds": ["ability-strike"]
            }
          ]
        }
        """.trimIndent()

        val withNewCard = """
        {
          "cards": [
            {
              "id": "card-strike",
              "name": "Strike",
              "keywords": ["physical"]
            },
            {
              "id": "card-frost-bolt",
              "name": "Frost Bolt",
              "description": "Deal cold damage",
              "keywords": ["cold", "spell"]
            }
          ],
          "abilities": [
            {
              "id": "ability-strike",
              "name": "Strike",
              "energyCost": 1,
              "targetType": "single-enemy",
              "keywords": ["physical"]
            },
            {
              "id": "ability-frost-bolt",
              "name": "Frost Bolt",
              "energyCost": 1,
              "targetType": "single-enemy",
              "keywords": ["cold", "spell"]
            }
          ],
          "species": [
            { "id": "species-human", "name": "Human", "baseHealth": 20 }
          ],
          "classes": [
            {
              "id": "class-fighter",
              "name": "Fighter",
              "startingAbilityIds": ["ability-strike", "ability-frost-bolt"]
            }
          ]
        }
        """.trimIndent()

        val baselineBundle = ContentLoader.fromJson(baseline)
        val expandedBundle = ContentLoader.fromJson(withNewCard)

        assertEquals(1, baselineBundle.cards.size)
        assertEquals(2, expandedBundle.cards.size)

        val keywordIndex = KeywordIndex.from(expandedBundle)
        val coldTargets = keywordIndex.contentIdsFor("cold")

        assertTrue("card-frost-bolt" in coldTargets)
        assertTrue("ability-frost-bolt" in coldTargets)

        val composedEnemy = EnemyComposer(expandedBundle).compose(
            id = "enemy-cold-mage",
            speciesId = "species-human",
            classId = "class-fighter"
        )

        assertTrue("ability-frost-bolt" in composedEnemy.abilityIds)
    }
}