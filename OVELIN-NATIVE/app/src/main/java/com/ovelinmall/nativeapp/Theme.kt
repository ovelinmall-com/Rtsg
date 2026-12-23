package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Navy + deep ruby theme (dark, glossy, no white surfaces). */
object Th {
    val Page = Color(0xFF800020)   // burgundy
    val PanelTop = Color.White
    val PanelBottom = Color.White

    // ruby: deep, rich red (not light)
    val RubyLight = Color(0xFFC2173F)
    val Ruby = Color(0xFF9E1236)
    val RubyDark = Color(0xFF7A0D2B)
    val RubyDeep = Color(0xFF5A081F)
    val RubyIcon = Color(0xFFD42A50)   // icons / small accents on navy (kept readable)
    val Border = Color(0xFF9E1236)
    val Rim = Color(0xFFFF9DB0)        // thin light edge that gives the glossy look

    val Text = Tw.pink900
    val TextSoft = Tw.pink900.copy(alpha = 0.8f)
    val TextMuted = Color.hsl(330f, 0.20f, 0.45f)
}

val PanelBrush: Brush = cssGradDeg(180f, listOf(0f to Th.PanelTop, 1f to Th.PanelBottom))

fun rubyBrush(dir: GDir = GDir.BR): Brush = cssGrad(dir, Th.RubyLight, Th.Ruby, Th.RubyDeep)

/** soft light reflection on the upper half of a surface */
fun Modifier.gloss(): Modifier = this.drawBehind {
    drawRect(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.20f),
            0.5f to Color.White.copy(alpha = 0.04f),
            1f to Color.White.copy(alpha = 0f)
        )
    )
}

/** white card with a soft pink edge (and a faint ruby glow) */
fun Modifier.glass(corner: Float, borderWidth: Float = 1.5f, glow: Boolean = true, borderColor: Color = Tw.pink100): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(6f, 18f, -2f, Th.Ruby.copy(alpha = 0.30f), corner) else Modifier)
        .clip(shape)
        .background(Color.White)
        .border(borderWidth.dp, borderColor, shape)
}

/** glossy ruby surface: glow + deep ruby gradient + light reflection + thin light rim */
fun Modifier.ruby(corner: Float, dir: GDir = GDir.BR, glow: Boolean = true): Modifier {
    val shape = if (corner >= 100f) CircleShape else RoundedCornerShape(corner.dp)
    return this
        .then(if (glow) Modifier.cssShadow(8f, 20f, -4f, Th.Ruby.copy(alpha = 0.55f), corner) else Modifier)
        .clip(shape)
        .background(rubyBrush(dir))
        .gloss()
        .border(1.dp, Th.Rim.copy(alpha = 0.30f), shape)
}
