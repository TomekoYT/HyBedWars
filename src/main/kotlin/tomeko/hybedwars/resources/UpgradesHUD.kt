package tomeko.hybedwars.resources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.minecraft.mc.NodeMcItemIcon
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
//? if ornithe {
import net.minecraft.init.Items
import net.minecraft.item.Item
import net.minecraft.util.IChatComponent as Component
import tomeko.hybedwars.event.ClientReceiveMessageEvents
import tomeko.hybedwars.event.ClientTickEvents
//?} else {
/*import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
*///?}
import tomeko.hybedwars.compmc.CompMCNames
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants
import tomeko.hybedwars.utils.removeFormatting
import java.util.Locale

private val COLOR_ARGB = intArrayOf(
    0xFF000000.toInt(), 0xFF0000AA.toInt(), 0xFF00AA00.toInt(), 0xFF00AAAA.toInt(),
    0xFFAA0000.toInt(), 0xFFAA00AA.toInt(), 0xFFFFAA00.toInt(), 0xFFAAAAAA.toInt(),
    0xFF555555.toInt(), 0xFF5555FF.toInt(), 0xFF55FF55.toInt(), 0xFF55FFFF.toInt(),
    0xFFFF5555.toInt(), 0xFFFF55FF.toInt(), 0xFFFFFF55.toInt(), 0xFFFFFFFF.toInt()
)

private val GRAY_ARGB = COLOR_ARGB[7]

class UpgradesLine(
    val kind: Kind,
    val text: String = "",
    val level: String? = null,
    val cost: Int? = null,
    val owned: Boolean = true
) {
    enum class Kind { HEADING, ENTRY, BLANK }
}

class BedwarsUpgradesService {
    private var sharpSwords = 0
    private var reinforcedArmor = 0
    private var maniacMiner = 0
    private var cushionedBoots = 0
    private var forgeLevel = 0
    private var healPool = false
    private var deadShot = 0
    private val activeTraps = ArrayList<String>()
    private var otherUpgrades = emptyList<String>()
    private var trapsBought = 0

    companion object {
        private val FORGE_LEVELS = arrayOf("", "Iron Forge", "Golden Forge", "Emerald Forge", "Molten Forge")

        private val SOLO_DOUBLES_COSTS = mapOf(
            "Sharpened Swords" to intArrayOf(4),
            "Reinforced Armor" to intArrayOf(2, 4, 8, 16),
            "Maniac Miner" to intArrayOf(2, 4),
            "Cushioned Boots" to intArrayOf(1, 2),
            "Forge" to intArrayOf(2, 4, 6, 8),
            "Heal Pool" to intArrayOf(1),
            "Deadshot" to intArrayOf(3, 5, 7, 10)
        )

        private val TEAM_COSTS = mapOf(
            "Sharpened Swords" to intArrayOf(8),
            "Reinforced Armor" to intArrayOf(5, 10, 20, 30),
            "Maniac Miner" to intArrayOf(4, 6),
            "Cushioned Boots" to intArrayOf(2, 4),
            "Forge" to intArrayOf(4, 8, 12, 16),
            "Heal Pool" to intArrayOf(3),
            "Deadshot" to intArrayOf(3, 5, 7, 10)
        )

        private val TRAP_COSTS = intArrayOf(1, 2, 4)

        private val PLAYER_CHAT = Regex("^(?:\\[.*?\\]\\s*)*(\\w{3,16})(?::| ») .*$")
        private val TRAP_SET_OFF = Regex("^(.+?)\\s+Trap was set off!$", RegexOption.IGNORE_CASE)
        private val TRAP_REMOVED = Regex("^Removed\\s+(.+?)\\s+Trap from the queue!$", RegexOption.IGNORE_CASE)

        // Lucky Blocks mode: "<player> unlocked <upgrade or trap>". Anchored so it can't
        // match things like ">> Achievement Unlocked: ... <<".
        private val LUCKY_UNLOCK = Regex("^\\w{1,16} unlocked (.+)$")

        /** Every upgrade the HUD can list, in the default order. All forge tiers share the "Forge" slot. */
        val UPGRADES = listOf(
            "Sharpened Swords",
            "Reinforced Armor",
            "Maniac Miner",
            "Cushioned Boots",
            "Forge",
            "Heal Pool",
            "Deadshot"
        )

        fun isStartMessage(message: String): Boolean =
            message.contains("Protect your bed and destroy the enemy beds.")
                    && !message.contains(":")
                    && !message.contains("SHOUT")

        fun isCountdownMessage(message: String): Boolean =
            message.startsWith("The game starts in ") && message.contains(" seconds!")

        private fun isPlayerChat(message: String): Boolean = PLAYER_CHAT.matches(message)

        fun isPurchaseMessage(message: String): Boolean =
            !isPlayerChat(message) && message.lowercase(Locale.ROOT).contains("purchased")

        fun isUnlockMessage(message: String): Boolean =
            !isPlayerChat(message) && LUCKY_UNLOCK.matches(message)

        fun isTrapSignalMessage(message: String): Boolean {
            if (isPlayerChat(message)) return false
            val lower = message.lowercase(Locale.ROOT)
            return lower.contains("trap was set off!")
                    || lower.contains("reveal trap set off")
                    || (lower.contains("removed") && lower.contains("trap from the queue"))
        }

        fun example(): BedwarsUpgradesService = BedwarsUpgradesService().also {
            it.sharpSwords = 2
            it.reinforcedArmor = 3
            it.healPool = true
            it.activeTraps.add("Counter-Offensive Trap")
            it.activeTraps.add("Blindness Trap")
        }
    }

