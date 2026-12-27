package tomeko.hybedwars.restylers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import net.minecraft.client.Minecraft
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets
import tomeko.hybedwars.utils.Constants
import kotlin.math.floor

// Same colors as Minecraft's §a, §e and §c
private const val COLOR_GOOD = 0xFF55FF55.toInt()
private const val COLOR_WARN = 0xFFFFFF55.toInt()
private const val COLOR_BAD = 0xFFFF5555.toInt()

/** Shows how many blocks are left until the map's build height limit. */
class HeightLimitHUD : TextHud(
    "${Constants.MOD_ID}_height_limit.json",
    "BedWars Height Limit",
    Category.INFO,
    "Height Limit: "
) {
    companion object {
        private const val CATEGORY_GENERAL = "General"
        private const val SUBCATEGORY_OPTIONS = "Options"

        fun register() {
            HudManager.register(HeightLimitHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }
    }

    @Text(
        title = "Text",
        description = "Use {y} for y, {maxY} for height limit y value, {left} for blocks left to height limit",
        category = CATEGORY_GENERAL,
        subcategory = SUBCATEGORY_OPTIONS
    )
    var heightLimitText = "{y}/{maxY} ({left})"

    @Switch(
        title =
            "Color By Distance",
        //? if !forge {
        category = CATEGORY_GENERAL,
        subcategory = SUBCATEGORY_OPTIONS
        //?}
    )
    var colorByDistance = true

    @Switch(
        title = "Show Outside BedWars Game",
        category = CATEGORY_GENERAL,
        subcategory = SUBCATEGORY_OPTIONS
    )
    var showOutsideBedWarsGame = false

    override val description: String = "How many blocks you can still stack before the map's build limit."

    // False hides the whole HUD, background included
    private var visibleState: MutableState<Boolean> = mutableStateOf(true)

    /** The line split around the value, so the value can have its own color. */
    private class ColoredLine(val before: String, val value: String, val after: String, val valueColor: Int)

    // Null when the value uses the normal text color, then TextHud draws the line itself
    private var coloredState: MutableState<ColoredLine?> = mutableStateOf(null)

    // The preview card uses an instance that isn't "real", so it always gets sample values
    private val example: Boolean
        get() = !isReal || HudManager.isEditing

    private fun blocksLeft(example: Boolean): Int? =
        blocksUntilHeightLimit() ?: if (example) 12 else null

    private fun value(example: Boolean): String? {
        val blocks = blocksLeft(example)

        val limitY = maxBuildY() ?: (if (example) 89 else null)

        if (blocks == null || limitY == null) return feetY().toString()

        return heightLimitText
            .replace("{y}", feetY().toString())
            .replace("{maxY}", (if (LocationPackets.onCompMC) limitY - 1 else limitY).toString())
            .replace("{left}", blocks.toString())
    }

    private fun maxBuildY(): Int? {
        if (HyBedWarsConfig.debugModeEnabled) return HyBedWarsConfig.debugModeHeight + 1

        if (LocationPackets.onCompMC) {
            return if (LocationPackets.inGame) HeightLimitData.COMPMC_LIMITS.maxBuild else null
        }

        val map = LocationPackets.currentMapName ?: return null
        return HeightLimitData.getBedwarsLimits(map)?.maxBuild
    }

    private fun feetY(): Int? {
        val mc =
            //? if 1.8.9 {
            Minecraft.getMinecraft()
        //?} else {
        /*Minecraft.getInstance()
        *///?}

        val feetY =
            //? if 1.8.9 {
            floor(mc.thePlayer?.posY ?: return null).toInt()
        //?} else {
        /*floor(mc.player?.y ?: return null).toInt()
        *///?}

        return feetY
    }

    /** How many more blocks the player can stack under themselves before hitting the limit. */
    private fun blocksUntilHeightLimit(): Int? {
        val maxBuild = maxBuildY() ?: return null

        val feetY = feetY() ?: return null
        return (maxBuild - feetY).coerceAtLeast(0)
    }

    private fun valueColor(example: Boolean): Int? {
        if (!colorByDistance) return null
        val blocks = blocksLeft(example) ?: return null

        return when {
            blocks <= 3 -> COLOR_BAD
            blocks <= 10 -> COLOR_WARN
            else -> COLOR_GOOD
        }
    }

    override fun getText(): String? {
        val example = example
        if (!example && !HyBedWarsConfig.debugModeEnabled && !LocationPackets.inBedwars && !showOutsideBedWarsGame) return null
        return value(example)
    }

    override fun update(): Boolean {
        val example = example
        val value =
            if (example || HyBedWarsConfig.debugModeEnabled || LocationPackets.inBedwars || showOutsideBedWarsGame) value(
                example
            ) else null
        visibleState.value = value != null

        // OneConfig's text renderer ignores § color codes, so a colored value is drawn as its own piece
        val color = if (value != null) valueColor(example) else null
        coloredState.value = if (value == null || color == null) null else ColoredLine(
            before = (if (brackets) "[" else "") + prefix,
            value = value,
            after = suffix + (if (brackets) "]" else ""),
            valueColor = color
        )

        return super.update()
    }

    // The height limit changes as you move, 20 times a second keeps it in step
    override fun updateFrequency(): Long = 50_000_000L

    override fun hasBackground(): Boolean = visibleState.value

    @Composable
    override fun Content() {
        if (!visibleState.value) return

        val line = coloredState.value
        // Poppins is drawn by TextHud as one piece of text, so it keeps the normal color
        if (line == null || font != Font.Minecraft) {
            super.Content()
            return
        }

        // Same box as TextHud draws, with the line split into three pieces
        val padInsets = PolyInsets(padLeft, padTop, padRight, padBottom)
        val isStatic = staticWidth && staticW > 0f && staticH > 0f
        val boxModifier =
            if (isStatic) hudBackground().size(staticW, staticH).padding(padInsets)
            else hudBackground().padding(padInsets)

        val baseColor = PolyColor(textColor, textChroma, textChromaSpeed)
        val valueColor = PolyColor(line.valueColor)

        NodeBox(modifier = boxModifier) {
            NodeRow(modifier = if (isStatic) PolyModifier.align(alignment) else PolyModifier) {
                if (line.before.isNotEmpty()) LinePiece(line.before, baseColor)
                LinePiece(line.value, valueColor)
                if (line.after.isNotEmpty()) LinePiece(line.after, baseColor)
            }
        }
    }

    @Composable
    private fun LinePiece(text: String, color: PolyColor) {
        val cased = when (caseType) {
            1 -> text.uppercase()
            2 -> text.lowercase()
            else -> text
        }
        val formatted = buildString {
            if (textBold) append("§l")
            if (textItalic) append("§o")
            if (textUnderline) append("§n")
            append(cased)
        }
        NodeMcText(text = formatted, color = color, shadow = showShadow, scale = textScale)
    }

    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as HeightLimitHUD).also {
        it.visibleState = mutableStateOf(visibleState.value)
        it.coloredState = mutableStateOf(coloredState.value)
    }
}