package com.ovelinmall.nativeapp

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

private val MidPink = Color(0xFFFCBADE) // average of pink-300 and pink-200

private fun DrawScope.glow(cx: Float, cy: Float, r: Float, color: Color, a: Float) {
    val c = Offset(cx * size.width, cy * size.height)
    val radius = r * size.width
    drawCircle(
        brush = Brush.radialGradient(0f to color.copy(alpha = a), 1f to color.copy(alpha = 0f), center = c, radius = radius),
        radius = radius, center = c
    )
}

/**
 * Static "glass" background: deep pink leaning to rose-red at the bottom, with soft glows,
 * a faint diagonal sheen and a light top highlight. Painted for the viewport (no animation).
 */
@Composable
fun PinkGlassBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier.drawBehind {
            // base: top -> bottom
            drawRect(
                cssGradDeg(
                    180f,
                    listOf(0f to Tw.pink200, 0.40f to MidPink, 0.72f to Tw.rose200, 1f to Tw.rose300)
                )
            )
            // soft glows
            glow(0.85f, 0.08f, 0.70f, Color.White, 0.34f)
            glow(0.05f, 0.45f, 0.70f, Tw.pink400, 0.28f)
            glow(0.90f, 0.78f, 0.90f, Tw.rose400, 0.32f)
            glow(0.20f, 1.00f, 0.80f, Tw.rose500, 0.22f)
            // glass sheen (125deg band)
            val w0 = Color.White.copy(alpha = 0f)
            drawRect(
                cssGradDeg(
                    125f,
                    listOf(0f to w0, 0.2f to w0, 0.5f to Color.White.copy(alpha = 0.20f), 0.8f to w0, 1f to w0)
                )
            )
            // light top highlight
            drawRect(
                cssGradDeg(180f, listOf(0f to Color.White.copy(alpha = 0.10f), 0.22f to w0, 1f to w0))
            )
        }
    )
}
