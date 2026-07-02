package com.projectchimera.engine.testkit

import com.projectchimera.engine.content.AppliedStatus
import com.projectchimera.engine.content.StatusDefinition
import com.projectchimera.engine.content.StatusRuleDefinition
import com.projectchimera.engine.core.*
import com.projectchimera.engine.events.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Phase2CombatSliceTest {

    @Test
    fun `damage pipeline events are emitted in correct order`() {
        val state = baseState(playerHealth = 30, enemyHealth = 10)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(state)
        val attackIdx = result.processedEvents.indexOfFirst {
            it is AttackDeclared && it.sourceId == "player"
        }
        val calcIdx = result.processedEvents.indexOfFirst {
            it is DamageCalculated && it.sourceId == "player"
        }
        val appliedIdx = result.processedEvents.indexOfFirst {
            it is DamageApplied && it.targetId == "enemy-1"
        }
        val healthIdx = result.processedEvents.indexOfFirst {
            it is HealthChanged && it.actorId == "enemy-1"
        }
        val abilityActivatedIdx = result.processedEvents.indexOfFirst {
            it is AbilityActivated && it.actorId == "player" && it.abilityId == "action-primary-1"
        }
        val abilityResolvedIdx = result.processedEvents.indexOfFirst {
            it is AbilityResolved && it.actorId == "player" && it.abilityId == "action-primary-1"
        }

        assertTrue(attackIdx >= 0)
        assertTrue(abilityActivatedIdx in 0 until attackIdx)
        assertTrue(calcIdx > attackIdx)
        assertTrue(appliedIdx > calcIdx)
        assertTrue(healthIdx > appliedIdx)
        assertTrue(abilityResolvedIdx > attackIdx)
    }

    @Test
    fun `turn economy enforces one primary action per turn`() {
        val state = baseState(playerHealth = 30, enemyHealth = 20)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(state)
        val playerActions = result.processedEvents.filterIsInstance<ActionStarted>()
            .count { it.actorId == state.player.id && it.actionId == "action-primary-1" }

        assertEquals(1, playerActions)
    }

    @Test
    fun `free action window executes before primary without spending energy`() {
        val state = baseState(playerHealth = 30, enemyHealth = 20)
            .copy(plannedPlayerActions = listOf("action-free-1", "action-primary-1"))
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(state)
        val actions = result.processedEvents.filterIsInstance<ActionStarted>()
            .filter { it.actorId == state.player.id }
        val energyChanges = result.processedEvents.filterIsInstance<EnergyChanged>()
            .filter { it.actorId == state.player.id }

        assertEquals(listOf("action-free-1", "action-primary-1"), actions.map { it.actionId })
        assertEquals(state.maxEnergy - 1, result.finalState.energy)
        assertEquals(1, energyChanges.count { it.amount < 0 })
        assertEquals(-1, energyChanges.first { it.amount < 0 }.amount)
    }

    @Test
    fun `single turn executes player and enemy actions deterministically`() {
        val state = baseState(playerHealth = 30, enemyHealth = 18)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 3)))

        val resultA = runner.runSingleTurn(state)
        val resultB = runner.runSingleTurn(state)

        assertEquals(resultA.finalState, resultB.finalState)
        assertEquals(resultA.processedEvents, resultB.processedEvents)
        assertEquals(TurnPhase.TURN_END, resultA.finalState.phase)
    }

    @Test
    fun `battle ends with victory when enemy dies`() {
        val state = baseState(playerHealth = 30, enemyHealth = 5)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(state)
        val names = result.processedEvents.map { it::class.simpleName.orEmpty() }

        val attackIdx = names.indexOf("AttackDeclared")
        val calcIdx = names.indexOf("DamageCalculated")
        val appliedIdx = names.indexOf("DamageApplied")
        val healthIdx = names.indexOf("HealthChanged")
        val deathIdx = names.indexOf("CharacterDied")
        val victoryIdx = names.indexOf("Victory")
        val endedIdx = names.indexOf("BattleEnded")

        assertTrue("CharacterDied" in names)
        assertTrue("Victory" in names)
        assertTrue("BattleEnded" in names)
        assertTrue(attackIdx >= 0)
        assertTrue(calcIdx > attackIdx)
        assertTrue(appliedIdx > calcIdx)
        assertTrue(healthIdx > appliedIdx)
        assertTrue(deathIdx > healthIdx)
        assertTrue(victoryIdx > deathIdx)
        assertTrue(endedIdx > victoryIdx)
        assertEquals(TurnPhase.BATTLE_END, result.finalState.phase)
    }

    @Test
    fun `start turn reduces cooldowns before energy restoration`() {
        val state = baseState(playerHealth = 30, enemyHealth = 20).copy(
            player = CombatantState(
                id = "player",
                health = 30,
                maxHealth = 30,
                statuses = listOf("status-burn"),
                appliedStatuses = listOf(AppliedStatus(statusId = "status-burn", remainingDuration = 2, stacks = 1))
            ),
            cooldowns = mapOf("power-strike" to 2, "dash" to 1)
            ,
            statusDefinitionsById = mapOf(
                "status-burn" to StatusDefinition(
                    id = "status-burn",
                    name = "Burn",
                    duration = 2,
                    stackBehavior = "refresh",
                    rules = listOf(
                        StatusRuleDefinition(
                            triggerEvent = "TurnStarted",
                            effectType = "damage",
                            amount = 1
                        )
                    )
                )
            )
        )
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 4, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(state)
        val names = result.processedEvents.map { it::class.simpleName.orEmpty() }
        val damageAppliedIdx = names.indexOf("DamageApplied")
        val cooldownIdx = names.indexOf("CooldownsReduced")
        val energyRestoredIdx = names.indexOf("EnergyRestored")

        assertTrue(damageAppliedIdx >= 0)
        assertTrue(cooldownIdx >= 0)
        assertTrue(cooldownIdx > damageAppliedIdx)
        assertTrue(energyRestoredIdx > cooldownIdx)
        assertEquals(1, result.finalState.cooldowns.getValue("power-strike"))
        assertEquals(0, result.finalState.cooldowns.getValue("dash"))
    }

    @Test
    fun `trace formatter produces readable deterministic event chain`() {
        val state = baseState(playerHealth = 30, enemyHealth = 12)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 2)))

        val result = runner.runSingleTurn(state)
        val trace = CombatEventTraceFormatter.format(result.processedEvents)

        assertTrue(trace.isNotEmpty())
        assertTrue(trace.first().startsWith("001 "))
        assertTrue(trace.any { it.contains("AbilityActivated") })
        assertTrue(trace.any { it.contains("DamageApplied") })
    }

    @Test
    fun `turn runner uses explicit player decision primary only`() {
        val state = baseState(playerHealth = 30, enemyHealth = 20)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision.fromActionIds(listOf("action-primary-1"))
        )

        val playerActions = result.processedEvents.filterIsInstance<ActionStarted>()
            .filter { it.actorId == state.player.id }
            .map { it.actionId }
        assertEquals(listOf("action-primary-1"), playerActions)
    }

    @Test
    fun `turn runner uses explicit player decision free only without energy spend`() {
        val state = baseState(playerHealth = 30, enemyHealth = 20)
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision.fromActionIds(listOf("action-free-1"))
        )

        val playerActions = result.processedEvents.filterIsInstance<ActionStarted>()
            .filter { it.actorId == state.player.id }
            .map { it.actionId }
        val energyDelta = result.processedEvents.filterIsInstance<EnergyChanged>()
            .filter { it.actorId == state.player.id }
            .sumOf { it.amount }

        assertEquals(listOf("action-free-1"), playerActions)
        assertTrue(energyDelta >= 0)
        assertEquals(state.maxEnergy, result.finalState.energy)
    }

    @Test
    fun `targeted player decision attacks requested enemy`() {
        val state = baseStateWithTwoEnemies()
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision(
                plannedActions = listOf(
                    PlayerActionCommand(actionId = "action-primary-1", targetId = "enemy-2")
                )
            )
        )

        val damageTargets = result.processedEvents.filterIsInstance<DamageApplied>()
            .map { it.targetId }

        assertTrue("enemy-2" in damageTargets)
    }

    @Test
    fun `invalid target falls back to first alive enemy`() {
        val state = baseStateWithTwoEnemies()
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules(playerBaseDamage = 6, enemyBaseDamage = 0)))

        val result = runner.runSingleTurn(
            state,
            PlayerTurnDecision(
                plannedActions = listOf(
                    PlayerActionCommand(actionId = "action-primary-1", targetId = "missing-enemy")
                )
            )
        )

        val playerAttack = result.processedEvents.firstOrNull {
            it is AttackDeclared && it.sourceId == "player"
        } as AttackDeclared

        assertEquals("enemy-1", playerAttack.targetId)
    }

    private fun baseState(playerHealth: Int, enemyHealth: Int): GameState {
        return GameState(
            battleId = "phase2-battle",
            player = CombatantState(id = "player", health = playerHealth, maxHealth = 30),
            enemies = listOf(CombatantState(id = "enemy-1", health = enemyHealth, maxHealth = 20)),
            phase = TurnPhase.TURN_START,
            energy = 0,
            maxEnergy = 3,
            plannedPlayerActions = listOf("action-free-1", "action-primary-1"),
            playerActionDefinitions = mapOf(
                "action-free-1" to ActionRuntimeDefinition(
                    actionId = "action-free-1",
                    actionType = ActionType.FREE,
                    energyCost = 0,
                    baseDamage = 0
                ),
                "action-primary-1" to ActionRuntimeDefinition(
                    actionId = "action-primary-1",
                    actionType = ActionType.PRIMARY,
                    energyCost = 1,
                    baseDamage = 6
                )
            ),
            enemyActionDefinitions = mapOf(
                "action-enemy-1" to ActionRuntimeDefinition(
                    actionId = "action-enemy-1",
                    actionType = ActionType.PRIMARY,
                    energyCost = 0,
                    baseDamage = 3
                )
            ),
            rng = DeterministicRng(seed = 11)
        )
    }

    private fun baseStateWithTwoEnemies(): GameState {
        return GameState(
            battleId = "phase2-multi-target",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = listOf(
                CombatantState(id = "enemy-1", health = 20, maxHealth = 20),
                CombatantState(id = "enemy-2", health = 20, maxHealth = 20)
            ),
            phase = TurnPhase.TURN_START,
            energy = 0,
            maxEnergy = 3,
            plannedPlayerActions = listOf("action-free-1", "action-primary-1"),
            playerActionDefinitions = mapOf(
                "action-free-1" to ActionRuntimeDefinition(
                    actionId = "action-free-1",
                    actionType = ActionType.FREE,
                    energyCost = 0,
                    baseDamage = 0
                ),
                "action-primary-1" to ActionRuntimeDefinition(
                    actionId = "action-primary-1",
                    actionType = ActionType.PRIMARY,
                    energyCost = 1,
                    baseDamage = 6
                )
            ),
            enemyActionDefinitions = mapOf(
                "action-enemy-1" to ActionRuntimeDefinition(
                    actionId = "action-enemy-1",
                    actionType = ActionType.PRIMARY,
                    energyCost = 0,
                    baseDamage = 3
                )
            ),
            rng = DeterministicRng(seed = 21)
        )
    }
}
