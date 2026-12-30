package com.ovelinmall.nativeapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** lucide-react icon (24x24 viewBox, stroke 2, round caps/joins) with exact geometry from the site bundle. */
@Composable
fun Lucide(name: String, size: Dp, tint: Color, modifier: Modifier = Modifier, fill: Color? = null, stroke: Float = 2f) {
    val paths = remember(name) {
        (LucideData.icons[name] ?: EXTRA_ICONS[name] ?: EXTRA_ICONS2.getValue(name)).map { PathParser().parsePathString(it).toPath() }
    }
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            for (p in paths) {
                if (fill != null) drawPath(p, fill)
                drawPath(p, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** filled brand glyph in a 24x24 viewBox */
@Composable
fun BrandIcon(pathData: String, size: Dp, color: Color, modifier: Modifier = Modifier) {
    val path = remember(pathData) { PathParser().parsePathString(pathData).toPath() }
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        withTransform({ scale(s, s, Offset.Zero) }) { drawPath(path, color) }
    }
}

/** StarRating of home.tsx: 12x12 viewBox polygon, half-star via gradient */
@Composable
fun StarRating(value: Float) {
    val amber = Color(0xFFF59E0B)
    val poly = remember {
        val pts = listOf(6f to 1f, 7.5f to 4.5f, 11f to 5f, 8.5f to 7.5f, 9.2f to 11f, 6f to 9f, 2.8f to 11f, 3.5f to 7.5f, 1f to 5f, 4.5f to 4.5f)
        Path().apply { moveTo(pts[0].first, pts[0].second); for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second); close() }
    }
    androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(1.dp)) {
        for (i in 0 until 5) {
            val filled = if (value >= i + 1) 1f else if (value >= i + 0.5f) 0.5f else 0f
            Canvas(Modifier.size(12.dp)) {
                val s = this.size.width / 12f
                withTransform({ scale(s, s, Offset.Zero) }) {
                    if (filled == 1f) drawPath(poly, amber)
                    else if (filled == 0.5f) drawPath(
                        poly,
                        Brush.horizontalGradient(0f to amber, 0.5f to amber, 0.5f to Color.Transparent, 1f to Color.Transparent, startX = 1f, endX = 11f)
                    )
                    drawPath(poly, amber, style = Stroke(width = 0.8f))
                }
            }
        }
    }
}

/* ---------- text helper: font-size px, Tailwind line-height multiplier, weights ---------- */

@Composable
fun T(
    text: String,
    size: Float,
    weight: Int = 400,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    lh: Float = 1.5f,
    align: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    spacing: Float = 0f,
    italic: Boolean = false,
    brush: Brush? = null,
    shadow: Shadow? = null
) {
    val style = tstyle(size, weight, color, lh, align, spacing, italic, brush, shadow)
    BasicText(
        text = text, modifier = modifier, style = style,
        maxLines = maxLines, overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
    )
}

@Composable
fun TA(
    text: AnnotatedString,
    size: Float,
    weight: Int = 400,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    lh: Float = 1.5f,
    align: TextAlign = TextAlign.Unspecified
) {
    BasicText(text = text, modifier = modifier, style = tstyle(size, weight, color, lh, align, 0f, false, null, null))
}

fun tstyle(
    size: Float, weight: Int, color: Color, lh: Float, align: TextAlign,
    spacing: Float, italic: Boolean, brush: Brush?, shadow: Shadow?
): TextStyle {
    val lhs = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    return if (brush != null) TextStyle(
        brush = brush, fontSize = size.sp, lineHeight = (size * lh).sp, fontWeight = FontWeight(weight),
        letterSpacing = (spacing * size).sp, textAlign = align, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        shadow = shadow, lineHeightStyle = lhs, platformStyle = PlatformTextStyle(includeFontPadding = false)
    ) else TextStyle(
        color = color, fontSize = size.sp, lineHeight = (size * lh).sp, fontWeight = FontWeight(weight),
        letterSpacing = (spacing * size).sp, textAlign = align, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        shadow = shadow, lineHeightStyle = lhs, platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
}
