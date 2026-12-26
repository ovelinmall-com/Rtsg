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

/** Colors taken from the web source (index.css, home.tsx). */
object Th {
    val Page = Color(0xFFFFFFFF)
    val Pink = Color(0xFFDB2777)
    val PinkDark = Color(0xFFBE185D)
    val PinkLight = Color(0xFFEC4899)

    // surfaces that used to be white
    val PanelTop = Color(0xFFFFFFFF)
    val PanelBottom = Color(0xFFFFFFFF)

    // accents that used to be red
    val RubyLight = Color(0xFFF43F5E)
    val Ruby = Color(0xFFE11D48)
    val RubyDark = Color(0xFFBE123C)
    val RubyDeep = Color(0xFFBE123C)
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
    val Surface = Color(0xFFFFFFFF)
    val SurfaceHigh = Color(0xFFFDF2F8)
    val OnSurface = Color(0xFF831843)
    val OnSurfaceSoft = Color(0xFFBE185D)
    val OnSurfaceMuted = Color(0xFF8A5C73)
    val SurfaceLine = Color(0xFFF3BCD3)
    val PinkTint = Color(0xFFFCE7F3)
}

val PanelBrush: Brush = SolidColor(Th.Surface)

/** the pink gradient of the reference button (left -> right) */
fun rubyBrush(dir: GDir = GDir.BR): Brush = cssGradDeg(270f, listOf(0f to Color(0xFFDB2777), 1f to Color(0xFFE11D48)))

/** no reflection overlay: the pink is flat, exactly as in the reference */
fun Modifier.gloss(): Modifier = this

/** lighter-navy card with a soft pink glow and a subtle edge */
fun Modifier.glass(corner: Float, borderWidth: Float = 1.5f, glow: Boolean = true, borderColor: Color = Th.SurfaceLine): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(6f, 18f, -2f, Th.Pink.copy(alpha = 0.22f), corner) else Modifier)
        .clip(shape)
        .background(Th.Surface)
        .border(borderWidth.dp, borderColor, shape)
}

/** pink accent surface (buttons, header, hero...) with the reference gradient and glow */
fun Modifier.ruby(corner: Float, dir: GDir = GDir.BR, glow: Boolean = true): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(8f, 20f, -4f, Th.Pink.copy(alpha = 0.50f), corner) else Modifier)
        .clip(shape)
        .background(rubyBrush(dir))
}
