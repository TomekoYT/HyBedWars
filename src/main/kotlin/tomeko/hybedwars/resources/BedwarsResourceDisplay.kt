package tomeko.hybedwars.resources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
//? if ornithe {
import net.minecraft.init.Items
import net.minecraft.item.Item
//?} else {
/*import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
*///?}
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.NodeRow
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
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants

class BedwarsResourceDisplay
: Hud("${Constants.MOD_ID}_bedwars_resource_display.json", "BedWars Resource Display", Category.COMBAT)
{
    companion object {
        //? if !forge {
        fun register() {
            HudManager.register(BedwarsResourceDisplay(), Constants.MOD_ID, Constants.MOD_ICON)
        }
        //?}

        private fun iron(): Item =
        //? if 1.8.9 {
        Items.iron_ingot
            //?} else {
            /*Items.IRON_INGOT
        *///?}

        private fun gold(): Item =
        //? if 1.8.9 {
        Items.gold_ingot
            //?} else {
            /*Items.GOLD_INGOT
        *///?}

        private fun diamond(): Item =
        //? if 1.8.9 {
        Items.diamond
            //?} else {
            /*Items.DIAMOND
        *///?}

        private fun emerald(): Item =
        //? if 1.8.9 {
        Items.emerald
            //?} else {
            /*Items.EMERALD
        *///?}

        private fun items(): List<Item> = listOf(iron(), gold(), diamond(), emerald())

        //? if !forge {
        private const val SUBCATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_FORMATTING = "Formatting"

        private const val ICON_SIZE = 16f

        //?}
    }

    @Switch(
        title =
            "Show Iron",
        description = "Show iron counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showIron = true

    @Switch(
        title =
            "Show Gold",
        description = "Show gold counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showGold = true

    @Switch(
        title =
            "Show Diamond",
        description = "Show diamond counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showDiamond = true

    @Switch(
        title =
            "Show Emerald",
        description = "Show emerald counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showEmerald = true

    @Switch(
        title =
            "Show Inventory",
        description = "Show inventory counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showInventory = true

    @Switch(
        title =
            "Show Ender Chest",
        description = "Show ender chest counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showEnderChest = true

    @Switch(
        title =
            "Show Total",
        description = "Show (inventory + ender chest) counter",
        //? if !forge {
        subcategory = SUBCATEGORY_GENERAL
        //?}
    )
    var showTotal = true

    @Dropdown(
        title =
            "Mode",
        description = "Change display mode",
        options = ["Vertical", "Horizontal"],
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var mode = 0

    @Slider(
        title =
            "Counters Padding",
        description = "Change spacing between the counters",
        min = 0f,
        max = 10f,
        //? if !forge {
        step = 0.1f,
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var countersPadding = 5f

    @Slider(
        title =
            "Icon Padding",
        description = "Change spacing between the icon and the text",
        min = 0f,
        max = 10f,
        //? if !forge {
        step = 0.1f,
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var iconPadding = 5f

    @Dropdown(
        title =
            "Total Side",
        description = "Change side of the total counter display",
        options = ["Left", "Right"],
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var totalSide = 1

    @Dropdown(
        title =
            "Icon Side",
        description = "Change side of the icons",
        options = ["Left", "Right"],
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var iconSide = 0

    @Dropdown(
        title =
            "Padding Side",
        description = "Change padding side of the display in vertical mode",
        options = ["Left", "Middle", "Right"],
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var paddingSide = 0

    @Switch(
        title =
            "Compact Numbers",
        description = "Don't show unnecessary 0's when either inventory or ender chest counter equal to zero",
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var compactNumbers = true

    @Switch(
        title =
            "Hide When Zero",
        description = "Hide items with both inventory and ender chest counters equal to zero",
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var hideWhenZero = false

    @Switch(
        title =
            "Show In Lobby",
        description = "Show in Hypixel BedWars lobby",
        //? if !forge {
        subcategory = SUBCATEGORY_FORMATTING
        //?}
    )
    var showInLobby = true


    private fun amounts(item: Item): Pair<Int, Int> =
        (ItemTracker.inventory[item] ?: 0) to (ItemTracker.enderChest[item] ?: 0)

    private fun showItem(item: Item, inventoryAmount: Int, enderChestAmount: Int): Boolean =
        (!hideWhenZero ||
                (showTotal && inventoryAmount + enderChestAmount > 0) ||
                (showInventory && inventoryAmount > 0) ||
                (showEnderChest && enderChestAmount > 0)) &&
                when (item) {
                    iron() -> showIron
                    gold() -> showGold
                    diamond() -> showDiamond
                    emerald() -> showEmerald
                    else -> false
                }

    private fun getText(item: Item, inventoryAmount: Int, enderChestAmount: Int): String {
        fun StringBuilder.appendAmount(amount: String) =
            apply {
                this.append(if (this.isNotEmpty()) " " else "")
                this.append(amount)
            }

        fun StringBuilder.appendTotal() =
            if (showInventory || showEnderChest) {
                this.appendAmount("(${inventoryAmount + enderChestAmount})")
            } else {
                append("${inventoryAmount + enderChestAmount}")
            }

        val totalOnly = !(showInventory || showEnderChest)

        val shouldShowFull = !compactNumbers || enderChestAmount != 0

        val text = StringBuilder()
        if ((shouldShowFull || totalOnly) && totalSide == 0 && showTotal) {
            text.appendTotal()
        }

        if (showInventory) {
            text.appendAmount(inventoryAmount.toString())

            if (showEnderChest && shouldShowFull) {
                text.append(" +")
            }
        }

        if (showEnderChest && (shouldShowFull || !showInventory)) {
            text.appendAmount(enderChestAmount.toString())
        }

        if ((shouldShowFull || totalOnly) && totalSide == 1 && showTotal) {
            text.appendTotal()
        }

        text.append(" ")

        return text.toString()
    }

    private class Entry(val item: Item, val text: String)

    private var entriesState: MutableState<List<Entry>> = mutableStateOf(emptyList())

    private fun entries(editing: Boolean): List<Entry> {
        if (!editing
            && !HyBedWarsConfig.debugModeEnabled
            && (!LocationPackets.inBedwars || (!showInLobby && LocationPackets.inLobby))
        ) return emptyList()

        return items().mapNotNull { item ->
            val (inventoryAmount, enderChestAmount) = amounts(item)

            if (!showItem(item, inventoryAmount, enderChestAmount)) null
            else Entry(item, getText(item, inventoryAmount, enderChestAmount).trimEnd())
        }
    }

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "Iron, gold, diamonds and emeralds counter display in Hypixel BedWars."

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
        val gap = countersPadding * scale

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            if (mode == 1) {
                NodeRow(gap = gap) {
                    for (entry in entries) ResourceEntry(entry, color, shadow, scale)
                }
            } else {
                val widths = entries.map { entryWidth(it, scale) }
                val maxWidth = widths.maxOrNull() ?: 0f

                NodeColumn(gap = gap) {
                    for ((i, entry) in entries.withIndex()) {
                        val offsetX = when (paddingSide) {
                            1 -> (maxWidth - widths[i]) / 2f
                            2 -> maxWidth - widths[i]
                            else -> 0f
                        }
                        NodeBox(modifier = PolyModifier.size(maxWidth, ICON_SIZE * scale)) {
                            NodeBox(modifier = PolyModifier.absoluteAt(offsetX, 0f)) {
                                ResourceEntry(entry, color, shadow, scale)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun entryWidth(entry: Entry, scale: Float): Float =
        McFontQueue.measureTextWidth(entry.text, scale) + (iconPadding + ICON_SIZE) * scale

    @Composable
    private fun ResourceEntry(entry: Entry, color: PolyColor, shadow: Boolean, scale: Float) {
        NodeRow(gap = iconPadding * scale) {
            if (iconSide == 1) {
                ResourceText(entry.text, color, shadow, scale)
                NodeMcItemIcon(entry.item, ICON_SIZE * scale)
            } else {
                NodeMcItemIcon(entry.item, ICON_SIZE * scale)
                ResourceText(entry.text, color, shadow, scale)
            }
        }
    }

    @Composable
    private fun ResourceText(text: String, color: PolyColor, shadow: Boolean, scale: Float) {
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

    override fun clone(): Hud = (super.clone() as BedwarsResourceDisplay).also {
        it.entriesState = mutableStateOf(entriesState.value)
    }
}