package com.ovelinmall.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Locale

data class Forecast(val next30: Double = 0.0, val dailyAvg: Double = 0.0, val spent30: Double = 0.0, val orders30: Int = 0, val burnDays: Int? = null)
data class Slice(val label: String, val value: Double, val color: Color)
data class WalletHealth(val score: Int = 0, val grade: String = "—", val forecast: Forecast = Forecast(), val totalFunds: Double = 0.0, val distribution: List<Slice> = emptyList())
data class Tx(val id: String, val type: String, val amount: Double, val status: String, val method: String?, val reference: String?, val date: String, val time: String)

private fun c(v: Long) = Color(0xFF000000 or v)
private val Rose50 = c(0xFFF1F2); private val Rose100 = c(0xFFE4E6); private val Rose600 = c(0xE11D48)
private val Rose700 = c(0xBE123C); private val Rose900 = c(0x881337)
private val Slate900 = c(0x0F172A); private val Slate500 = c(0x64748B); private val Slate400 = c(0x94A3B8)
private val Pink100 = c(0xFCE7F3); private val Pink500 = c(0xEC4899); private val Pink600 = c(0xDB2777)
private val Pink700 = c(0xBE185D); private val Pink800 = c(0x9D174D); private val Pink900 = c(0x831843)
private val pill = RoundedCornerShape(50)

/** components/CurrencyPair.tsx: "$0.00 USD", always LTR */
@Composable
internal fun Money(amount: Double, size: Float, weight: Int, color: Color, modifier: Modifier = Modifier, sign: String = "") {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (sign.isNotEmpty()) T(sign, size, weight, color, Modifier.alignByBaseline())
            T("$" + String.format(Locale.US, "%,.2f", amount), size, weight, color, Modifier.alignByBaseline())
            T("USD", 9f, weight, color.copy(alpha = 0.75f), Modifier.alignByBaseline())
        }
    }
}

private fun Modifier.insightCard(colors: List<Color>) = this
    .heightIn(min = 190.dp)
    .cssShadow(16f, 36f, -18f, Color(0x4D7D1237), 26f)
    .clip(RoundedCornerShape(26.dp))
    .background(cssGrad(GDir.BR, colors))
    .border(1.dp, Rose100, RoundedCornerShape(26.dp))

@Composable
private fun CardTitle(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val s = RoundedCornerShape(12.dp)
        Box(Modifier.size(32.dp).background(Color.White, s).border(1.dp, Rose100, s), contentAlignment = Alignment.Center) { Lucide(icon, 16.dp, Rose600) }
        T(text, 11f, 900, Rose900)
    }
}

/** wallet.tsx — HealthScoreCard + ForecastCard */
@Composable
fun HealthAndForecast(h: WalletHealth) {
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HealthScoreCard(h.score.coerceIn(0, 100), h.grade, Modifier.weight(1f).fillMaxHeight())
        ForecastCard(h.forecast, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun HealthScoreCard(score: Int, grade: String, modifier: Modifier) {
    val tone = if (score >= 70) c(0x15966A) else if (score >= 50) c(0xD08A20) else c(0xC2185B)
    Box(modifier.insightCard(listOf(Color.White, Rose50.copy(alpha = 0.8f), Color.White))) {
        Box(Modifier.align(Alignment.TopStart).offset(x = (-32).dp, y = (-40).dp).size(112.dp).orb(Rose100))
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CardTitle("activity", "صحة المحفظة")
            Box(Modifier.padding(top = 12.dp).size(92.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(c(0xFCE7EF))
                    drawArc(tone, -90f, score * 3.6f, true)
                }
                Column(Modifier.padding(6.dp).fillMaxSize().background(Color.White, CircleShape).border(1.dp, Rose100, CircleShape),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    T("$score", 27f, 900, Slate900, lh = 1f)
                    T("من 100", 9f, 700, Slate400, Modifier.padding(top = 4.dp))
                }
            }
            Row(Modifier.padding(top = 12.dp).background(Color.White, pill).border(1.dp, Rose100, pill).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).background(tone, CircleShape))
                T(grade, 11f, 900, c(0x9F1239))
            }
            T("مؤشر نشاط وإدارة رصيدك", 9f, 500, Slate400, Modifier.padding(top = 8.dp), align = TextAlign.Center)
        }
    }
}

