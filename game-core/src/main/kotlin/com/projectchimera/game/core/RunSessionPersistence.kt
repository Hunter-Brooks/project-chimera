package com.projectchimera.game.core

import com.projectchimera.engine.core.DeterministicRng
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

class RunSessionPersistence(
    private val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
    }
) {
    fun toJson(session: RunSession): String {
        val payload = buildJsonObject {
            put("runId", JsonPrimitive(session.runId))
            put("map", encounterArray(session.map))
            put("currentNodeIndex", JsonPrimitive(session.currentNodeIndex))
            put("status", JsonPrimitive(session.status.name))
            put("playerHealth", JsonPrimitive(session.playerHealth))
            put("playerMaxHealth", JsonPrimitive(session.playerMaxHealth))
            put("gold", JsonPrimitive(session.gold))
            put("deck", draftCardArray(session.deck))
            put("relics", stringArray(session.relics.toList().sorted()))
            put(
                "rng",
                buildJsonObject {
                    put("seed", JsonPrimitive(session.rng.seed))
                    put("counter", JsonPrimitive(session.rng.counter))
                }
            )
            put("pendingReward", pendingRewardObject(session.pendingReward))
            put("lastEncounter", enumOrNull(session.lastEncounter?.name))
        }

        return json.encodeToString(JsonObject.serializer(), payload)
    }

    fun fromJson(rawJson: String): RunSession {
        val payload = json.parseToJsonElement(rawJson).jsonObject

        val map = payload.requiredArray("map").map { element ->
            EncounterType.valueOf(element.jsonPrimitive.content)
        }

        val deck = payload.requiredArray("deck").map { element ->
            draftCardFrom(element.jsonObject)
        }

        val relics = payload.requiredArray("relics").mapTo(linkedSetOf()) { element ->
            element.jsonPrimitive.content
        }

        val rngObject = payload.requiredObject("rng")
        val pendingRewardElement = payload["pendingReward"]
        val pendingReward = if (pendingRewardElement == null || pendingRewardElement is JsonNull) {
            null
        } else {
            pendingRewardFrom(pendingRewardElement.jsonObject)
        }

        val lastEncounter = payload["lastEncounter"]?.jsonPrimitive?.contentOrNull?.let { value ->
            EncounterType.valueOf(value)
        }

        return RunSession(
            runId = payload.requiredString("runId"),
            map = map,
            currentNodeIndex = payload.requiredInt("currentNodeIndex"),
            status = RunStatus.valueOf(payload.requiredString("status")),
            playerHealth = payload.requiredInt("playerHealth"),
            playerMaxHealth = payload.requiredInt("playerMaxHealth"),
            gold = payload.requiredInt("gold"),
            deck = deck,
            relics = relics,
            rng = DeterministicRng(
                seed = rngObject.requiredLong("seed"),
                counter = rngObject.requiredLong("counter")
            ),
            pendingReward = pendingReward,
            lastEncounter = lastEncounter
        )
    }

    fun saveToFile(session: RunSession, path: Path) {
        path.parent?.let { parent ->
            Files.createDirectories(parent)
        }
        Files.writeString(path, toJson(session))
    }

    fun loadFromFile(path: Path): RunSession {
        return fromJson(Files.readString(path))
    }

    private fun draftCardArray(cards: List<DraftCard>): JsonArray {
        return buildJsonArray {
            cards.forEach { card ->
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(card.id))
                        put("name", JsonPrimitive(card.name))
                        put("weight", JsonPrimitive(card.weight))
                        put("cardType", JsonPrimitive(card.cardType.name))
                        put("energyCost", JsonPrimitive(card.energyCost))
                        put("damage", JsonPrimitive(card.damage))
                        put("block", JsonPrimitive(card.block))
                    }
                )
            }
        }
    }

    private fun encounterArray(encounters: List<EncounterType>): JsonArray {
        return buildJsonArray {
            encounters.forEach { encounter ->
                add(JsonPrimitive(encounter.name))
            }
        }
    }

    private fun stringArray(values: List<String>): JsonArray {
        return buildJsonArray {
            values.forEach { value -> add(JsonPrimitive(value)) }
        }
    }

    private fun pendingRewardObject(reward: RunReward?): JsonElement {
        if (reward == null) return JsonNull

        return buildJsonObject {
            put("gold", JsonPrimitive(reward.gold))
            put("draftOptions", draftCardArray(reward.draftOptions))
            put("relicId", enumOrNull(reward.relicId))
        }
    }

    private fun enumOrNull(value: String?): JsonElement {
        return if (value == null) JsonNull else JsonPrimitive(value)
    }

    private fun draftCardFrom(obj: JsonObject): DraftCard {
        return DraftCard(
            id = obj.requiredString("id"),
            name = obj.requiredString("name"),
            weight = obj.requiredInt("weight"),
            cardType = CardType.valueOf(obj.requiredString("cardType")),
            energyCost = obj.requiredInt("energyCost"),
            damage = obj.get("damage")?.jsonPrimitive?.intOrNull ?: 0,
            block = obj.get("block")?.jsonPrimitive?.intOrNull ?: 0
        )
    }

    private fun pendingRewardFrom(obj: JsonObject): RunReward {
        return RunReward(
            gold = obj.requiredInt("gold"),
            draftOptions = obj.requiredArray("draftOptions").map { element -> draftCardFrom(element.jsonObject) },
            relicId = obj["relicId"]?.jsonPrimitive?.contentOrNull
        )
    }

    private fun JsonObject.requiredString(key: String): String {
        return requiredPrimitive(key).content
    }

    private fun JsonObject.requiredInt(key: String): Int {
        return requiredPrimitive(key).int
    }

    private fun JsonObject.requiredLong(key: String): Long {
        return requiredPrimitive(key).long
    }

    private fun JsonObject.requiredArray(key: String): JsonArray {
        return this[key]?.jsonArray
            ?: throw IllegalArgumentException("Missing required array '$key'")
    }

    private fun JsonObject.requiredObject(key: String): JsonObject {
        return this[key]?.jsonObject
            ?: throw IllegalArgumentException("Missing required object '$key'")
    }

    private fun JsonObject.requiredPrimitive(key: String): JsonPrimitive {
        return this[key]?.jsonPrimitive
            ?: throw IllegalArgumentException("Missing required value '$key'")
    }
}
