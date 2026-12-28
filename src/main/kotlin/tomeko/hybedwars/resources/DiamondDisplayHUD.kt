package tomeko.hybedwars.resources

//? if 1.8.9 {
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import tomeko.hybedwars.compmc.TeamMessage
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants

class DiamondDisplayHUD : Hud("${Constants.MOD_ID}_diamonds_display.json", "BedWars Diamond Display (CompMC only)", Category.COMBAT) {
    companion object {
        fun register() {
            HudManager.register(DiamondDisplayHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }

        private const val SUBCATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_FORMATTING = "Formatting"
    }

    private class Line(val label: String, val value: String, val heading: Boolean = false, val detail: Boolean = false)

    @Switch(
        title = "Show Who Has Them",
        description = "List each teammate's ender chest and inventory diamonds. Off shows one sum for each.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var showPlayers = true

    @Switch(
        title = "Hide Empty Places",
        description = "Leave out places holding no diamonds.",
        subcategory = SUBCATEGORY_GENERAL
    )
    var hideEmpty = false

    @Color(title = "Heading Color", subcategory = SUBCATEGORY_FORMATTING)
    var headingColor: PolyColor = PolyColor(0xFF55FFFF.toInt())

    @Color(title = "Label Color", subcategory = SUBCATEGORY_FORMATTING)
    var labelColor: PolyColor = PolyColor(0xFFFFFFFF.toInt())

    @Color(title = "Number Color", subcategory = SUBCATEGORY_FORMATTING)
    var numberColor: PolyColor = PolyColor(0xFF55FFFF.toInt())

    @Color(title = "Player Color", subcategory = SUBCATEGORY_FORMATTING)
    var playerColor: PolyColor = PolyColor(0xFFAAAAAA.toInt())

    private fun build(
        total: Int, spent: Int, traps: Int, teamChest: Int,
        enderChests: List<Pair<String, Int>>, inventories: List<Pair<String, Int>>
    ): List<Line> = buildList {
        add(Line("Diamonds:", total.toString(), heading = true))

        fun place(label: String, amount: Int, extra: String = "") {
            if (!hideEmpty || amount > 0) add(Line("$label:", "$amount$extra"))
        }

        fun players(label: String, held: List<Pair<String, Int>>) {
            place(label, held.sumOf { it.second })
            if (showPlayers) held.forEach { add(Line("  ${it.first}", it.second.toString(), detail = true)) }
        }

        place("Upgrades", spent, if (traps > 0) " ($traps ${if (traps == 1) "trap" else "traps"})" else "")
        place("Team Chest", teamChest)
        players("Ender Chests", enderChests)
        players("Inventories", inventories)
    }

    private fun lines(editing: Boolean): List<Line> {
        val data = LocationPackets.compMCData
        if (data != null) {
            fun pairs(held: List<TeamMessage.Held>) = held.map { it.name to it.count }
            return build(
                data.diamondTotal, data.diamondsSpent, data.trapsBought, data.teamChest,
                pairs(data.enderChests), pairs(data.inventories)
            )
        }
        return if (editing) build(23, 10, 1, 4, listOf("Foo" to 3), listOf("Bar" to 6)) else emptyList()
    }

    private var linesState: MutableState<List<Line>> = mutableStateOf(emptyList())

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "Your team's diamonds: spent on upgrades, in chests and held."

    override fun update(): Boolean {
        linesState.value = lines(!isReal || HudManager.isEditing)
        return true
    }

    override fun updateFrequency(): Long = 200_000_000L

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
        val space = McFontQueue.measureTextWidth(" ", scale)

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            NodeColumn(gap = 0f) {
                for (line in lines) {
                    val color = if (line.heading) headingColor else if (line.detail) playerColor else labelColor
                    NodeRow(gap = space) {
                        NodeMcText(line.label, color = color, shadow = shadow, scale = scale)
                        NodeMcText(line.value, color = numberColor, shadow = shadow, scale = scale)
                    }
                }
            }
        }
    }

    override fun minimumSize(): Pair<Float, Float> =
        (padLeft + padRight + 2f) to (padTop + padBottom + 2f)

    override fun defaultPosition(): Pair<Float, Float> = 5f to 150f
    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as DiamondDisplayHUD).also {
        it.linesState = mutableStateOf(linesState.value)
    }
}
//?}