@Composable
private fun Line(label: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        T(label, 9f, 400, Slate500, Modifier.weight(1f))
        value()
    }
}

@Composable
private fun ForecastCard(f: Forecast, modifier: Modifier) {
    Box(modifier.insightCard(listOf(Color.White, Color.White, Rose50.copy(alpha = 0.8f)))) {
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 32.dp, y = 40.dp).size(112.dp).orb(Pink100))
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { CardTitle("trending-up", "توقّع 30 يوم") }
            Box(Modifier.background(Color.White, pill).border(1.dp, Rose100, pill).padding(horizontal = 8.dp, vertical = 4.dp)) {
                T("تحليل الإنفاق", 9f, 700, Rose700)
            }
            }
            val s = RoundedCornerShape(16.dp)
            Column(Modifier.padding(top = 16.dp).fillMaxWidth().background(Color.White, s).border(1.dp, Rose100, s).padding(horizontal = 12.dp, vertical = 10.dp)) {
                T("التقدير المتوقع", 9f, 700, Slate400)
                Money(f.next30, 20f, 900, Slate900, Modifier.padding(top = 2.dp))
            }
            Line("متوسط يومي", Modifier.padding(top = 8.dp)) { Money(f.dailyAvg, 10f, 700, Rose900) }
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(Rose100))
            Line("آخر 30 يوم · ${f.orders30} طلب", Modifier.padding(top = 8.dp)) { Money(f.spent30, 10f, 900, Rose900) }
            val days = f.burnDays
            if (days != null && days > 0) {
                Line("الرصيد يكفي لـ", Modifier.padding(top = 8.dp).background(Rose50, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    T("$days يوم", 9f, 900, if (days >= 30) c(0x047857) else if (days >= 14) c(0xB45309) else Rose700)
                }
            }
        }
    }
}

/** wallet.tsx — DistributionCard (donut: inner 32, outer 55, padding angle 2) */
@Composable
fun DistributionCard(h: WalletHealth) {
    val data = h.distribution.filter { it.value > 0 }
    if (data.isEmpty() || h.totalFunds <= 0) return
    val shape = RoundedCornerShape(24.dp)
    var tapped by remember { mutableStateOf<Slice?>(null) }
    Column(Modifier.fillMaxWidth().cssShadow(20f, 40f, -8f, Color(0x0F000000), 24f).background(Color.White, shape).border(2.dp, Color(0x8CC8C8C8), shape).padding(16.dp)) {
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide("pie-chart", 16.dp, Pink500)
            T("توزيع أموالي", 16f, 700, Pink900, Modifier.weight(1f))
            T("الإجمالي", 11f, 400, Pink700.copy(alpha = 0.8f))
            Money(h.totalFunds, 10f, 400, Pink700)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Canvas(Modifier.weight(1f).height(130.dp).pointerInput(data) {
                detectTapGestures { p ->
                    val dx = p.x - size.width / 2f
                    val dy = p.y - size.height / 2f
                    val dist = kotlin.math.hypot(dx, dy)
                    // arcs run counter-clockwise from 3 o'clock
                    var angle = (-Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()) + 360) % 360
                    val sum = data.sumOf { it.value }
                    tapped = if (dist < 32.dp.toPx() || dist > 55.dp.toPx()) null else data.firstOrNull { angle -= it.value / sum * 360; angle < 0 }
                }
            }) {
                val r = 43.5.dp.toPx()
                val sum = data.sumOf { it.value }
                val gap = if (data.size > 1) 2f else 0f
                val usable = 360f - gap * data.size
                var start = 0f
                for (d in data) {
                    val sweep = (d.value / sum * usable).toFloat()
                    drawArc(d.color, start, -sweep, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(23.dp.toPx()))
                    start -= sweep + gap
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (d in data) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).background(d.color, RoundedCornerShape(2.dp)))
                    T(d.label, 10f, 700, Pink800, Modifier.weight(1f), maxLines = 1)
                    T("${Math.round(d.value / h.totalFunds * 100)}%", 10f, 800, Pink900)
                }
            }
        }
        tapped?.let { Money(it.value, 11f, 400, it.color, Modifier.padding(top = 4.dp)) }
    }
}

