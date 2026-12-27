package tomeko.hybedwars.compmc

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** One message on the compmc:team channel (channel.md, version 1). Unknown fields are ignored. */
class TeamMessage private constructor() {
    class Held(val name: String, val count: Int)

    class Slot(val id: String, val count: Int, val damage: Int, val enchanted: Boolean)

    /** [slots] always has 9 entries, null for an empty slot. */
    class Hotbar(val name: String, val held: Int, val slots: Array<Slot?>)

    /** True for a "clear" message; every other field is then empty. */
    var clear = false
        private set
    var clock = 0
        private set
    var team = ""
        private set
    var gens = "none"
        private set
    var endgame = false
        private set
    var spawnedDiamond = 0
        private set
    var spawnedEmerald = 0
        private set
    var spawnedOwnDiamond = 0
        private set
    var spawnedForgeEmerald = 0
        private set
    var diamondTier = 1
        private set
    var emeraldTier = 1
        private set
    var diamondTotal = 0
        private set
    var diamondsSpent = 0
        private set
    var trapsBought = 0
        private set
    var teamChest = 0
        private set
    var upgrades: List<String> = emptyList()
        private set
    var enderChests: List<Held> = emptyList()
        private set
    var inventories: List<Held> = emptyList()
        private set

    /** Null while the server has hotbars switched off. */
    var hotbars: List<Hotbar>? = null
        private set

    /** The message without the clock, to tell whether anything actually changed. */
    internal var content = ""
        private set

    companion object {
        /** Returns null for anything that isn't a version 1 team or clear message. */
        fun parse(json: String): TeamMessage? =
            try {
                read(JsonParser().parse(json).asJsonObject)
            } catch (e: RuntimeException) {
                null
            }

        private fun read(root: JsonObject): TeamMessage? {
            if (root.int("v") != 1) return null
            val message = TeamMessage()
            when (root.string("type", "")) {
                "clear" -> return message.also { it.clear = true }
                "team" -> {}
                else -> return null
            }

            message.clock = root.int("t")
            message.team = root.string("team", "")
            message.gens = root.string("gens", "none")
            message.endgame = root.flag("endgame")

            val spawned = root.obj("spawned")
            message.spawnedDiamond = spawned.int("diamond")
            message.spawnedEmerald = spawned.int("emerald")
            message.spawnedOwnDiamond = spawned.int("ownDiamond")
            message.spawnedForgeEmerald = spawned.int("forgeEmerald")

            val tier = root.obj("tier")
            message.diamondTier = tier.int("diamond")
            message.emeraldTier = tier.int("emerald")

            val diamonds = root.obj("diamonds")
            message.diamondTotal = diamonds.int("total")
            message.teamChest = diamonds.int("teamChest")
            val upgrades = diamonds.obj("upgrades")
            message.diamondsSpent = upgrades.int("spent")
            message.trapsBought = upgrades.int("traps")
            message.upgrades = upgrades.array("names").map { it.asString }
            message.enderChests = held(diamonds.array("enderChests"))
            message.inventories = held(diamonds.array("inventories"))

            if (root.has("hotbars")) {
                message.hotbars = root.array("hotbars").map { hotbar(it.asJsonObject) }
            }

            root.remove("t")
            message.content = root.toString()
            return message
        }

        private fun hotbar(json: JsonObject): Hotbar {
            val array = json.array("slots")
            val slots = Array(9) { i ->
                val element = if (i < array.size()) array.get(i) else null
                if (element == null || !element.isJsonObject) null
                else element.asJsonObject.let { Slot(it.string("id", ""), it.int("n"), it.int("d"), it.flag("e")) }
            }
            return Hotbar(json.string("name", "?"), json.int("held"), slots)
        }

        private fun held(array: JsonArray): List<Held> =
            array.map { it.asJsonObject }.map { Held(it.string("name", "?"), it.int("n")) }

        private fun JsonObject.int(key: String): Int = if (has(key)) get(key).asInt else 0

        private fun JsonObject.flag(key: String): Boolean = has(key) && get(key).asBoolean

        private fun JsonObject.string(key: String, fallback: String): String =
            if (has(key)) get(key).asString else fallback

        private fun JsonObject.obj(key: String): JsonObject = if (has(key)) get(key).asJsonObject else JsonObject()

        private fun JsonObject.array(key: String): JsonArray = if (has(key)) get(key).asJsonArray else JsonArray()
    }
}
