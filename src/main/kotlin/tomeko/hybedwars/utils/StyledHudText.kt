//? if !forge {
@file:OptIn(ExperimentalOneConfigUiApi::class)

package tomeko.hybedwars.utils

import androidx.compose.runtime.Composable
import org.polyfrost.compose.composables.PolyBox
import org.polyfrost.compose.composables.PolyCanvas
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.compose.render.PolyFont
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.TextRun
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import kotlin.math.roundToInt

// Same sizes OneConfig's own text HUDs use
private const val POPPINS_SIZE = 8f
private const val LINE_GAP = 2f

/** Fraction of the leftover width to put before a line: 0 left, 0.5 centered, 1 right. */
fun horizontalFraction(align: PolyAlign): Float = when (align) {
    PolyAlign.Top, PolyAlign.Center, PolyAlign.Bottom -> 0.5f
    PolyAlign.TopRight, PolyAlign.Right, PolyAlign.BottomRight -> 1f
    else -> 0f
}

val Hud.hasStaticSize: Boolean
    get() = staticWidth && staticW > 0f && staticH > 0f

/**
 * How lines line up inside this HUD. With a static size it's the HUD's content alignment,
 * otherwise it follows the side of the screen the HUD grows from, like OneConfig's own HUDs.
 */
val Hud.textAlignFraction: Float
    get() = horizontalFraction(if (hasStaticSize) alignment else effectiveGrowthAnchor.toAlign() ?: PolyAlign.TopLeft)

/** One laid out line, measured with the HUD's text settings. */
class StyledLine internal constructor(internal val pieces: List<Piece>, val width: Float) {
    internal class Piece(val text: String, val color: PolyColor?, val font: PolyFont?, val underline: Boolean, val x: Float, val width: Float)
}

/**
 * A HUD's text settings (font, weight, bold/italic/underline, case, color, shadow) read once.
 * Build it inside a composable so the HUD redraws when any of them change.
 */
class HudTextStyle(hud: Hud) {
    val scale: Float = hud.textScale
    val color: PolyColor = PolyColor(hud.textColor, hud.textChroma, hud.textChromaSpeed)
    val shadow: PolyColor? = if (hud.showShadow) PolyColor(hud.shadowColor, hud.shadowChroma, hud.shadowChromaSpeed) else null
    private val fullShadow = hud.fullShadow
    private val shadowX = hud.shadowOffsetX
    private val shadowY = hud.shadowOffsetY
    private val bold = hud.textBold
    private val italic = hud.textItalic
    private val underline = hud.textUnderline
    private val case = hud.caseType
    private val poppinsName: String? = if (hud.font == Font.Poppins) hud.getPoppinsFontName() else null
    private val baseFont: PolyFont? = poppinsName?.let { PolyFont(it, POPPINS_SIZE * scale) }
    private val ascent: Float = baseFont?.metrics?.ascent ?: 0f

    val lineHeight: Float = baseFont?.metrics?.let { it.descent - it.ascent } ?: McFontQueue.measureBlockHeight(1, scale)
    val lineGap: Float = LINE_GAP * scale

    fun layout(runs: List<TextRun>): StyledLine {
        val pieces = ArrayList<StyledLine.Piece>(runs.size)
        var cursor = 0f
        for (run in runs) {
            val text = when (case) {
                1 -> run.text.uppercase()
                2 -> run.text.lowercase()
                else -> run.text
            }
            val runUnderline = run.underline || underline
            val piece = if (baseFont != null && poppinsName != null) {
                val runItalic = run.italic || italic
                val font = if (run.bold || run.italic) PolyFont(poppinsVariant(poppinsName, run.bold, runItalic), baseFont.size) else baseFont
                StyledLine.Piece(text, run.color, font, runUnderline, cursor, font.measureTextWidth(text))
            } else {
                val formatted = buildString {
                    if (run.bold || bold) append("§l")
                    if (run.italic || italic) append("§o")
                    if (runUnderline) append("§n")
                    append(text)
                }
                StyledLine.Piece(formatted, run.color, null, false, cursor, McFontQueue.measureTextWidth(formatted, scale))
            }
            pieces.add(piece)
            cursor += piece.width
        }
        return StyledLine(pieces, cursor)
    }

    fun hasChroma(lines: List<StyledLine>): Boolean =
        color.chroma || shadow?.chroma == true || lines.any { line -> line.pieces.any { it.color?.chroma == true } }

    fun draw(ctx: RenderContext, line: StyledLine, x: Float, top: Float, strikethrough: Boolean = false) {
        if (baseFont != null) drawPoppins(ctx, line, x, top - ascent) else drawMc(ctx, line, x, top)
        if (strikethrough) drawStrikethrough(ctx, line, x, top)
    }

