package com.projectchimera.engine.testkit

import com.projectchimera.engine.content.AppliedStatus
import com.projectchimera.engine.content.StatusDefinition
import com.projectchimera.engine.content.StatusRuleDefinition
import com.projectchimera.engine.core.*
import com.projectchimera.engine.events.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Phase4EventOrderingRegressionTest {

    @Test
    fun `fully absorbed damage does not emit death events`() {
        val state = baseState(enemyHealth = 10).copy(
            enemies = listOf(
                CombatantState(id = "enemy-1", health = 10, maxHealth = 10, armor = 50, shield = 50)
            )
        )
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules()))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision.fromActionIds(listOf("action-primary-1"))
        )

        val damageApplied = result.processedEvents.filterIsInstance<DamageApplied>()
            .firstOrNull { it.targetId == "enemy-1" }
        val deathEvents = result.processedEvents.filterIsInstance<CharacterDied>()

        assertTrue(damageApplied != null)
        assertEquals(0, damageApplied.amount)
        assertTrue(deathEvents.none { it.characterId == "enemy-1" })
    }

    @Test
    fun `killing one of multiple enemies does not prematurely declare victory`() {
        val state = baseState(enemyHealth = 6).copy(
            enemies = listOf(
                CombatantState(id = "enemy-1", health = 6, maxHealth = 6),
                CombatantState(id = "enemy-2", health = 10, maxHealth = 10)
            )
        )
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules()))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision(
                plannedActions = listOf(PlayerActionCommand(actionId = "action-primary-1", targetId = "enemy-1"))
            )
        )

        val died = result.processedEvents.filterIsInstance<CharacterDied>().any { it.characterId == "enemy-1" }
        val hasVictory = result.processedEvents.any { it is Victory }

        assertTrue(died)
        assertFalse(hasVictory)
    }

    @Test
    fun `lethal start-turn status resolves defeat before any player actions`() {
        val statusId = "status-execution"
        val state = baseState(enemyHealth = 20).copy(
            player = CombatantState(
                id = "player",
                health = 1,
                maxHealth = 30,
                statuses = listOf(statusId),
                appliedStatuses = listOf(AppliedStatus(statusId = statusId, remainingDuration = 1, stacks = 1))
            ),
            statusDefinitionsById = mapOf(
                statusId to StatusDefinition(
                    id = statusId,
                    name = "Execution",
                    duration = 1,
                    stackBehavior = "refresh",
                    rules = listOf(
                        StatusRuleDefinition(
                            triggerEvent = "TurnStarted",
                            effectType = "damage",
                            amount = 2
                        )
                    )
                )
            )
        )
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules()))

        val result = runner.runSingleTurn(state)
        val firstPlayerAction = result.processedEvents.indexOfFirst {
            it is ActionStarted && it.actorId == "player"
        }
        val defeatIndex = result.processedEvents.indexOfFirst { it is Defeat }

        assertTrue(defeatIndex >= 0)
        assertEquals(-1, firstPlayerAction)
    }

    private fun baseState(enemyHealth: Int): GameState {
        return GameState(
            battleId = "phase4-regression",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = listOf(CombatantState(id = "enemy-1", health = enemyHealth, maxHealth = enemyHealth)),
            phase = TurnPhase.TURN_START,
            energy = 0,
            maxEnergy = 3,
            rng = DeterministicRng(seed = 909)
        )
    }
}
