package tomeko.hybedwars.location

//? if forge {
/*import cc.polyfrost.oneconfig.config.annotations.Exclude
import cc.polyfrost.oneconfig.hud.SingleTextHud
*///?} else {
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import org.polyfrost.oneconfig.api.hud.v1.TextRun
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
//?}
import tomeko.hybedwars.utils.Constants

/**
 * Single line "Label: value" HUD used by the height limit, map and mode HUDs.
 * Hidden outside BedWars and whenever [value] has nothing to show.
 * On Fabric and Ornithe this is OneConfig's own TextHud, so it follows all of the HUD's text settings
 * like OneConfig's other text HUDs and gets a live preview card in the HUD editor.
 */
abstract class BedwarsTextHud(
    id: String,
    hudTitle: String,
    defaultLabel: String,
    hudDescription: String
)
//? if forge {
/*: SingleTextHud(defaultLabel, false)
*///?} else {
    : TextHud("${Constants.MOD_ID}_$id.json", hudTitle, Category.INFO, "$defaultLabel: ")
//?}
{
    //? if forge {
    /*@Exclude
    *///?}
    companion object {
        //? if !forge {
        const val CATEGORY_GENERAL = "General"
        const val SUBCATEGORY_OPTIONS = "Options"
        //?}

        // Same colors as Minecraft's §a, §e and §c
        //? if forge
        //@Exclude
        const val COLOR_GOOD = 0xFF55FF55.toInt()
        //? if forge
        //@Exclude
        const val COLOR_WARN = 0xFFFFFF55.toInt()
        //? if forge
        //@Exclude
        const val COLOR_BAD = 0xFFFF5555.toInt()

        private fun colorCode(color: Int?): String = when (color) {
            COLOR_GOOD -> "§a"
            COLOR_WARN -> "§e"
            COLOR_BAD -> "§c"
            else -> ""
        }
    }

    /**
     * Text after the label. When [example] is true (HUD editor, preview card) return a sample if there's no real data.
     * Return null to hide the HUD.
     */
    protected abstract fun value(example: Boolean): String?

    /** ARGB color for the value, or null to use the normal text color. */
    protected open fun valueColor(example: Boolean): Int? = null

    //? if forge {
    /*override fun getText(example: Boolean): String {
        val text = value(example) ?: return ""
        return colorCode(valueColor(example)) + text
    }

    override fun shouldShow(): Boolean =
        super.shouldShow() && BedwarsInfo.active && value(false) != null
    *///?} else {
    // False hides the whole HUD, background included
    private var visibleState: MutableState<Boolean> = mutableStateOf(true)

    // The value and its color from the last update, null color means the normal text color
    private var currentValue: String? = null
    private var currentColor: Int? = null

    override val description: String = hudDescription

    // The preview card uses an instance that isn't "real", so it always gets sample values
    private val example: Boolean
        get() = !isReal || HudManager.isEditing

    override fun getText(): String? = currentValue

    // A colored value is its own run, so TextHud still draws it with the HUD's font, weight and shadow settings
    @OptIn(ExperimentalOneConfigUiApi::class)
    override fun getTextRuns(): List<TextRun>? {
        val value = currentValue ?: return null
        val color = currentColor ?: return null
        return listOf(TextRun(value, PolyColor(color)))
    }

    override fun update(): Boolean {
        val example = example
        val value = if (example || BedwarsInfo.active) value(example) else null
        currentValue = value
        currentColor = if (value != null) valueColor(example) else null
        visibleState.value = value != null
        return super.update()
    }

    // The height limit changes as you move, 20 times a second keeps it in step
    override fun updateFrequency(): Long = 50_000_000L

    override fun hasBackground(): Boolean = visibleState.value

    @Composable
    override fun Content() {
        if (visibleState.value) super.Content()
    }

    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as BedwarsTextHud).also {
        it.visibleState = mutableStateOf(visibleState.value)
    }
    //?}
}