private val TYPE_LABEL = mapOf(
    "deposit" to "شحن", "order" to "طلب", "refund" to "استرجاع", "referral" to "عمولة إحالة", "withdraw" to "سحب",
    "transfer_in" to "حوالة واردة", "transfer_out" to "حوالة صادرة", "gift_in" to "بطاقة هدية مُستلمة", "gift_out" to "بطاقة هدية مُرسلة",
    "pot_deposit" to "إيداع جرّة ادخار", "pot_withdraw" to "سحب من جرّة ادخار", "prize" to "جائزة", "spin" to "عجلة الحظ",
    "crypto_in" to "إيداع كريبتو", "installment" to "قسط", "subscription" to "اشتراك", "fee" to "رسوم", "bonus" to "مكافأة"
)
private val TX_TABS = listOf("all" to "الكل", "deposit" to "شحن", "withdraw" to "سحوبات", "order" to "طلبات",
    "transfer_out" to "حوالات", "gift_in" to "هدايا", "referral" to "عمولات")

/** wallet.tsx — سجل المعاملات */
@Composable
fun TransactionHistory(txs: List<Tx> = emptyList(), onSupport: (Tx) -> Unit = {}) {
    var opened by remember { mutableStateOf<Tx?>(null) }
    opened?.let { t -> TxDetailModal(t, TYPE_LABEL[t.type] ?: t.type, { opened = null }) { onSupport(t) } }
    var filter by rememberSaveable { mutableStateOf("all") }
    val list = if (filter == "all") txs else txs.filter { it.type == filter }
    val card = RoundedCornerShape(24.dp)
    val accent = cssGrad(GDir.BR, Pink500, Rose600)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(28.dp).background(accent, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Lucide("activity", 14.dp, Color.White) }
            T("سجل المعاملات", 15f, 800, Pink900)
            LivePill()
            Spacer(Modifier.weight(1f))
            Box(Modifier.background(Pink100, pill).padding(horizontal = 10.dp, vertical = 4.dp)) { T("${list.size}", 10f, 800, Pink700) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((id, label) in TX_TABS) {
                val on = filter == id
                val base = Modifier.pressable(0.93f) { filter = id }
                val styled = if (on) base.background(cssGrad(GDir.R, Pink500, Rose600), pill)
                    else base.background(Color.White, pill).border(1.dp, Pink100, pill)
                Box(styled.padding(horizontal = 12.dp, vertical = 6.dp)) { T(label, 11f, 700, if (on) Color.White else Pink600) }
            }
        }
        if (list.isEmpty()) {
            Column(Modifier.fillMaxWidth().background(Color.White, card).border(1.dp, Pink100, card).padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val s = RoundedCornerShape(16.dp)
                Box(Modifier.size(64.dp).border(1.dp, Pink100, s), contentAlignment = Alignment.Center) { Lucide("activity", 28.dp, c(0xF9A8D4)) }
                T("لا توجد معاملات", 14f, 700, c(0xF472B6), Modifier.padding(top = 12.dp))
                T("جرّب تصنيفاً آخر", 11f, 400, c(0xF9A8D4), Modifier.padding(top = 2.dp))
            }
        } else {
            Column(Modifier.fillMaxWidth().clip(card).background(Color.White).border(1.dp, Pink100, card)) {
                list.take(4).forEachIndexed { i, t ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xF3F4F6)))
                    TxRow(t) { opened = t }
                }
                if (list.size > 4) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("يوجد ${list.size - 4} معاملة إضافية", 11f, 600, Pink500, Modifier.weight(1f))
                    T("عرض الكل", 11f, 800, Pink600, Modifier.padding(end = 4.dp))
                    Lucide("chevron-left", 14.dp, Pink600)
                }
            }
        }
    }
}

