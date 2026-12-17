package com.ovelinmall.nativeapp

import android.graphics.BlurMaskFilter
import android.graphics.RectF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt

/* ---------- Tailwind-style gradients (CSS geometry + oklab interpolation, like the site) ---------- */

enum class GDir { T, R, B, L, TR, BR, BL, TL }

private class Lab(val l: Float, val a: Float, val b: Float, val al: Float)

private fun lin(c: Float): Float =
    if (c <= 0.04045f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()

private fun gam(c: Float): Float {
    val x = c.coerceIn(0f, 1f)
    return if (x <= 0.0031308f) 12.92f * x else (1.055 * Math.pow(x.toDouble(), 1.0 / 2.4) - 0.055).toFloat()
}

private fun cbrtf(x: Float): Float = Math.cbrt(x.toDouble()).toFloat()

private fun toLab(c: Color): Lab {
    val r = lin(c.red); val g = lin(c.green); val b = lin(c.blue)
    val l = cbrtf(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b)
    val m = cbrtf(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b)
    val s = cbrtf(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b)
    return Lab(
        0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
        1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
        0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s,
        c.alpha
    )
}

private fun fromLab(L: Float, a: Float, b: Float, al: Float): Color {
    val l_ = L + 0.3963377774f * a + 0.2158037573f * b
    val m_ = L - 0.1055613458f * a - 0.0638541728f * b
    val s_ = L - 0.0894841775f * a - 1.2914855480f * b
    val l = l_ * l_ * l_; val m = m_ * m_ * m_; val s = s_ * s_ * s_
    return Color(
        gam(4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s),
        gam(-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s),
        gam(-0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s),
        al.coerceIn(0f, 1f)
    )
}

/** premultiplied oklab mix, as CSS `in oklab` does */
private fun mixOklab(c1: Color, c2: Color, t: Float): Color {
    val p = toLab(c1); val q = toLab(c2)
    val al = p.al + (q.al - p.al) * t
    if (al <= 0.0001f) return Color.Transparent
    fun m(x: Float, y: Float) = ((x * p.al) * (1 - t) + (y * q.al) * t) / al
    return fromLab(m(p.l, q.l), m(p.a, q.a), m(p.b, q.b), al)
}

private class CssLinear(
    private val dir: GDir?,
    private val deg: Float?,
    private val colors: List<Color>,
    private val pos: List<Float>,
    private val oklab: Boolean = true
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val w = size.width; val h = size.height
        var dx: Float; var dy: Float
        if (deg != null) {
            val r = Math.toRadians(deg.toDouble())
            dx = sin(r).toFloat(); dy = (-cos(r)).toFloat()
        } else {
            fun norm(x: Float, y: Float): Pair<Float, Float> { val n = sqrt(x * x + y * y); return if (n == 0f) 0f to 0f else (x / n) to (y / n) }
            val v = when (dir) {
                GDir.T -> 0f to -1f
                GDir.R -> 1f to 0f
                GDir.B -> 0f to 1f
                GDir.L -> -1f to 0f
                GDir.BR -> norm(h, w)
                GDir.TR -> norm(h, -w)
                GDir.BL -> norm(-h, w)
                GDir.TL -> norm(-h, -w)
                null -> 0f to 1f
            }
            dx = v.first; dy = v.second
        }
        val len = abs(w * dx) + abs(h * dy)
        val cx = w / 2f; val cy = h / 2f
        val from = Offset(cx - dx * len / 2f, cy - dy * len / 2f)
        val to = Offset(cx + dx * len / 2f, cy + dy * len / 2f)
        val cs = ArrayList<Color>(); val ps = ArrayList<Float>()
        val steps = if (oklab) 8 else 1
        for (i in 0 until colors.size - 1) {
            for (k in 0 until steps) {
                val t = k / steps.toFloat()
                cs.add(if (oklab) mixOklab(colors[i], colors[i + 1], t) else colors[i])
                ps.add(pos[i] + (pos[i + 1] - pos[i]) * t)
            }
        }
        cs.add(colors.last()); ps.add(pos.last())
        // positions must be non-decreasing
        for (i in 1 until ps.size) if (ps[i] < ps[i - 1]) ps[i] = ps[i - 1]
        return LinearGradientShader(from, to, cs, ps)
    }
}

