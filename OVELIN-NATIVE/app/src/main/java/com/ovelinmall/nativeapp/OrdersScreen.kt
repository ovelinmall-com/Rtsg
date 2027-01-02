package com.ovelinmall.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import java.util.Locale

data class OrderEventItem(val id: Int, val status: String, val createdAt: String, val message: String? = null)

data class OrderItem(
    val id: Int, val productName: String, val price: Double, val status: String, val createdAt: String,
    val finalPrice: Double? = null, val targetInfo: String? = null, val notes: String? = null,
    val events: List<OrderEventItem> = emptyList()
)

private class StatusMeta(val label: String, val icon: String, val bg: Color, val fg: Color)

private val STATUS_META = mapOf(
    "pending" to StatusMeta("قيد الانتظار", "hourglass", Tw.amber100, Tw.amber700),
    "processing" to StatusMeta("قيد التنفيذ", "package", Tw.blue100, Tw.blue700),
    "completed" to StatusMeta("مكتمل", "check-circle-2", Tw.green100, Tw.green700),
    "cancelled" to StatusMeta("ملغي", "x-circle", Tw.pink100, Tw.pink700),
    "rejected" to StatusMeta("مرفوض", "ban", Tw.pink100, Tw.pink700),
    "partial" to StatusMeta("تنفيذ جزئي", "funnel", Tw.pink100, Tw.pink700)
)

private fun metaOf(status: String?) = STATUS_META[status] ?: STATUS_META.getValue("pending")

private val TABS = listOf("all" to "الكل", "pending" to "قيد الانتظار", "processing" to "قيد التنفيذ", "completed" to "مكتمل", "cancelled" to "ملغي")

/** lib/order-number.ts */
private fun publicOrderNumber(id: Int): String = if (id < 1) "—" else String.format(Locale.US, "%,d", id + 157_842L)

private val Muted = Color(0xFF8A5C73)
private val Shade = Color(0xFF7F1D1D) // rgba(127,29,29,…)
private val Glow = Color(0xFFDB2777) // rgba(219,39,119,…)

/** U+200F keeps the same right-to-left base direction as the page */
private fun rtl(s: String) = "\u200F$s"
private fun price(v: Double) = rtl(money(v) + " ج.س")

/** ring-N: a solid outline drawn outside the box */
private fun Modifier.ring(color: Color, width: Float, corner: Float): Modifier = drawBehind {
    val w = width.dp.toPx()
    val r = corner.dp.toPx() + w / 2f
    drawRoundRect(color, Offset(-w / 2f, -w / 2f), Size(size.width + w, size.height + w), CornerRadius(r, r), Stroke(w))
}

/** pages/orders.tsx — الواجهة فقط */
@Composable
fun OrdersScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    orders: List<OrderItem> = emptyList(),
    loading: Boolean = false,
    reorderPending: Boolean = false,
    onRefresh: () -> Unit = {},
    onReorder: (Int) -> Unit = {},
    onCancel: (Int) -> Unit = {}
) {
    var tab by rememberSaveable { mutableStateOf("all") }
    var search by rememberSaveable { mutableStateOf("") }
    var openId by rememberSaveable { mutableStateOf<Int?>(null) }

    val q = search.trim().lowercase()
    val number = q.filterNot { it.isWhitespace() || it == ',' }
    val filtered = orders
        .filter { tab == "all" || it.status == tab }
        .filter {
            q.isEmpty() || it.id.toString().contains(number) || publicOrderNumber(it.id).replace(",", "").contains(number) ||
                it.productName.lowercase().contains(q) || (it.targetInfo ?: "").lowercase().contains(q)
        }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            PageHeader("طلباتي", "تتبّع تنفيذ خدماتك لحظياً", onBack, light = true)
            Column(Modifier.weight(1f).imePadding().verticalScroll(rememberScrollState())) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiveHeader(onRefresh)
                    SearchBox(search) { search = it }
                    Tabs(tab, orders) { tab = it }
                    if (loading) Skeletons()
                    else if (filtered.isEmpty()) Empty(search.isNotEmpty() || tab != "all", search.isEmpty() && tab == "all") { onNavigate("/categories") }
                    for (o in filtered) {
                        OrderCard(o, reorderPending, { openId = o.id }) { onReorder(o.id) }
                        if (o.status == "pending") CancelOrderLink { onCancel(o.id) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FooterBlock()
            }
        }
        BottomNav("/orders", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
        OrderTimelineDrawer(openId != null, orders.firstOrNull { it.id == openId }) { openId = null }
    }
}