    private fun drawPoppins(ctx: RenderContext, line: StyledLine, x: Float, baseline: Float) {
        val shadow = shadow
        if (shadow != null) {
            for (piece in line.pieces) {
                val font = piece.font ?: continue
                val px = x + piece.x
                val position = font.metrics.underlinePosition
                val thickness = font.metrics.underlineThickness
                if (fullShadow) {
                    ctx.textOutline(piece.text, px, baseline, shadow, font, scale)
                    if (piece.underline) ctx.line(px - scale, baseline + position, px + piece.width + scale, baseline + position, shadow, thickness + scale * 2f)
                } else {
                    val sx = px + shadowX
                    val sy = baseline + shadowY
                    ctx.text(piece.text, sx, sy, shadow, font)
                    if (piece.underline) ctx.line(sx, sy + position, sx + piece.width, sy + position, shadow, thickness)
                }
            }
        }
        for (piece in line.pieces) {
            val font = piece.font ?: continue
            val px = x + piece.x
            val color = piece.color ?: color
            ctx.text(piece.text, px, baseline, color, font)
            if (piece.underline) {
                val position = font.metrics.underlinePosition
                ctx.line(px, baseline + position, px + piece.width, baseline + position, color, font.metrics.underlineThickness)
            }
        }
    }

    private fun drawMc(ctx: RenderContext, line: StyledLine, x: Float, top: Float) {
        val shadow = shadow
        // Snap to whole device pixels so Minecraft's font stays sharp
        val m = ctx.deviceTransform()
        val start = if (m == null || m[0] == 0f) x else ((x * m[0] + m[2]).roundToInt() - m[2]) / m[0]
        for (piece in line.pieces) {
            val argb = (piece.color ?: color).argb
            if (shadow != null && fullShadow) ctx.mcTextOutline(piece.text, start + piece.x, top, argb, shadow.argb, scale)
            else ctx.mcText(piece.text, start + piece.x, top, argb, shadow != null, scale)
        }
    }

    // OneConfig's text renderer has no strikethrough, so it's a line through the middle with the same shadow
    private fun drawStrikethrough(ctx: RenderContext, line: StyledLine, x: Float, top: Float) {
        val thickness = scale
        val y = top + (lineHeight - thickness) / 2f
        for (piece in line.pieces) {
            val color = piece.color ?: color
            val px = x + piece.x
            val shadow = shadow
            if (shadow != null) {
                when {
                    fullShadow -> ctx.rect(px - scale, y - scale, piece.width + 2f * scale, thickness + 2f * scale, shadow, 0f)
                    baseFont != null -> ctx.rect(px + shadowX, y + shadowY, piece.width, thickness, shadow, 0f)
                    // Vanilla text shadows are the text color at a quarter brightness
                    else -> ctx.rect(px + scale, y + scale, piece.width, thickness, PolyColor((color.argb and 0xFF000000.toInt()) or ((color.argb and 0xFCFCFC) shr 2)), 0f)
                }
            }
            ctx.rect(px, y, piece.width, thickness, color, 0f)
        }
    }

    private fun poppinsVariant(base: String, bold: Boolean, italic: Boolean): String {
        val weight = if (bold) "poppins-bold" else base.removeSuffix("-italic")
        return if (italic) "$weight-italic" else weight
    }
}

private fun RenderContext.drawOrLive(chroma: Boolean, block: RenderContext.() -> Unit) {
    // Chroma colors cycle with time, so they have to be drawn every frame
    if (chroma) live { block() } else block()
}

/** One line of text drawn with the HUD's text settings, sized to fit it. */
@Composable
fun StyledText(
    runs: List<TextRun>,
    style: HudTextStyle,
    modifier: PolyModifier = PolyModifier,
    strikethrough: Boolean = false
) {
    val line = style.layout(runs)
    val chroma = style.hasChroma(listOf(line))
    PolyCanvas(modifier = modifier.size(line.width, style.lineHeight)) { x, y, _, _ ->
        drawOrLive(chroma) { style.draw(this, line, x, y, strikethrough) }
    }
}

/**
 * The HUD's background box with lines of text in it, drawn with the HUD's text settings.
 * An empty line is a blank line. [lineGap] is the space between lines, null for OneConfig's usual gap.
 */
@Composable
fun Hud.StyledLines(lines: List<List<TextRun>>, lineGap: Float? = null) {
    val style = HudTextStyle(this)
    val fraction = textAlignFraction
    val isStatic = hasStaticSize
    val padInsets = PolyInsets(padLeft, padTop, padRight, padBottom)
    val boxModifier =
        if (isStatic) hudBackground().size(staticW, staticH).padding(padInsets)
        else hudBackground().padding(padInsets)

    val laid = lines.map(style::layout)
    val gap = lineGap ?: style.lineGap
    val pitch = style.lineHeight + gap
    val width = laid.maxOfOrNull { it.width } ?: 0f
    val height = if (laid.isEmpty()) 0f else laid.size * pitch - gap
    val chroma = style.hasChroma(laid)

    PolyBox(modifier = boxModifier) {
        PolyCanvas(modifier = (if (isStatic) PolyModifier.align(alignment) else PolyModifier).size(width, height)) { x, y, _, _ ->
            drawOrLive(chroma) {
                for ((i, line) in laid.withIndex()) {
                    style.draw(this, line, x + (width - line.width) * fraction, y + i * pitch)
                }
            }
        }
    }
}
//?}
