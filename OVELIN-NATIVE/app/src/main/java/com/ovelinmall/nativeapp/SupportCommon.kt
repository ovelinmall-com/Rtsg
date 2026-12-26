package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/* الأجزاء المشتركة بين صفحات الدعم (support / support-new / support-detail) */

data class Ticket(
    val id: Int, val subject: String, val category: String, val status: String, val priority: String,
    val unreadForUser: Int = 0, val updatedAt: String, val aiSentiment: String? = null, val csat: Int? = null
)

data class TicketCounts(
    val count: Int = 0, val openCount: Int = 0, val waitingUserCount: Int = 0,
    val urgentCount: Int = 0, val resolvedCount: Int = 0, val totalCount: Int = 0
)

data class TicketMessage(
    val id: Int, val sender: String, val authorName: String, val body: String, val createdAt: String,
    val isAiGenerated: Boolean = false, val attachmentUrl: String? = null
)

internal val STATUS_LABEL = mapOf("open" to "مفتوحة", "waiting_user" to "بانتظار ردك", "resolved" to "تم الحل", "closed" to "مغلقة")

/** bg, text */
internal fun statusColor(status: String): Pair<Color, Color> = when (status) {
    "open" -> Tw.blue100 to Tw.blue700
    "waiting_user" -> Tw.amber100 to Tw.amber700
    "resolved" -> Tw.emerald100 to Tw.emerald700
    else -> Tw.zinc100 to Tw.zinc600
}

/** new Date(x).toLocaleString("ar-EG") */
internal fun arDate(iso: String): String = runCatching {
    val t = Instant.parse(iso).atZone(ZoneId.systemDefault())
    val s = DateTimeFormatter.ofPattern("d/M/yyyy، h:mm:ss").format(t).map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
    s.replace("/", "\u200F/") + if (t.hour < 12) " ص" else " م"
}.getOrDefault(iso)

/** .fancy-card of index.css (the 2px border sits inside, so content padding = tailwind padding + 2) */
internal fun Modifier.supportCard(): Modifier {
    val shape = RoundedCornerShape(24.dp)
    return this
        .cssShadow(20f, 40f, -8f, Color.Black.copy(alpha = 0.06f), 24f)
        .cssShadow(4f, 12f, -4f, Color.Black.copy(alpha = 0.04f), 24f)
        .background(Color.White, shape)
        .clip(shape)
        .border(2.dp, Color(0x8CC8C8C8), shape)
}

/** negative top margin (-mt-4 / -mt-5) */
internal fun Modifier.pullUp(amount: Int): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val o = amount.dp.roundToPx()
    layout(p.width, p.height - o) { p.place(0, -o) }
}

/** a `rounded-full blur-3xl` circle of diameter 192 (big) or 160: radial falloff of a 64px gaussian-blurred disc */
private fun DrawScope.blurOrb(color: Color, alpha: Float, big: Boolean, center: Offset) {
    val radius = (if (big) 224.dp else 208.dp).toPx()
    val stops = if (big)
        listOf(0f to 0.67f, 0.25f to 0.61f, 0.43f to 0.37f, 0.71f to 0.12f, 1f to 0f)
    else
        listOf(0f to 0.54f, 0.19f to 0.48f, 0.38f to 0.30f, 0.69f to 0.09f, 1f to 0f)
    val arr = stops.map { it.first to color.copy(alpha = alpha * it.second) }.toTypedArray()
    drawCircle(Brush.radialGradient(*arr, center = center, radius = radius), radius, center)
}

/** pink gradient hero with blurred circles (physical coordinates) */
@Composable
internal fun SupportHero(bottomOrb: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clipToBounds()
            .background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600, Tw.pink600))
            .drawBehind {
                // -top-12 -right-12 w-48 h-48 bg-pink-300/40
                blurOrb(Tw.pink300, 0.4f, true, Offset(size.width - 48.dp.toPx(), 48.dp.toPx()))
                // -bottom-10 -left-10 w-40 h-40 bg-rose-300/30
                if (bottomOrb) blurOrb(Tw.rose300, 0.3f, false, Offset(40.dp.toPx(), size.height - 40.dp.toPx()))
            },
        content = content
    )
}

@Composable
internal fun BackSquare(onClick: () -> Unit) {
    Box(Modifier.pressable(0.95f, onClick).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(8.dp)) {
        Lucide("chevron-right", 20.dp, Color.White)
    }
}

/** input / textarea: text-sm, rounded-2xl, 1px border, focus:ring-2 ring-pink-400 */
@Composable
internal fun SupportField(
    value: String, onChange: (String) -> Unit, placeholder: String, border: Color,
    modifier: Modifier = Modifier, padStart: Int = 12, padEnd: Int = 12, minLines: Int = 1
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val style = tstyle(14f, 400, Color(0xFF361726), 1.4286f, TextAlign.Start, 0f, false, null, null)
        .copy(textDirection = TextDirection.Content)
    BasicTextField(
        value, onChange, modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        textStyle = style, singleLine = minLines == 1, minLines = minLines,
        maxLines = if (minLines == 1) 1 else minLines, cursorBrush = SolidColor(Tw.pink600),
        decorationBox = { field ->
            Box(
                Modifier.background(Color.White, shape)
                    .border(if (focused) 2.dp else 1.dp, if (focused) Tw.pink400 else border, shape)
                    .padding(start = (padStart + 1).dp, end = (padEnd + 1).dp, top = 11.dp, bottom = 11.dp)
            ) {
                if (value.isEmpty()) T(placeholder, 14f, 400, Color(0xFF9CA3AF), lh = 1.4286f)
                field()
            }
        }
    )
}

/** small status pill: text-[10px] font-extrabold rounded-full px-2 py-0.5 */
@Composable
internal fun Pill(text: String, bg: Color, fg: Color, icon: String? = null) {
    Row(
        Modifier.background(bg, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) Lucide(icon, 12.dp, fg)
        T(text, 10f, 800, fg)
    }
}