@Composable
internal fun LivePill() {
    val t = rememberInfiniteTransition(label = "ping")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = CubicBezierEasing(0f, 0f, 0.2f, 1f))), label = "p")
    Row(Modifier.background(Color.White, pill).border(1.dp, c(0xFBCFE8), pill).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            Box(Modifier.size(8.dp).graphicsLayer { scaleX = 1f + p; scaleY = 1f + p; alpha = 0.75f * (1f - p) }.background(Pink500, CircleShape))
            Box(Modifier.size(8.dp).background(Pink500, CircleShape))
        }
        T("مباشر", 10f, 700, Pink700)
    }
}

private class Look(val bg: Color, val text: Color, val border: Color, val dot: Color, val label: String)

@Composable
private fun TxRow(t: Tx, onClick: () -> Unit) {
    val negative = t.amount < 0
    val pending = t.status == "pending"
    val rejected = t.status == "rejected"
    val st = when (t.status) {
        "pending" -> Look(c(0xFFFBEB), c(0xB45309), c(0xFDE68A), c(0xF59E0B), "معلّقة")
        "rejected" -> Look(c(0xFEF2F2), c(0xB91C1C), c(0xFECACA), c(0xEF4444), "مرفوضة")
        "cancelled" -> Look(c(0xF9FAFB), c(0x4B5563), c(0xE5E7EB), c(0x9CA3AF), "ملغاة")
        else -> Look(c(0xECFDF5), c(0x047857), c(0xA7F3D0), c(0x10B981), "مكتملة")
    }
    val red = negative || rejected
    val icon = if (negative) "arrow-up-right" else if (pending) "clock" else if (rejected) "x-circle" else "arrow-down-left"
    val tint = if (negative) c(0xEF4444) else if (pending) c(0xF59E0B) else if (rejected) c(0xEF4444) else c(0x059669)
    val bg = if (negative) c(0xFEF2F2) else if (pending) c(0xFFFBEB) else if (rejected) c(0xFEF2F2) else c(0xECFDF5)
    val ring = if (negative) c(0xFEE2E2) else if (pending) c(0xFEF3C7) else if (rejected) c(0xFEE2E2) else c(0xD1FAE5)
    val amountColor = if (negative) c(0xEF4444) else if (pending) c(0xD97706) else if (rejected) c(0xEF4444) else c(0x059669)
    val pulse = if (pending) {
        val a by rememberInfiniteTransition(label = "dot").animateFloat(0.4f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
        a
    } else 1f

    Column(Modifier.fillMaxWidth().pressable(0.978f, onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).background(ring, RoundedCornerShape(18.dp)).padding(2.dp).background(bg, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Lucide(icon, 20.dp, tint)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    T(TYPE_LABEL[t.type] ?: t.type, 13f, 800, c(0x111827), Modifier.weight(1f, fill = false), maxLines = 1)
                    t.method?.let { Box(Modifier.border(1.dp, Pink100, pill).padding(horizontal = 6.dp, vertical = 2.dp)) { T(it, 9f, 700, Pink500) } }
                }
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    T("\u200E#" + (t.reference ?: t.id).takeLast(6), 10f, 400, c(0x9CA3AF))
                    Box(Modifier.size(2.dp).background(c(0xD1D5DB), CircleShape))
                    T("${t.date} · ${t.time}", 10f, 400, c(0x9CA3AF))
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Money(Math.abs(t.amount), 14f, 900, amountColor, sign = if (negative) "−" else "+")
                Row(Modifier.background(st.bg, pill).border(1.dp, st.border, pill).padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).alpha(pulse).background(st.dot, CircleShape))
                    T(st.label, 9f, 700, st.text)
                }
            }
        }
        val edge = if (red) c(0xFECACA) to c(0xFCA5A5) else if (pending) c(0xFDE68A) to c(0xFCD34D) else c(0xD1FAE5) to c(0xA7F3D0)
        Box(Modifier.fillMaxWidth().height(2.dp).background(cssGrad(GDir.R, edge.first, edge.second, edge.first)))
    }
}
