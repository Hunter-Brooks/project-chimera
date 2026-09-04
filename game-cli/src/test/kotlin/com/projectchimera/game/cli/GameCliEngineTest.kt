package com.projectchimera.game.cli

import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameCliEngineTest {

    @Test
    fun `cli supports new play draft save load loop`() {
        val outputLines = mutableListOf<String>()
        val engine = GameCliEngine(output = { line -> outputLines += line })

        val tempDir = Files.createTempDirectory("chimera-cli-test")
        val savePath = tempDir.resolve("run-save.json")

        assertTrue(engine.handle("new 42"))
        assertEquals(true, engine.session != null)

        // Start interactive combat
        assertTrue(engine.handle("play"))
        
        // Combat might complete instantly or be active
        if (engine.inCombat) {
            // Auto-resolve combat if still active
            assertTrue(engine.handle("auto"))
        }
        
        val pendingReward = engine.session?.pendingReward
        assertTrue(pendingReward != null)

        assertTrue(engine.handle("draft 0"))
        assertTrue(engine.session?.pendingReward == null)

        assertTrue(engine.handle("save ${savePath.toAbsolutePath()}"))
        assertTrue(savePath.exists())

        assertTrue(engine.handle("load ${savePath.toAbsolutePath()}"))
        assertTrue(engine.session != null)

        assertTrue(engine.handle("status"))
        val hasStatusLine = outputLines.any { it.contains("Run ") && it.contains("status=") }
        assertTrue(hasStatusLine)

        assertTrue(engine.handle("menu"))
        assertTrue(engine.session == null)

        val shouldContinue = engine.handle("exit")
        assertEquals(false, shouldContinue)

        Files.deleteIfExists(savePath)
        Files.deleteIfExists(tempDir)
    }

    @Test
    fun `cli can complete a full run to terminal state`() {
        val outputLines = mutableListOf<String>()
        val engine = GameCliEngine(output = { line -> outputLines += line })

        assertTrue(engine.handle("new 42"))

        var safety = 0
        while (engine.session?.status?.name == "IN_PROGRESS" && safety < 32) {
            val reward = engine.session?.pendingReward
            if (reward != null) {
                val bestIndex = reward.draftOptions.indices.maxBy { index ->
                    reward.draftOptions[index].primaryDamageBonus
                }
                assertTrue(engine.handle("draft $bestIndex"))
            } else {
                // Start interactive combat and auto-resolve it
                assertTrue(engine.handle("play"))
                if (engine.inCombat) {
                    assertTrue(engine.handle("auto"))
                }
            }
            safety += 1
        }

        val status = engine.session?.status
        assertTrue(status != null)
        assertTrue(status.name == "VICTORY" || status.name == "DEFEAT")
        assertTrue(outputLines.any { it.contains("=== RUN COMPLETE ===") })
        assertTrue(outputLines.any { it.contains("Run complete:") })
    }
}
