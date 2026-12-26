package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp

/**
 * Colors sampled pixel-by-pixel from the reference screenshot:
 *  - page background  #00162A (navy)
 *  - pink: button gradient #E31476 (left) -> #F01F80 (center) -> #F92888 (right)
 * Former white surfaces and former red accents are now this pink.
 */
object Th {
    val Page = Color(0xFF1A1A2E)
    val Pink = Color(0xFFF01F80)
    val PinkDark = Color(0xFFE31476)
    val PinkLight = Color(0xFFF92888)

    // surfaces that used to be white
    val PanelTop = Pink
    val PanelBottom = Pink

    // accents that used to be red
    val RubyLight = PinkLight
    val Ruby = Pink
    val RubyDark = PinkDark
    val RubyDeep = PinkDark
    val RubyIcon = Color.White          // icons / small accents drawn on pink surfaces
    val Border = Pink
    val Rim = Color.White

    // content on pink surfaces
    val Text = Color.White
    val TextSoft = Color.White.copy(alpha = 0.85f)
    val TextMuted = Color.White.copy(alpha = 0.65f)
    val OnPinkChip = Color.White.copy(alpha = 0.20f)
    val Line = Color.White.copy(alpha = 0.28f)

    // surfaces: same navy hue as the page, a bit lighter so they stay visible
    val Surface = Color(0xFF16213E)
    val SurfaceHigh = Color(0xFF1F2A4D)   // cards nested inside a surface
    val OnSurface = Color(0xFFF1F6FC)
    val OnSurfaceSoft = Color(0xFFC3C9D9)
    val OnSurfaceMuted = Color(0xFF9AA3B8)
    val SurfaceLine = Color(0xFF2A2F55)
    val PinkTint = Color(0xFF302F55)      // pink at ~18% on the surface
}

val PanelBrush: Brush = SolidColor(Th.Surface)

/** the pink gradient of the reference button (left -> right) */
fun rubyBrush(dir: GDir = GDir.BR): Brush = cssGradDeg(90f, listOf(0f to Th.PinkDark, 0.5f to Th.Pink, 1f to Th.PinkLight))

/** pink -> purple, top to bottom (hero, section pills, main buttons) */
fun heroBrush(): Brush = cssGradDeg(180f, listOf(0f to Color(0xFFE40C71), 0.5f to Color(0xFFC91B7D), 1f to Color(0xFF9B328E)))

/** no reflection overlay: the pink is flat, exactly as in the reference */
fun Modifier.gloss(): Modifier = this

/** lighter-navy card with a soft pink glow and a subtle edge */
fun Modifier.glass(corner: Float, borderWidth: Float = 1.5f, glow: Boolean = false, borderColor: Color = Th.SurfaceLine): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(6f, 18f, -2f, Th.Pink.copy(alpha = 0.22f), corner) else Modifier)
        .clip(shape)
        .background(Th.Surface)
        .border(borderWidth.dp, borderColor, shape)
}

/** pink accent surface (buttons, header, hero...) with the reference gradient and glow */
fun Modifier.ruby(corner: Float, dir: GDir = GDir.BR, glow: Boolean = false): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(8f, 20f, -4f, Th.Pink.copy(alpha = 0.50f), corner) else Modifier)
        .clip(shape)
        .background(rubyBrush(dir))
}
