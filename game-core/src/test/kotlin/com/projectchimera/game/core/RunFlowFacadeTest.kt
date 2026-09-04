package com.projectchimera.game.core

import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RunFlowFacadeTest {

    @Test
    fun `facade transitions main menu to run status`() {
        val facade = RunFlowFacade()

        val initial = facade.state()
        assertEquals(RunFlowScreen.MAIN_MENU, initial.screen)

        val started = facade.startNewRun(seed = 42)
        assertEquals(RunFlowScreen.RUN_STATUS, started.screen)
        assertNotNull(started.session)
    }

    @Test
    fun `facade supports play to reward to draft flow`() {
        val facade = RunFlowFacade()
        facade.startNewRun(seed = 42)

        val afterPlay = facade.playEncounter()
        assertTrue(afterPlay.screen == RunFlowScreen.REWARD_DRAFT || afterPlay.screen == RunFlowScreen.RUN_COMPLETE)

        val reward = afterPlay.session?.pendingReward
        if (reward != null) {
            val drafted = facade.chooseDraftByIndex(0)
            assertEquals(RunFlowScreen.RUN_STATUS, drafted.screen)
            assertTrue(drafted.session!!.pendingReward == null)
        }
    }

    @Test
    fun `facade supports save and load roundtrip`() {
        val facade = RunFlowFacade()
        val started = facade.startNewRun(seed = 123)
        val sourceSession = requireNotNull(started.session)

        val tempDir = Files.createTempDirectory("chimera-flow-save")
        val savePath = tempDir.resolve("run-save.json")

        val saved = facade.save(savePath)
        assertTrue(savePath.exists())
        assertTrue(saved.message!!.contains("Saved run"))

        facade.clearToMenu()
        assertEquals(RunFlowScreen.MAIN_MENU, facade.state().screen)

        val loaded = facade.load(savePath)
        assertEquals(RunFlowScreen.RUN_STATUS, loaded.screen)
        assertEquals(sourceSession, loaded.session)

        Files.deleteIfExists(savePath)
        Files.deleteIfExists(tempDir)
    }

    @Test
    fun `facade can reach terminal screen through full run loop`() {
        val facade = RunFlowFacade()
        var state = facade.startNewRun(seed = 42)

        var safety = 0
        while (state.screen != RunFlowScreen.RUN_COMPLETE && safety < 40) {
            state = when (state.screen) {
                RunFlowScreen.MAIN_MENU -> facade.startNewRun(seed = 42)
                RunFlowScreen.RUN_STATUS -> facade.playEncounter()
                RunFlowScreen.REWARD_DRAFT -> {
                    val reward = requireNotNull(state.session?.pendingReward)
                    val bestIndex = reward.draftOptions.indices.maxBy { idx ->
                        reward.draftOptions[idx].primaryDamageBonus
                    }
                    facade.chooseDraftByIndex(bestIndex)
                }

                RunFlowScreen.RUN_COMPLETE -> state
            }
            safety += 1
        }

        assertEquals(RunFlowScreen.RUN_COMPLETE, state.screen)
        assertTrue(state.session?.status == RunStatus.VICTORY || state.session?.status == RunStatus.DEFEAT)
    }
}
