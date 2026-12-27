package tomeko.hybedwars.timers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
//? if 1.8.9 {
import net.minecraft.init.Blocks
import net.minecraft.init.Items
import net.minecraft.item.Item
import net.minecraft.util.IChatComponent as Component
import tomeko.hybedwars.event.ClientReceiveMessageEvents
//?} else {
/*import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
*///?}
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.absoluteAt
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.minecraft.mc.NodeMcItemIcon
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import tomeko.hybedwars.compmc.GeneratorSchedule
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants
import tomeko.hybedwars.utils.removeFormatting
import java.util.Locale
import kotlin.math.roundToInt

class TimersHUD : Hud("${Constants.MOD_ID}_timers.json", "BedWars Timers", Category.INFO) {
    private data class Entry(val item: Item, val text: String)

    private class Timer(val item: Item, val name: String, val seconds: Long)

    private class Tier(val start: Long, val interval: Long)

    private class Event(val at: Long, val name: String, val item: Item)

    companion object {
        fun register() {
            ensureRegistered()
            HudManager.register(TimersHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }

        private const val SUBCATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_FORMATTING = "Formatting"

        private const val ICON_SIZE = 16f

        //? if 1.8.9 {
        private val DIAMOND: Item get() = Items.diamond
        private val EMERALD: Item get() = Items.emerald
        private val BED: Item get() = Items.bed
        private val DRAGON: Item get() = Item.getItemFromBlock(Blocks.dragon_egg)
        private val BEDROCK: Item get() = Item.getItemFromBlock(Blocks.bedrock)
        //?} else {
        /*private val DIAMOND: Item get() = Items.DIAMOND
        private val EMERALD: Item get() = Items.EMERALD
        private val BED: Item get() = item("red_bed")
        private val DRAGON: Item get() = item("dragon_egg")
        private val BEDROCK: Item get() = item("bedrock")

        private fun item(id: String): Item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id))
        *///?}

        private const val GENERATOR_DELAY = 1L

        private val DIAMOND_TIERS = listOf(Tier(0, 30), Tier(360, 23), Tier(1080, 12))
        private val EMERALD_TIERS_SMALL = listOf(Tier(0, 65), Tier(720, 50), Tier(1440, 35)) // Solo, Doubles
        private val EMERALD_TIERS_BIG = listOf(Tier(0, 56), Tier(720, 40), Tier(1440, 28)) // 3s, 4s

        private val EVENTS by lazy {
            listOf(
                Event(360, "Diamond II", DIAMOND),
                Event(720, "Emerald II", EMERALD),
                Event(1080, "Diamond III", DIAMOND),
                Event(1440, "Emerald III", EMERALD),
                Event(1800, "Bed Gone", BED),
                Event(2400, "Sudden Death", DRAGON),
                Event(3000, "Game End", BEDROCK)
            )
        }

        private val GAME_END = Regex("(?<team>\\w+)\\s+-(\\s+(?:\\[[^]]*]\\s+)?(\\w+)).")
        private val PLAYER_CHAT = Regex("^(?:\\[.*?]\\s*)*\\w{3,16}(?::| » ) .*$")
        private val TEAM_COLOURS = setOf("Red", "Blue", "Green", "Yellow", "Aqua", "White", "Pink", "Gray")

        private var registered = false
        private var startNanos: Long? = null
        private var gameServer: String? = null

        private fun ensureRegistered() {
            if (registered) return
            registered = true

            ClientReceiveMessageEvents.GAME.register(::onGameMessage)
        }

        private fun onGameMessage(component: Component, fromActionBar: Boolean) {
            if (fromActionBar || !LocationPackets.inBedwars || !LocationPackets.inGame) return

            val message =
                //? if 1.8.9 {
                component.unformattedText
                    //?} else {
                    /*component.string
                    *///?}
                    .removeFormatting().trim()

            if (PLAYER_CHAT.matches(message)) return

            if (isStartMessage(message)) {
                startNanos = System.nanoTime()
                gameServer = LocationPackets.currentServerName
            } else if (GAME_END.findAll(message).any { it.groups["team"]?.value in TEAM_COLOURS }) {
                startNanos = null
            }
        }

        private fun isStartMessage(message: String): Boolean =
            (message.contains("Protect your bed and destroy the enemy beds.")
                    || message.contains("Every few seconds brings a new surprise!")) // One Block mode
                    && !message.contains(":")
                    && !message.contains("SHOUT")

        private fun elapsed(): Long? {
            if (LocationPackets.onCompMC) {
                val data = LocationPackets.compMCData ?: return null
                return if (data.gens == "none") null else LocationPackets.compMCClock.toLong()
            }

            val start = startNanos ?: return null
            if (!LocationPackets.inBedwars || !LocationPackets.inGame) return null
            if (LocationPackets.currentServerName != gameServer) return null
            return (System.nanoTime() - start) / 1_000_000_000L
        }

        private fun untilSpawn(tiers: List<Tier>, elapsed: Long): Long {
            val time = elapsed - GENERATOR_DELAY
            val tier = tiers.last { it.start <= time.coerceAtLeast(0L) }
            return tier.interval - (time - tier.start) % tier.interval
        }

        private fun time(seconds: Long): String =
            String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
    }

    @Switch(
        title = "Show Diamond",
        description = "Show the time until the next diamond spawn.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showDiamond = true

    @Switch(
        title = "Show Emerald",
        description = "Show the time until the next emerald spawn.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showEmerald = true

    @Slider(
        title = "Next Events",
        description = "How many upcoming events to show. 0 hides them.",
        min = 0f,
        max = 7f,
        step = 1f,
        subcategory = SUBCATEGORY_GENERAL
    )
    var eventCount = 1f

    @Dropdown(
        title = "Team Mode",
        description = "Emeralds spawn at different speeds depending on the mode.",
        options = ["Solo / Doubles", "3v3v3v3 / 4v4v4v4"],
        subcategory = SUBCATEGORY_GENERAL
    )
    var teamMode = 0

    @Switch(
        title = "Show Icons",
        description = "Show the item icon next to each timer.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showIcons = true

    @Switch(
        title = "Show Names",
        description = "Show the timer name before the time.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showNames = true

    @Slider(
        title = "Timers Padding",
        description = "Change spacing between the timers",
        min = 0f,
        max = 10f,
        step = 0.1f,
        subcategory = SUBCATEGORY_FORMATTING
    )
    var timersPadding = 1f

    @Slider(
        title = "Icon Padding",
        description = "Change spacing between the icon and the text",
        min = 0f,
        max = 10f,
        step = 0.1f,
        subcategory = SUBCATEGORY_FORMATTING
    )
    var iconPadding = 4f

    @Dropdown(
        title = "Icon Side",
        description = "Change side of the icons",
        options = ["Left", "Right"],
        subcategory = SUBCATEGORY_FORMATTING
    )
    var iconSide = 0

    @Dropdown(
        title = "Alignment",
        description = "How timers of different widths line up",
        options = ["Left", "Middle", "Right"],
        subcategory = SUBCATEGORY_FORMATTING
    )
    var timersAlignment = 0

    private var entriesState: MutableState<List<Entry>> = mutableStateOf(emptyList())

    private fun untilCompMCSpawn(gen: GeneratorSchedule.Gen, elapsed: Long): Long {
        val data = LocationPackets.compMCData
        return GeneratorSchedule.of(gen, data?.gens == "solo", data?.endgame == true)
            .secondsUntilDrop(elapsed.toInt()).toLong()
    }

    private fun timers(elapsed: Long): List<Timer> = buildList {
        val compMC = LocationPackets.onCompMC
        if (showDiamond) {
            val left = if (compMC) untilCompMCSpawn(GeneratorSchedule.Gen.DIAMOND, elapsed) else untilSpawn(DIAMOND_TIERS, elapsed)
            add(Timer(DIAMOND, "Diamond", left))
        }
        if (showEmerald) {
            val tiers = if (teamMode == 0) EMERALD_TIERS_SMALL else EMERALD_TIERS_BIG
            val left = if (compMC) untilCompMCSpawn(GeneratorSchedule.Gen.EMERALD, elapsed) else untilSpawn(tiers, elapsed)
            add(Timer(EMERALD, "Emerald", left))
        }
        EVENTS.filter { it.at > elapsed && (!compMC || it.at <= GeneratorSchedule.BED_GONE) }
            .take(eventCount.roundToInt())
            .forEach { add(Timer(it.item, it.name, it.at - elapsed)) }
    }

    private fun entries(editing: Boolean): List<Entry> {
        val elapsed = elapsed() ?: if (editing) 100L else return emptyList()

        return timers(elapsed).map {
            val text = if (showNames) "${it.name}: ${time(it.seconds)}" else time(it.seconds)
            Entry(it.item, text)
        }
    }

    init {
        ensureRegistered()
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "Diamond, emerald and game event timers for Hypixel BedWars."

    override fun update(): Boolean {
        entriesState.value = entries(!isReal || HudManager.isEditing)
        return true
    }

    override fun updateFrequency(): Long = 50_000_000L

    override fun setup() {
        super.setup()
        update()
    }

    override fun hasBackground(): Boolean = entriesState.value.isNotEmpty()

    @Composable
    override fun Content() {
        val entries = entriesState.value
        if (entries.isEmpty()) return

        val scale = textScale
        val color = PolyColor(textColor, textChroma, textChromaSpeed)
        val shadow = showShadow
        val widths = entries.map { entryWidth(it, scale) }
        val maxWidth = widths.maxOrNull() ?: 0f

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            NodeColumn(gap = timersPadding * scale) {
                for ([i, entry] in entries.withIndex()) {
                    val offsetX = when (timersAlignment) {
                        1 -> (maxWidth - widths[i]) / 2f
                        2 -> maxWidth - widths[i]
                        else -> 0f
                    }
                    NodeBox(modifier = PolyModifier.size(maxWidth, ICON_SIZE * scale)) {
                        NodeBox(modifier = PolyModifier.absoluteAt(offsetX, 0f)) {
                            TimerEntry(entry, color, shadow, scale)
                        }
                    }
                }
            }
        }
    }

    private fun entryWidth(entry: Entry, scale: Float): Float =
        McFontQueue.measureTextWidth(entry.text, scale) +
                if (showIcons) (iconPadding + ICON_SIZE) * scale else 0f

    @Composable
    private fun TimerEntry(entry: Entry, color: PolyColor, shadow: Boolean, scale: Float) {
        NodeRow(gap = iconPadding * scale) {
            if (showIcons && iconSide == 0) NodeMcItemIcon(entry.item, ICON_SIZE * scale)
            TimerText(entry.text, color, shadow, scale)
            if (showIcons && iconSide == 1) NodeMcItemIcon(entry.item, ICON_SIZE * scale)
        }
    }

    @Composable
    private fun TimerText(text: String, color: PolyColor, shadow: Boolean, scale: Float) {
        val width = McFontQueue.measureTextWidth(text, scale)
        val height = McFontQueue.measureTextHeight(scale)

        NodeBox(modifier = PolyModifier.size(width, ICON_SIZE * scale)) {
            NodeMcText(
                text,
                color = color,
                shadow = shadow,
                scale = scale,
                modifier = PolyModifier.absoluteAt(0f, (ICON_SIZE * scale - height) / 2f)
            )
        }
    }

    override fun minimumSize(): Pair<Float, Float> =
        (padLeft + padRight + 2f) to (padTop + padBottom + 2f)

    override fun defaultPosition(): Pair<Float, Float> = 0f to 0f
    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as TimersHUD).also {
        it.entriesState = mutableStateOf(entriesState.value)
    }
}