@Composable
private fun LiveHeader(onRefresh: () -> Unit) {
    val s = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().ring(Tw.pink50, 1f, 24f)
            .cssShadow(12f, 30f, 0f, Glow.copy(alpha = 0.08f), 24f)
            .background(Color.White, s)
            .background(cssGrad(GDir.L, Color.White, Tw.pink50.copy(alpha = 0.7f), Color.White), s)
            .border(1.dp, Tw.pink100, s).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderLivePill()
            T("يتم التحديث تلقائياً كل 5 ثواني", 12f, 400, Tw.pink800, lh = 1.3333f)
        }
        Box(Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onRefresh).padding(6.dp)) {
            Lucide("refresh-ccw", 14.dp, Tw.pink600)
        }
    }
}

/** components/LiveDot.tsx */
@Composable
private fun OrderLivePill(label: String = "مباشر") {
    val inf = rememberInfiniteTransition(label = "ping")
    // animate-ping: scale 1 -> 2 and fade out during the first 75% of 1s
    val p by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(keyframes { durationMillis = 1000; 0f at 0 using CubicBezierEasing(0f, 0f, 0.2f, 1f); 1f at 750; 1f at 1000 }),
        label = "p"
    )
    Row(
        Modifier.background(Color.White, CircleShape).border(1.dp, Tw.pink200, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(8.dp).drawBehind {
                drawCircle(Tw.pink500.copy(alpha = 0.75f * (1f - p)), size.width / 2f * (1f + p))
                drawCircle(Tw.pink500)
            }
        )
        T(label, 10f, 700, Tw.pink700)
    }
}

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val s = RoundedCornerShape(16.dp)
    Box {
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            singleLine = true, cursorBrush = SolidColor(Tw.pink600),
            textStyle = tstyle(14f, 400, Color(0xFF361726), 1.4286f, TextAlign.Start, 0f, false, null, null)
                .copy(textDirection = TextDirection.Content),
            decorationBox = { field ->
                Box(
                    Modifier.then(if (focused) Modifier.ring(Tw.pink100, 2f, 16f) else Modifier)
                        .cssShadow(4f, 16f, 0f, Shade.copy(alpha = 0.05f), 16f)
                        .background(Color.White, s).border(1.dp, if (focused) Tw.pink300 else Tw.pink100, s)
                        .padding(horizontal = 37.dp, vertical = 13.dp)
                ) {
                    if (value.isEmpty()) T("ابحث برقم الطلب أو اسم المنتج...", 14f, 400, Color(0xFF9CA3AF), lh = 1.4286f, maxLines = 1)
                    field()
                }
            }
        )
        Lucide("search", 16.dp, Tw.pink400, Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
        if (value.isNotEmpty()) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).clickable { onChange("") }) {
                Lucide("x", 16.dp, Tw.pink400)
            }
        }
    }
}

@Composable
private fun Tabs(tab: String, orders: List<OrderItem>, onTab: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((id, label) in TABS) {
            val active = tab == id
            val count = if (id == "all") orders.size else orders.count { it.status == id }
            val s = RoundedCornerShape(16.dp)
            val m = if (active)
                Modifier.cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f).background(cssGrad(GDir.BR, Tw.pink500, Tw.pink600), s)
            else Modifier.background(Color.White, s).border(1.dp, Tw.pink200, s)
            Row(
                Modifier.clip(s).clickable { onTab(id) }.then(m).padding(horizontal = 15.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                T(label, 12f, 700, if (active) Color.White else Tw.pink700, lh = 1.3333f)
                Box(Modifier.background(if (active) Color.White.copy(alpha = 0.25f) else Tw.pink100, CircleShape).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    T("$count", 10f, 700, if (active) Color.White else Tw.pink700, lh = 1.3f)
                }
            }
        }
    }
}

@Composable
private fun Skeletons() {
    val inf = rememberInfiniteTransition(label = "sk")
    val a by inf.animateFloat(
        1f, 0.5f, infiniteRepeatable(tween(1000, easing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)), RepeatMode.Reverse), label = "a"
    )
    repeat(3) { Box(Modifier.fillMaxWidth().height(96.dp).alpha(a).background(Tw.pink100.copy(alpha = 0.5f), RoundedCornerShape(24.dp))) }
}