    @Synchronized
    fun reset() {
        sharpSwords = 0
        reinforcedArmor = 0
        maniacMiner = 0
        cushionedBoots = 0
        forgeLevel = 0
        healPool = false
        deadShot = 0
        activeTraps.clear()
        otherUpgrades = emptyList()
        trapsBought = 0
    }

    @Synchronized
    fun applyChannel(names: List<String>, traps: Int) {
        val owned = CompMCNames.upgrades(names)
        sharpSwords = owned.sharpness
        reinforcedArmor = owned.protection
        maniacMiner = owned.maniacMiner
        cushionedBoots = owned.cushionedBoots
        forgeLevel = owned.forge
        healPool = owned.healPool
        otherUpgrades = owned.other.toList()
        trapsBought = traps
    }

    @Synchronized
    fun processPurchaseMessage(message: String) {
        val cleaned = message.removeFormatting().trim()
        val rawItem = when {
            isPurchaseMessage(cleaned) -> cleaned.split("purchased").getOrNull(1) ?: return
            isUnlockMessage(cleaned) -> LUCKY_UNLOCK.matchEntire(cleaned)?.groupValues?.get(1) ?: return
            else -> return
        }

        val item = rawItem
            .trim { it.isWhitespace() || it == '"' || it == '\'' || it == '`' }
            .trimEnd('.', '!', '?')
            .trim()
        val lower = item.lowercase(Locale.ROOT)

        when {
            lower.contains("trap") -> activeTraps.add(item)
            lower.startsWith("sharpened swords") -> sharpSwords = maxOf(sharpSwords, extractLevel(item))
            lower.startsWith("reinforced armor") -> reinforcedArmor = maxOf(reinforcedArmor, extractLevel(item))
            lower.startsWith("maniac miner") -> maniacMiner = maxOf(maniacMiner, extractLevel(item))
            lower.startsWith("cushioned boots") -> cushionedBoots = maxOf(cushionedBoots, extractLevel(item))
            lower.startsWith("heal pool") -> healPool = true
            lower.startsWith("deadshot") -> deadShot = maxOf(deadShot, extractLevel(item))
            else -> {
                for (i in 1 until FORGE_LEVELS.size) {
                    if (item.equals(FORGE_LEVELS[i], ignoreCase = true)) {
                        forgeLevel = maxOf(forgeLevel, i)
                        return
                    }
                }
            }
        }
    }

    @Synchronized
    fun processTrapTriggeredMessage(message: String) {
        val cleaned = message.removeFormatting().trim()

        TRAP_SET_OFF.matchEntire(cleaned)?.let {
            removeTrapFromQueue(it.groupValues[1].trim() + " Trap")
            return
        }

        if (cleaned.lowercase(Locale.ROOT).contains("reveal trap set off")) {
            removeTrapFromQueue("Reveal Trap")
            return
        }

        TRAP_REMOVED.matchEntire(cleaned)?.let {
            removeTrapFromQueue(it.groupValues[1].trim() + " Trap")
        }
    }

    private fun removeTrapFromQueue(trapName: String) {
        val index = activeTraps.indexOfFirst { it.equals(trapName, ignoreCase = true) }
        if (index >= 0) activeTraps.removeAt(index)
    }

    private fun extractLevel(item: String): Int =
        when (val last = item.trim().substringAfterLast(' ')) {
            "I" -> 1
            "II" -> 2
            "III" -> 3
            "IV" -> 4
            else -> last.toIntOrNull()?.takeIf { it > 0 } ?: 1
        }

