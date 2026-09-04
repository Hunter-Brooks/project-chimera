package com.projectchimera.engine.testkit

import com.projectchimera.engine.core.*
import com.projectchimera.engine.events.Event
import kotlin.test.Test
import kotlin.test.assertEquals

class Phase4ReplayDeterminismTest {

    @Test
    fun `replay deterministic for multiple battle scenarios`() {
        val scenarios = listOf(
            ReplayScenario(
                name = "default-plan-single-turn",
                initialState = baselineState(seed = 101, enemyCount = 1, enemyHealth = 18),
                decisions = emptyList()
            ),
            ReplayScenario(
                name = "explicit-primary-over-two-turns",
                initialState = baselineState(seed = 202, enemyCount = 1, enemyHealth = 30),
                decisions = listOf(
                    PlayerTurnDecision.fromActionIds(listOf("action-primary-1")),
                    PlayerTurnDecision.fromActionIds(listOf("action-primary-1"))
                )
            ),
            ReplayScenario(
                name = "targeted-multi-enemy",
                initialState = baselineState(seed = 303, enemyCount = 2, enemyHealth = 20),
                decisions = listOf(
                    PlayerTurnDecision(
                        plannedActions = listOf(
                            PlayerActionCommand(actionId = "action-primary-1", targetId = "enemy-2")
                        )
                    )
                )
            )
        )

        scenarios.forEach { scenario ->
            val first = runScenario(scenario)
            repeat(40) {
                val replay = runScenario(scenario)
                assertEquals(first.finalState, replay.finalState, "final state mismatch in scenario=${scenario.name}")
                assertEquals(first.eventFingerprint, replay.eventFingerprint, "event log mismatch in scenario=${scenario.name}")
            }
        }
    }

    private fun runScenario(scenario: ReplayScenario): ReplayOutcome {
        val runner = CombatTurnRunner(EventPipeline(CombatRulebook.defaultRules()))

        var state = scenario.initialState
        val collectedEvents = mutableListOf<Event>()

        val battleStart = runner.runBattleStart(state)
        state = battleStart.finalState
        collectedEvents += battleStart.processedEvents

        if (scenario.decisions.isEmpty()) {
            val turn = runner.runSingleTurn(state)
            state = turn.finalState
            collectedEvents += turn.processedEvents
        } else {
            scenario.decisions.forEach { decision ->
                if (!state.player.isAlive || state.enemies.none { it.isAlive }) return@forEach
                val turn = runner.runSingleTurn(state, decision)
                state = turn.finalState
                collectedEvents += turn.processedEvents
            }
        }

        return ReplayOutcome(
            finalState = state,
            eventFingerprint = collectedEvents.map { event ->
                "${event::class.simpleName}:${event.metadata.sequence}:${event.metadata.source}:${event.metadata.target}"
            }
        )
    }

    private fun baselineState(seed: Long, enemyCount: Int, enemyHealth: Int): GameState {
        val enemies = (1..enemyCount).map { idx ->
            CombatantState(
                id = "enemy-$idx",
                health = enemyHealth,
                maxHealth = enemyHealth,
                armor = if (idx == 1) 1 else 0
            )
        }

        return GameState(
            battleId = "phase4-replay-$seed",
            player = CombatantState(id = "player", health = 30, maxHealth = 30),
            enemies = enemies,
            phase = TurnPhase.TURN_START,
            energy = 0,
            maxEnergy = 3,
            rng = DeterministicRng(seed = seed)
        )
    }

    private data class ReplayScenario(
        val name: String,
        val initialState: GameState,
        val decisions: List<PlayerTurnDecision>
    )

    private data class ReplayOutcome(
        val finalState: GameState,
        val eventFingerprint: List<String>
    )
}