@Composable
private fun Empty(filtering: Boolean, showBrowse: Boolean, onBrowse: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.background(Tw.pink100, RoundedCornerShape(24.dp)).padding(16.dp)) {
            Lucide("shopping-bag", 40.dp, Tw.pink500)
        }
        T(if (filtering) "لا توجد نتائج مطابقة" else "لم تقم بأي طلب بعد", 16f, 800, Tw.pink900, Modifier.padding(top = 16.dp))
        T(if (filtering) "جرّب فلتر آخر" else "ابدأ بتصفح خدماتنا الرائعة", 12f, 400, Muted, Modifier.padding(top = 4.dp), lh = 1.3333f)
        if (showBrowse) {
            val s = RoundedCornerShape(16.dp)
            Box(
                Modifier.padding(top = 20.dp).pressable(0.95f, onBrowse)
                    .cssShadow(10f, 15f, -3f, Color.Black.copy(alpha = 0.1f), 16f)
                    .background(cssGrad(GDir.R, Tw.pink500, Tw.pink600), s)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) { T("تصفح الخدمات", 16f, 700, Color.White) }
        }
    }
}

@Composable
private fun OrderCard(o: OrderItem, reorderPending: Boolean, onOpen: () -> Unit, onReorder: () -> Unit) {
    val meta = metaOf(o.status)
    val card = RoundedCornerShape(24.dp)
    val r16 = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().ring(Tw.pink50, 1f, 24f)
            .cssShadow(14f, 32f, 0f, Glow.copy(alpha = 0.10f), 24f)
            .clip(card).background(Color.White)
            .background(cssGrad(GDir.BR, Color.White, Color.White, Tw.pink50.copy(alpha = 0.6f)))
            .border(1.dp, Tw.pink100, card)
    ) {
        // absolute inset-x-5 top-0 h-[3px] rounded-b-full
        Box(
            Modifier.align(Alignment.TopCenter).padding(horizontal = 21.dp).padding(top = 1.dp).fillMaxWidth().height(3.dp)
                .background(cssGrad(GDir.L, Tw.pink900, Tw.pink600, Tw.pink200), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
        )
        Column(Modifier.padding(17.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1f).clip(r16).clickable(onClick = onOpen)
                        .background(cssGrad(GDir.BR, Color.White, Tw.pink50.copy(alpha = 0.7f)))
                        .border(1.dp, Tw.pink50, r16).padding(13.dp)
                ) {
                    T(o.productName, 14f, 700, Tw.pink900, lh = 1.25f)
                    T("الهدف: ${o.targetInfo ?: ""}", 11f, 400, Muted, Modifier.padding(top = 4.dp), maxLines = 1)
                    T(rtl("#${publicOrderNumber(o.id)} • ${arDate(o.createdAt)}"), 10f, 400, Muted, Modifier.padding(top = 2.dp))
                    if (!o.notes.isNullOrEmpty()) {
                        Box(
                            Modifier.padding(top = 6.dp).fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { T(o.notes, 11f, 400, Tw.pink700, maxLines = 1) }
                    }
                }
                // text-left = physical left = End in RTL
                Column(
                    Modifier.cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f)
                        .background(Color.White, r16).background(Tw.pink50.copy(alpha = 0.7f), r16)
                        .border(1.dp, Tw.pink100, r16).padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    T(price(o.finalPrice ?: o.price), 18f, 800, Tw.pink600, lh = 1.5556f)
                    Row(
                        Modifier.padding(top = 4.dp).background(meta.bg, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Lucide(meta.icon, 12.dp, meta.fg)
                        T(meta.label, 10f, 700, meta.fg)
                    }
                }
            }
            Row(Modifier.padding(top = 12.dp).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().pressable(0.95f, onOpen)
                        .cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f)
                        .background(Color.White, r16).border(1.dp, Tw.pink100, r16).padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) { T("تفاصيل وتتبّع", 12f, 700, Tw.pink800, lh = 1.3333f) }
                Row(
                    Modifier.pressable(0.95f) { if (!reorderPending) onReorder() }
                        .alpha(if (reorderPending) 0.5f else 1f)
                        .cssShadow(8f, 18f, 0f, Shade.copy(alpha = 0.20f), 16f)
                        .background(cssGrad(GDir.L, Tw.pink600, Tw.rose600, Tw.rose700), r16)
                        .border(1.dp, Tw.pink300.copy(alpha = 0.5f), r16)
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Lucide("repeat", 14.dp, Color.White)
                    T("طلب مرة أخرى", 12f, 700, Color.White, lh = 1.3333f)
                }
            }
        }
    }
}

