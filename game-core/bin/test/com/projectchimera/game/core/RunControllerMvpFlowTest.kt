package com.projectchimera.game.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunControllerMvpFlowTest {

    @Test
    fun `run controller completes full linear MVP run and wins on boss`() {
        val controller = RunController()
        var session = controller.startRun(seed = 42)

        while (session.status == RunStatus.IN_PROGRESS) {
            val encounter = session.currentEncounter
            val resolution = controller.playCurrentEncounter(session)
            session = resolution.session

            assertNotNull(encounter)
            assertTrue(resolution.turnsExecuted > 0)

            if (session.pendingReward != null) {
                val reward = requireNotNull(session.pendingReward)
                assertEquals(3, reward.draftOptions.size)
                val distinctIds = reward.draftOptions.map { card -> card.id }.toSet()
                assertEquals(3, distinctIds.size)

                val chosen = reward.draftOptions
                    .maxBy { option -> option.primaryDamageBonus }
                    .id
                val previousDeckSize = session.deck.size
                val previousGold = session.gold
                session = controller.chooseDraftCard(session, chosen)

                assertEquals(previousDeckSize + 1, session.deck.size)
                assertTrue(session.gold > previousGold)
                assertNull(session.pendingReward)
            }
        }

        assertEquals(RunStatus.VICTORY, session.status)
        assertEquals(MvpRunDefaults.linearMap.size, session.currentNodeIndex)
    }

    @Test
    fun `run controller marks defeat when player is overwhelmed`() {
        val controller = RunController()
        val session = controller.startRun(seed = 7).copy(playerHealth = 1)

        val resolution = controller.playCurrentEncounter(session)

        assertEquals(false, resolution.wonEncounter)
        assertEquals(RunStatus.DEFEAT, resolution.session.status)
        assertTrue(resolution.session.playerHealth <= 0)
    }

    @Test
    fun `draft options are deterministic and unique for same seed`() {
        val draftService = DraftService(MvpRunDefaults.draftPool)
        val runA = RunController(draftService = draftService).startRun(seed = 999)
        val runB = RunController(draftService = draftService).startRun(seed = 999)

        val firstA = RunController(draftService = draftService).playCurrentEncounter(runA).session
        val firstB = RunController(draftService = draftService).playCurrentEncounter(runB).session

        val optionsA = requireNotNull(firstA.pendingReward).draftOptions.map { it.id }
        val optionsB = requireNotNull(firstB.pendingReward).draftOptions.map { it.id }

        assertEquals(optionsA, optionsB)
        assertEquals(3, optionsA.toSet().size)
    }

    @Test
    fun `elite reward grants relic after draft selection`() {
        val controller = RunController()
        var session = controller.startRun(seed = 77)

        while (session.status == RunStatus.IN_PROGRESS && session.lastEncounter != EncounterType.ELITE) {
            val resolution = controller.playCurrentEncounter(session)
            session = resolution.session

            if (session.pendingReward != null) {
                val reward = requireNotNull(session.pendingReward)
                val selected = reward.draftOptions.first().id
                session = controller.chooseDraftCard(session, selected)
            }
        }

        assertTrue(session.relics.isNotEmpty())
    }

    @Test
    fun `main menu returns to idle after terminal run`() {
        val runController = RunController()
        val menu = MainMenuController(runController)
        var state = menu.startNewRun(seed = 123)
        val inRun = state as MainMenuState.InRun

        state = MainMenuState.InRun(inRun.session.copy(status = RunStatus.VICTORY))
        val returned = menu.returnToMenu(state)

        assertEquals(MainMenuState.Idle, returned)
    }
}