    @Synchronized
    fun getDisplayLines(
        shortNames: Boolean,
        romanNumerals: Boolean,
        upgradeOrder: List<String> = UPGRADES,
        showCounts: Boolean = false,
        hideWhenNone: Boolean = false,
        showCosts: Boolean = true,
        showUnbought: Boolean = true,
        teamPrices: Boolean = false
    ): List<UpgradesLine> {
        val lines = ArrayList<UpgradesLine>()
        val costs = if (teamPrices) TEAM_COSTS else SOLO_DOUBLES_COSTS

        fun level(value: Int): String = if (romanNumerals) romanNumeral(value) else value.toString()

        val upgrades = ArrayList<Pair<String, UpgradesLine>>()
        fun add(slot: String, text: String, tier: Int, level: String? = null) {
            if (tier == 0 && (!showUnbought || slot == "Deadshot")) return

            val cost = if (showCosts) costs[slot]?.getOrNull(tier) else null
            upgrades.add(slot to UpgradesLine(UpgradesLine.Kind.ENTRY, text, level, cost, tier > 0))
        }

        add("Sharpened Swords", shortName("Sharpened Swords", shortNames), sharpSwords,
            if (sharpSwords >= 2) level(sharpSwords) else null
        )
        add("Reinforced Armor", shortName("Reinforced Armor", shortNames), reinforcedArmor,
            if (reinforcedArmor > 0) level(reinforcedArmor) else null
        )
        add("Maniac Miner", shortName("Maniac Miner", shortNames), maniacMiner,
            if (maniacMiner > 0) level(maniacMiner) else null
        )
        add("Cushioned Boots", shortName("Cushioned Boots", shortNames), cushionedBoots,
            if (cushionedBoots > 0) level(cushionedBoots) else null
        )

        val forge = forgeLevel.coerceIn(0, FORGE_LEVELS.size - 1)
        add("Forge", if (forge > 0) FORGE_LEVELS[forge] else "Forge", forge)

        add("Heal Pool", "Heal Pool", if (healPool) 1 else 0)

        add("Deadshot", "Deadshot", deadShot, if (deadShot > 0) level(deadShot) else null)

        fun orderOf(slot: String): Int {
            val index = upgradeOrder.indexOf(slot)
            val default = UPGRADES.indexOf(slot)
            return if (index >= 0) index else upgradeOrder.size + if (default >= 0) default else UPGRADES.size
        }
        upgrades.sortBy { orderOf(it.first) }
        for (name in otherUpgrades) upgrades.add(name to UpgradesLine(UpgradesLine.Kind.ENTRY, name))

        val showUpgrades = upgrades.isNotEmpty() || !hideWhenNone
        val showTraps = activeTraps.isNotEmpty() || trapsBought > 0 || !hideWhenNone

        if (showUpgrades) {
            lines.add(heading("Upgrades:", upgrades.count { it.second.owned }, showCounts))
            upgrades.mapTo(lines) { it.second }

            if (upgrades.isEmpty()) {
                lines.add(UpgradesLine(UpgradesLine.Kind.ENTRY, "None"))
            }
        }

        if (showUpgrades && showTraps) {
            lines.add(UpgradesLine(UpgradesLine.Kind.BLANK))
        }

        if (showTraps) {
            lines.add(heading("Traps:", activeTraps.size, showCounts))

            if (activeTraps.isEmpty()) {
                lines.add(UpgradesLine(UpgradesLine.Kind.ENTRY, if (trapsBought > 0) "Bought: $trapsBought" else "None"))
            } else {
                for (trap in activeTraps) {
                    lines.add(UpgradesLine(UpgradesLine.Kind.ENTRY, if (shortNames) shortTrapName(trap) else trap))
                }
            }

            val nextTrapCost = TRAP_COSTS.getOrNull(activeTraps.size)
            if (showCosts && nextTrapCost != null) {
                lines.add(UpgradesLine(UpgradesLine.Kind.ENTRY, "Next Trap", cost = nextTrapCost, owned = false))
            }
        }

        return lines
    }

    private fun heading(text: String, count: Int, showCount: Boolean): UpgradesLine =
        UpgradesLine(UpgradesLine.Kind.HEADING, text, if (showCount && count > 0) "($count)" else null)

    private fun shortName(fullName: String, short: Boolean): String {
        if (!short) return fullName
        return when (fullName) {
            "Sharpened Swords" -> "Sharp"
            "Reinforced Armor" -> "Prot"
            "Cushioned Boots" -> "FF"
            "Maniac Miner" -> "Haste"
            else -> fullName
        }
    }