private fun evenly(n: Int): List<Float> = List(n) { if (n == 1) 0f else it / (n - 1f) }

/** bg-gradient-to-X from-… via-… to-… */
fun cssGrad(dir: GDir, colors: List<Color>): Brush = CssLinear(dir, null, colors, evenly(colors.size))
fun cssGrad(dir: GDir, c1: Color, c2: Color): Brush = cssGrad(dir, listOf(c1, c2))
fun cssGrad(dir: GDir, c1: Color, c2: Color, c3: Color): Brush = cssGrad(dir, listOf(c1, c2, c3))
fun cssGrad(dir: GDir, c1: Color, c2: Color, c3: Color, c4: Color): Brush = cssGrad(dir, listOf(c1, c2, c3, c4))
fun cssGrad(dir: GDir, c1: Color, c2: Color, c3: Color, c4: Color, c5: Color): Brush = cssGrad(dir, listOf(c1, c2, c3, c4, c5))

/** linear-gradient(<deg>, color pos, …) */
fun cssGradDeg(deg: Float, stops: List<Pair<Float, Color>>): Brush =
    CssLinear(null, deg, stops.map { it.second }, stops.map { it.first }, oklab = false)

/* ---------- box-shadow ---------- */

/** CSS box-shadow: 0 <offY>px <blur>px <spread>px <color> on a rounded box (outer shadow only). */
fun Modifier.cssShadow(offY: Float, blur: Float, spread: Float, color: Color, corner: Float): Modifier =
    this.drawBehind {
        val d = density
        drawIntoCanvas { canvas ->
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            p.color = color.toArgb()
            val sigma = blur * d / 2f
            if (sigma > 0.5f) p.maskFilter = BlurMaskFilter((sigma - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL)
            val s = spread * d
            val r = RectF(-s, offY * d - s, size.width + s, size.height + offY * d + s)
            val rad = maxOf(0f, corner * d + s)
            val nc = canvas.nativeCanvas
            nc.save()
            val hole = android.graphics.Path()
            hole.addRoundRect(RectF(0f, 0f, size.width, size.height), corner * d, corner * d, android.graphics.Path.Direction.CW)
            nc.clipOutPath(hole)
            nc.drawRoundRect(r, rad, rad, p)
            nc.restore()
        }
    }

/** A blurred gradient rect that extends `inflate` dp beyond the box (Tailwind `absolute -inset-1 … blur-md`). */
fun Modifier.glowRect(brush: Brush, inflate: Float, corner: Float, blurSigma: Float): Modifier =
    this.drawBehind {
        val d = density
        val inf = inflate * d
        val w = size.width + 2 * inf; val h = size.height + 2 * inf
        val shader = (brush as ShaderBrush).createShader(Size(w, h))
        drawIntoCanvas { canvas ->
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            p.shader = shader
            val sigma = blurSigma * d
            p.maskFilter = BlurMaskFilter((sigma - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL)
            val nc = canvas.nativeCanvas
            nc.save()
            nc.translate(-inf, -inf)
            nc.drawRoundRect(RectF(0f, 0f, w, h), corner * d, corner * d, p)
            nc.restore()
        }
    }

/** radial-gradient(circle, color 0%, transparent 70%) inside a round element */
fun Modifier.orb(color: Color): Modifier = this.drawBehind {
    val r = size.width * 0.70710678f
    drawCircle(
        brush = Brush.radialGradient(
            0f to color, 0.7f to color.copy(alpha = 0f), 1f to color.copy(alpha = 0f),
            center = center, radius = r
        ),
        radius = size.width / 2f
    )
}

val HexShape = GenericShape { size, _ ->
    moveTo(size.width * 0.25f, size.height * 0.04f)
    lineTo(size.width * 0.75f, size.height * 0.04f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width * 0.75f, size.height * 0.96f)
    lineTo(size.width * 0.25f, size.height * 0.96f)
    lineTo(0f, size.height * 0.5f)
    close()
}

/** active:scale-… transition-transform duration-150 */
@Composable
fun Modifier.pressable(scale: Float = 0.96f, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scale else 1f, tween(150), label = "press")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

fun Modifier.bg(brush: Brush, shape: androidx.compose.ui.graphics.Shape): Modifier = this.background(brush, shape)
