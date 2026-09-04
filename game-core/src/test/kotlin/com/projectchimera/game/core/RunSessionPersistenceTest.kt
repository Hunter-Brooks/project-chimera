package com.projectchimera.game.core

import com.projectchimera.engine.core.DeterministicRng
import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RunSessionPersistenceTest {

    @Test
    fun `json roundtrip preserves all run session fields`() {
        val persistence = RunSessionPersistence()
        val source = RunSession(
            runId = "run-persist-1",
            map = listOf(EncounterType.COMBAT, EncounterType.ELITE, EncounterType.BOSS),
            currentNodeIndex = 1,
            status = RunStatus.IN_PROGRESS,
            playerHealth = 27,
            playerMaxHealth = 40,
            gold = 33,
            deck = listOf(
                DraftCard("card-a", "Card A", weight = 10, primaryDamageBonus = 2, energyCostModifier = 0),
                DraftCard("card-b", "Card B", weight = 7, primaryDamageBonus = 3, energyCostModifier = 1)
            ),
            relics = linkedSetOf("relic-1", "relic-2"),
            rng = DeterministicRng(seed = 1234, counter = 88),
            pendingReward = RunReward(
                gold = 12,
                draftOptions = listOf(
                    DraftCard("card-c", "Card C", weight = 5, primaryDamageBonus = 4),
                    DraftCard("card-d", "Card D", weight = 3, primaryDamageBonus = 1)
                ),
                relicId = "relic-3"
            ),
            lastEncounter = EncounterType.COMBAT
        )

        val json = persistence.toJson(source)
        val loaded = persistence.fromJson(json)

        assertEquals(source, loaded)
    }

    @Test
    fun `save and load from file preserves deterministic rng progression`() {
        val persistence = RunSessionPersistence()
        val controller = RunController()
        val session = controller.startRun(seed = 999).copy(
            rng = DeterministicRng(seed = 999, counter = 21),
            currentNodeIndex = 2,
            playerHealth = 19
        )

        val dir = Files.createTempDirectory("chimera-save-test")
        val savePath = dir.resolve("run-save.json")

        persistence.saveToFile(session, savePath)

        assertTrue(savePath.exists())
        assertTrue(savePath.readText().contains("\"runId\""))

        val restored = persistence.loadFromFile(savePath)
        assertEquals(session, restored)

        Files.deleteIfExists(savePath)
        Files.deleteIfExists(dir)
    }
}