    private fun shortTrapName(fullName: String): String {
        var name = fullName
        if (name.lowercase(Locale.ROOT).endsWith(" trap")) {
            name = name.substring(0, name.length - 5).trim()
        }

        return when (name) {
            "Miner Fatigue", "Mining Fatigue" -> "Fatigue"
            "Reveal", "Alarm" -> "Reveal"
            "Counter-Offensive", "Counter Offensive", "Counter Offense" -> "Jump"
            "Blindness" -> "Blind"
            "It's a Trap!", "It's a Trap" -> "Trap"
            else -> {
                val lower = name.lowercase(Locale.ROOT)
                when {
                    lower.contains("fatigue") -> "Fatigue"
                    lower.contains("reveal") || lower.contains("alarm") -> "Reveal"
                    lower.contains("counter") -> "Jump"
                    lower.contains("blind") -> "Blind"
                    else -> name
                }
            }
        }
    }

    private fun romanNumeral(number: Int): String =
        when (number) {
            1 -> "I"
            2 -> "II"
            3 -> "III"
            4 -> "IV"
            else -> number.toString()
        }
}

object BedwarsUpgradesTracker {
    val service = BedwarsUpgradesService()

    private var registered = false
    private var lastServerName: String? = null

    fun register() {
        if (registered) return
        registered = true

        ClientReceiveMessageEvents.GAME.register(::onGameMessage)
        ClientTickEvents.START_CLIENT_TICK.register { tick() }
    }

    val inSession: Boolean
        get() = HyBedWarsConfig.debugModeEnabled || (LocationPackets.inBedwars && LocationPackets.inGame && LocationPackets.showTeamModules)

    private fun onGameMessage(component: Component, fromActionBar: Boolean) {
        if (fromActionBar) return

        handleMessage(
            //? if ornithe {
            component.unformattedText
            //?} else {
            /*component.string
            *///?}
        )
    }

    private fun handleMessage(raw: String) {
        val message = raw.removeFormatting().trim()

        if (BedwarsUpgradesService.isStartMessage(message) || BedwarsUpgradesService.isCountdownMessage(message)) {
            service.reset()
        }

        if (!inSession) return

        if (BedwarsUpgradesService.isPurchaseMessage(message) || BedwarsUpgradesService.isUnlockMessage(message)) {
            service.processPurchaseMessage(message)
        }

        if (BedwarsUpgradesService.isTrapSignalMessage(message)) {
            service.processTrapTriggeredMessage(message)
        }
    }

    private fun tick() {
        if (!inSession) return

        val server = LocationPackets.currentServerName
        if (server != lastServerName) {
            lastServerName = server
            service.reset()
        }

        LocationPackets.compMCData?.let { service.applyChannel(it.upgrades, it.trapsBought) }
    }
}