/* ── OrderTimelineDrawer: bottom sheet over the whole page ── */
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun OrderTimelineDrawer(open: Boolean, detail: OrderItem?, onClose: () -> Unit) {
    BackHandler(enabled = open, onBack = onClose)
    // keep the last order on screen while the sheet animates out
    var last by remember { mutableStateOf<OrderItem?>(null) }
    if (open) last = detail
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
    val slide = with(LocalDensity.current) { 60.dp.roundToPx() }
    AnimatedVisibility(open, enter = EnterTransition.None, exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                .clickable(interactionSource = null, indication = null, onClick = onClose),
            contentAlignment = Alignment.BottomCenter
        ) {
            val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            val d = last
            Column(
                Modifier.animateEnterExit(enter = EnterTransition.None, exit = slideOutVertically { slide })
                    .widthIn(max = 448.dp).fillMaxWidth().heightIn(max = maxH)
                    .cssShadow(24f, 80f, 0f, Color(0x470F172A), 24f)
                    .clip(sheet).background(Color.White).border(1.dp, Tw.pink100, sheet)
                    .clickable(interactionSource = null, indication = null) {}
            ) {
                Row(
                    Modifier.fillMaxWidth().background(cssGrad(GDir.L, Color.White, Tw.pink50.copy(alpha = 0.7f), Color.White))
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        T("طلب #${d?.id ?: ""}", 11f, 400, Muted)
                        T(d?.productName ?: "...", 16f, 800, Tw.pink900, maxLines = 1)
                    }
                    Box(Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClose).padding(6.dp)) {
                        Lucide("x", 16.dp, Tw.pink700)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Tw.pink100))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DrawerSummary(d)
                    DrawerTarget(d)
                    DrawerEvents(d?.events ?: emptyList())
                }
            }
        }
    }
}

@Composable
private fun DrawerSummary(d: OrderItem?) {
    val meta = metaOf(d?.status)
    val s = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().ring(Tw.pink100, 1f, 24f)
            .cssShadow(16f, 40f, 0f, Shade.copy(alpha = 0.24f), 24f)
            .background(cssGrad(GDir.BR, Tw.pink600, Tw.rose600, Tw.rose700), s)
            .border(1.dp, Tw.pink200.copy(alpha = 0.7f), s).padding(17.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderLivePill("مباشر")
            Lucide(meta.icon, 14.dp, Color.White)
            T(meta.label, 12f, 400, Color.White.copy(alpha = 0.95f), lh = 1.3333f)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                T("السعر", 10f, 400, Color.White.copy(alpha = 0.8f))
                T(if (d != null) price(d.finalPrice ?: d.price) else "—", 24f, 900, Color.White, lh = 1.3333f)
            }
            if (d != null) T(arDate(d.createdAt), 10f, 400, Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun DrawerTarget(d: OrderItem?) {
    val s = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().cssShadow(8f, 20f, 0f, Shade.copy(alpha = 0.06f), 16f)
            .background(Color.White, s).background(cssGrad(GDir.BR, Color.White, Tw.pink50.copy(alpha = 0.7f)), s)
            .border(1.dp, Tw.pink100, s).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        InfoRow("الهدف", d?.targetInfo ?: "")
        if (!d?.notes.isNullOrEmpty()) InfoRow("ملاحظاتك", d?.notes ?: "")
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        T(label, 12f, 400, Tw.pink700, lh = 1.3333f)
        T(value, 12f, 700, Tw.pink900, Modifier.weight(1f, fill = false).padding(end = 8.dp), lh = 1.3333f, maxLines = 1)
    }
}

@Composable
private fun DrawerEvents(events: List<OrderEventItem>) {
    val s = RoundedCornerShape(16.dp)
    val box = Modifier.fillMaxWidth().cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f)
        .background(Color.White, s).border(1.dp, Tw.pink100, s).padding(13.dp)
    Column {
        Row(
            Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Lucide("clock", 16.dp, Tw.pink500)
            T("سجل الحالة", 12f, 800, Tw.pink900, lh = 1.3333f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (e in events) {
                val m = metaOf(e.status)
                Row(box, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(m.bg, RoundedCornerShape(20.dp)).padding(6.dp)) { Lucide(m.icon, 16.dp, m.fg) }
                    Column(Modifier.weight(1f)) {
                        T(m.label, 12f, 700, Tw.pink900, lh = 1.3333f)
                        if (!e.message.isNullOrEmpty()) T(e.message, 11f, 400, Tw.pink700.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
                        T(arDate(e.createdAt), 10f, 400, Muted, Modifier.padding(top = 2.dp))
                    }
                }
            }
            if (events.isEmpty()) {
                Box(box, contentAlignment = Alignment.Center) { T("لا توجد تحديثات إضافية بعد", 12f, 400, Muted, lh = 1.3333f) }
            }
        }
    }
}

@Composable
private fun CancelOrderLink(onConfirm: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    T(if (armed) "تأكيد إلغاء الطلب" else "إلغاء الطلب", 12f, 700, Color(0xFFDC2626),
        Modifier.pressable(0.95f) { if (armed) { armed = false; onConfirm() } else armed = true }.padding(horizontal = 12.dp, vertical = 4.dp))
}