class UpgradesHUD : Hud("${Constants.MOD_ID}_bedwars_upgrades_traps.json", "BedWars Upgrades & Traps", Category.COMBAT) {
    companion object {
        //? if !forge {
        fun register() {
            BedwarsUpgradesTracker.register()
            HudManager.register(UpgradesHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }

        private const val SUBCATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_FORMATTING = "Formatting"
        //?}

        private fun diamond(): Item =
            //? if 1.8.9 {
            Items.diamond
        //?} else {
        /*Items.DIAMOND
    *///?}
    }

    @Switch(
        title =
            "Short Names",
        description = "Use short names (Sharp, Prot, FF, Haste, etc.)",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var shortNames = false

    @Switch(
        title =
            "Roman Numerals",
        description = "Use Roman numerals (I, II, III, IV) instead of numbers",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var romanNumerals = true

    @Switch(
        title =
            "Show Counts",
        description = "Show how many upgrades and traps you have next to each heading",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showCounts = false

    @Switch(
        title =
            "Show Diamond Costs",
        description = "Show the diamonds needed for the next tier of each upgrade and for the next trap",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showCosts = true

    @Switch(
        title =
            "Show Unbought Upgrades",
        description = "Also list the upgrades you haven't bought yet",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showUnbought = true

    //? if !forge {
    @DraggableList(
        title = "Upgrade Order",
        description = "Drag upgrades into the order they're listed in. Traps are always listed in the order they'll go off.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var upgradeOrder: Array<String> = BedwarsUpgradesService.UPGRADES.toTypedArray()
    //?}

    @Switch(
        title =
            "Hide When None",
        description = "Hide the Upgrades or Traps section when it's empty instead of showing \"None\"",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var hideWhenNone = false

    @Color(
        title = "Heading Color",
        description = "Color for section headings (Upgrades/Traps)",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var headingColor: PolyColor = PolyColor(0xFF55FFFF.toInt())

    @Color(
        title = "Text Color",
        description = "Color for upgrade and trap names",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var entryColor: PolyColor = PolyColor(0xFFFFFFFF.toInt())

    @Color(
        title = "Unbought Color",
        description = "Color for upgrades you haven't bought and the next trap line",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var unboughtColor: PolyColor = PolyColor(0xFFAAAAAA.toInt())

    @Color(
        title = "Cost Color",
        description = "Color for diamond costs",
        subcategory = SUBCATEGORY_FORMATTING
    )
    var costColor: PolyColor = PolyColor(0xFF55FFFF.toInt())

    init {
        BedwarsUpgradesTracker.register()
    }

    private val active: Boolean
        get() = BedwarsUpgradesTracker.inSession

    private val isSoloOrDoubles: Boolean
        get() = LocationPackets.currentMode?.startsWith("BEDWARS_EIGHT") == true

    private fun buildLines(editing: Boolean): List<UpgradesLine> {
        if (active) {
            val lines = linesFor(BedwarsUpgradesTracker.service)
            if (lines.isNotEmpty() || !editing) return lines
        }

        return if (editing) linesFor(BedwarsUpgradesService.example()) else emptyList()
    }

    private fun linesFor(service: BedwarsUpgradesService): List<UpgradesLine> =
        service.getDisplayLines(
            shortNames, romanNumerals, upgradeOrder.asList(), showCounts, hideWhenNone,
            showCosts, showUnbought, !isSoloOrDoubles
        )

    private var linesState: MutableState<List<UpgradesLine>> = mutableStateOf(buildLines(true))

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "Your BedWars team upgrades and traps, and the diamonds needed for the next ones."

    override fun update(): Boolean {
        linesState.value = buildLines(!isReal || HudManager.isEditing)
        return true
    }

    override fun updateFrequency(): Long = 50_000_000L

    override fun setup() {
        super.setup()
        update()
    }

    override fun hasBackground(): Boolean = linesState.value.isNotEmpty()

    @Composable
    override fun Content() {
        val lines = linesState.value
        if (lines.isEmpty()) return

        val scale = textScale
        val shadow = showShadow
        val bodyColor = entryColor
        val levelColor = PolyColor(GRAY_ARGB)
        val lineHeight = McFontQueue.measureTextHeight(scale)
        val spaceWidth = McFontQueue.measureTextWidth(" ", scale)

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            NodeColumn(gap = 0f) {
                for (line in lines) {
                    when (line.kind) {
                        UpgradesLine.Kind.HEADING ->
                            NodeRow(gap = spaceWidth) {
                                NodeMcText("§l" + line.text, color = headingColor, shadow = shadow, scale = scale)
                                if (line.level != null) {
                                    NodeMcText(line.level, color = levelColor, shadow = shadow, scale = scale)
                                }
                            }

                        UpgradesLine.Kind.ENTRY ->
                            NodeRow(gap = spaceWidth) {
                                val nameColor = if (line.owned) bodyColor else unboughtColor
                                NodeMcText(line.text, color = nameColor, shadow = shadow, scale = scale)
                                if (line.level != null) {
                                    NodeMcText(line.level, color = levelColor, shadow = shadow, scale = scale)
                                }
                                if (line.cost != null) {
                                    DiamondCost(line.cost, shadow, scale, lineHeight)
                                }
                            }

                        UpgradesLine.Kind.BLANK ->
                            NodeBox(modifier = PolyModifier.size(1f, lineHeight)) {}
                    }
                }
            }
        }
    }

    @Composable
    private fun DiamondCost(cost: Int, shadow: Boolean, scale: Float, iconSize: Float) {
        NodeRow(gap = scale) {
            NodeMcItemIcon(diamond(), iconSize)
            NodeMcText(cost.toString(), color = costColor, shadow = shadow, scale = scale)
        }
    }

    override fun minimumSize(): Pair<Float, Float> =
        (padLeft + padRight + 2f) to (padTop + padBottom + 2f)

    override fun defaultPosition(): Pair<Float, Float> = 5f to 65f
    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as UpgradesHUD).also {
        it.linesState = mutableStateOf(linesState.value)
        it.upgradeOrder = upgradeOrder.copyOf()
    }
}