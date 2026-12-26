package com.ovelinmall.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val PRIORITY_LABEL = mapOf("low" to "منخفضة", "normal" to "عادية", "high" to "عالية", "urgent" to "عاجلة")

private fun priorityColor(p: String): Pair<Color, Color> = when (p) {
    "normal" -> Tw.pink100 to Tw.pink700
    "high" -> Tw.orange100 to Tw.orange700
    "urgent" -> Tw.pink200 to Tw.pink800
    else -> Tw.zinc100 to Tw.zinc700
}

private val FILTERS = listOf("all" to "الكل", "open" to "مفتوحة", "waiting_user" to "بانتظارك", "resolved" to "محلولة", "closed" to "مغلقة")

/** pages/support.tsx — الواجهة فقط */
@Composable
fun SupportScreen(onNavigate: (String) -> Unit, tickets: List<Ticket>? = emptyList(), counts: TicketCounts? = null) {
    var filter by rememberSaveable { mutableStateOf("all") }
    var search by rememberSaveable { mutableStateOf("") }
    val q = search.trim()
    val filtered = (tickets ?: emptyList())
        .filter { filter == "all" || it.status == filter }
        .filter { q.isEmpty() || it.subject.contains(q) || it.id.toString().contains(q) || it.category.contains(q) }

    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Header(counts) { onNavigate("/support/new") }
            Column(
                Modifier.pullUp(20).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AgentCard()
                SearchCard(search, { search = it }, filter, { filter = it }, counts)
                if (filtered.isEmpty()) EmptyCard(tickets?.size == 0) { onNavigate("/support/new") }
                for (t in filtered) TicketCard(t) { onNavigate("/support/${t.id}") }
            }
            Spacer(Modifier.height(8.dp))
            FooterBlock()
        }
        BottomNav("/support", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Header(c: TicketCounts?, onNew: () -> Unit) {
    SupportHero(bottomOrb = true) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 40.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Lucide("life-buoy", 24.dp, Color.White)
                    }
                    Column {
                        T("مركز الدعم الفني", 12f, 400, Color.White.copy(alpha = 0.8f), lh = 1.3333f)
                        T("تذاكر المساعدة", 20f, 800, Color.White, lh = 1.4f)
                    }
                }
                val s = RoundedCornerShape(16.dp)
                Row(
                    Modifier.pressable(0.95f, onNew).cssShadow(4f, 6f, -1f, Color.Black.copy(alpha = 0.1f), 16f)
                        .background(Th.Surface, s).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Lucide("plus", 16.dp, Th.OnSurfaceSoft)
                    T("جديدة", 12f, 800, Th.OnSurfaceSoft, lh = 1.3333f)
                }
            }
            if (c != null && c.totalCount > 0) {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CounterPill("inbox", "الكل", c.totalCount, false, Modifier.weight(1f))
                    CounterPill("message-circle", "مفتوحة", c.openCount, false, Modifier.weight(1f))
                    CounterPill("bell", "رسائل", c.count, c.count > 0, Modifier.weight(1f))
                    CounterPill("alert-triangle", "عاجلة", c.urgentCount, c.urgentCount > 0, Modifier.weight(1f))
                }
            }
            if (c == null || c.totalCount == 0) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp)
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Lucide("sparkles", 16.dp, Color.White)
                    T(
                        "فريق OVELIN MALL يرد خلال دقائق غالباً. أنشئ تذكرة جديدة لأي استفسار أو مشكلة.",
                        12f, 400, Color.White.copy(alpha = 0.9f), Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CounterPill(icon: String, label: String, value: Int, accent: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val m = if (accent) modifier.background(Tw.pink500.copy(alpha = 0.4f), shape).border(2.dp, Color.White.copy(alpha = 0.4f), shape)
    else modifier.background(Color.White.copy(alpha = 0.15f), shape)
    Column(m.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Lucide(icon, 14.dp, Color.White.copy(alpha = 0.9f), Modifier.padding(bottom = 2.dp))
        T("$value", 16f, 800, Color.White)
        T(label, 9f, 400, Color.White.copy(alpha = 0.85f))
    }
}

/* ── Agent + WhatsApp Card ── */
@Composable
private fun AgentCard() {
    val uri = LocalUriHandler.current
    val inf = rememberInfiniteTransition(label = "agent")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(3500, easing = LinearEasing)), label = "spin")
    val pulse by inf.animateFloat(
        1f, 0.5f, infiniteRepeatable(tween(1000, easing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)), RepeatMode.Reverse), label = "pulse"
    )
    Column(
        Modifier.fillMaxWidth().supportCard().drawBehind {
            // -top-8, centered, w-48 h-48 bg-red-200/30 blur-3xl
            val c = Offset(size.width / 2f, 64.dp.toPx())
            val r = 224.dp.toPx()
            drawCircle(
                Brush.radialGradient(
                    0f to Tw.red200.copy(alpha = 0.20f), 0.25f to Tw.red200.copy(alpha = 0.18f),
                    0.43f to Tw.red200.copy(alpha = 0.11f), 0.71f to Tw.red200.copy(alpha = 0.04f),
                    1f to Tw.red200.copy(alpha = 0f), center = c, radius = r
                ), r, c
            )
        }.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.padding(bottom = 12.dp).size(96.dp)) {
            val red = Color(0xFFDC2626)
            val soft = Color(0xFFFCA5A5)
            Box(
                Modifier.fillMaxSize().rotate(angle - 90f).clip(CircleShape).background(
                    Brush.sweepGradient(
                        0f to red.copy(alpha = 0f), 0.45f to red.copy(alpha = 0f), 0.65f to red.copy(alpha = 0.85f),
                        0.75f to soft.copy(alpha = 0.5f), 0.88f to soft.copy(alpha = 0f), 1f to soft.copy(alpha = 0f)
                    )
                )
            )
            Box(
                Modifier.fillMaxSize().padding(3.dp)
                    .cssShadow(0f, 24f, 0f, red.copy(alpha = 0.55f), 100f)
                    .background(cssGrad(GDir.BR, Tw.red500, Tw.rose600, Tw.red700), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Lucide("user", 40.dp, Color.Black.copy(alpha = 0.15f), Modifier.offset(y = 4.dp))
                Lucide("user", 40.dp, Color.White)
            }
        }
        Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(8.dp).alpha(pulse).cssShadow(0f, 6f, 0f, Color(0xCC34D399), 100f)
                    .background(Tw.emerald400, CircleShape)
            )
            T("متاح الآن", 12f, 900, Tw.emerald600, lh = 1.3333f)
        }
        T("متوفر على مدار اليوم 24 ساعة", 14f, 900, Th.OnSurface, Modifier.padding(bottom = 16.dp), lh = 1.4286f, align = TextAlign.Center)
        val s = RoundedCornerShape(16.dp)
        Row(
            Modifier.fillMaxWidth().pressable(0.95f) { uri.openUri("https://wa.me/249902288265") }
                .cssShadow(6f, 20f, 0f, Color(0x6625D366), 16f)
                .background(cssGrad(GDir.L, Color(0xFF25D366), Color(0xFF128C7E)), s)
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WhatsAppGlyph()
            T("اضغط هنا لمراسلة الدعم عبر الواتساب", 14f, 900, Color.White, lh = 1.4286f)
        }
    }
}

/** react-icons FaWhatsapp (viewBox 448x512) in a 20x20 box */
@Composable
private fun WhatsAppGlyph() {
    val path = remember { PathParser().parsePathString(FA_WHATSAPP).toPath() }
    Canvas(Modifier.size(20.dp)) {
        val s = size.height / 512f
        withTransform({
            translate((size.width - 448f * s) / 2f, 0f)
            scale(s, s, Offset.Zero)
        }) { drawPath(path, Color.White) }
    }
}

@Composable
private fun SearchCard(search: String, onSearch: (String) -> Unit, filter: String, onFilter: (String) -> Unit, c: TicketCounts?) {
    Column(Modifier.fillMaxWidth().supportCard().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            SupportField(search, onSearch, "ابحث برقم التذكرة أو الموضوع...", Tw.pink200, padStart = 40, padEnd = 16)
            // absolute right-3 top-3 (right = start in RTL)
            Lucide("search", 16.dp, Tw.pink400, Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 12.dp))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for ((id, label) in FILTERS) {
                val active = filter == id
                val badge = when (id) {
                    "open" -> c?.openCount
                    "waiting_user" -> c?.waitingUserCount
                    "resolved" -> c?.resolvedCount
                    "all" -> c?.totalCount
                    else -> null
                }
                val s = RoundedCornerShape(20.dp) // --radius-xl: 1.25rem
                val m = if (active)
                    Modifier.cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 20f).background(Tw.pink600, s)
                else Modifier.background(Th.Surface, s).border(1.dp, Th.SurfaceLine, s)
                Row(
                    Modifier.clip(s).clickable { onFilter(id) }.then(m).padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    T(label, 11f, 700, if (active) Color.White else Th.OnSurfaceSoft)
                    if (badge != null && badge > 0) {
                        Box(Modifier.background(if (active) Th.Surface else Th.PinkTint, CircleShape).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            T("$badge", 9f, 800, Th.OnSurfaceSoft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCard(noTickets: Boolean, onNew: () -> Unit) {
    Column(Modifier.fillMaxWidth().supportCard().padding(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(bottom = 12.dp).size(64.dp).background(Th.Surface, CircleShape), contentAlignment = Alignment.Center) {
            Lucide("message-circle", 32.dp, Tw.pink500)
        }
        T(if (noTickets) "لا توجد تذاكر بعد" else "لا توجد نتائج تطابق الفلتر", 16f, 700, Th.OnSurface, align = TextAlign.Center)
        T(
            if (noTickets) "ابدأ محادثة مع فريق الدعم في أي وقت" else "جرّب تغيير الفلتر أو مسح كلمة البحث",
            12f, 400, Color(0xFF8A5C73), Modifier.padding(top = 4.dp), lh = 1.3333f, align = TextAlign.Center
        )
        if (noTickets) {
            val s = RoundedCornerShape(16.dp)
            Row(
                Modifier.padding(top = 16.dp).clip(s).clickable(onClick = onNew)
                    .background(cssGrad(GDir.R, Tw.pink500, Tw.rose600))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Lucide("plus", 16.dp, Color.White)
                T("فتح تذكرة جديدة", 14f, 700, Color.White, lh = 1.4286f)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TicketCard(t: Ticket, onClick: () -> Unit) {
    val muted = Color(0xFF8A5C73)
    Column(Modifier.fillMaxWidth().pressable(0.99f, onClick).supportCard().padding(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                T(t.subject, 16f, 700, Th.OnSurface, maxLines = 1)
                FlowRow(
                    Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val mid = Modifier.align(Alignment.CenterVertically)
                    Lucide("clock-3", 12.dp, muted, mid)
                    T(arDate(t.updatedAt), 11f, 400, muted, mid)
                    T("•", 11f, 400, muted, mid)
                    T("#${t.id}", 11f, 400, muted, mid)
                    if (t.category.isNotEmpty()) {
                        T("•", 11f, 400, muted, mid)
                        Box(mid.background(Th.Surface, RoundedCornerShape(12.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            T(t.category, 9f, 700, Th.OnSurfaceSoft)
                        }
                    }
                }
            }
            Lucide("chevron-left", 16.dp, Tw.pink400, Modifier.padding(top = 4.dp))
        }
        FlowRow(
            Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val (bg, fg) = statusColor(t.status)
            val icon = when (t.status) { "resolved" -> "check-circle-2"; "closed" -> "lock"; else -> null }
            Pill(STATUS_LABEL[t.status] ?: t.status, bg, fg, icon)
            val (pbg, pfg) = priorityColor(t.priority)
            Pill(PRIORITY_LABEL[t.priority] ?: t.priority, pbg, pfg)
            if (t.aiSentiment == "urgent") Pill("🚨 عاجلة", Tw.pink100, Tw.pink700)
            if (t.unreadForUser > 0) {
                val inf = rememberInfiniteTransition(label = "unread")
                val a by inf.animateFloat(
                    1f, 0.5f, infiniteRepeatable(tween(1000, easing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)), RepeatMode.Reverse), label = "a"
                )
                Box(Modifier.alpha(a)) { Pill("${t.unreadForUser} رسالة جديدة", Tw.pink500, Color.White) }
            }
        }
    }
}

private const val FA_WHATSAPP = "M380.9 97.1C339 55.1 283.2 32 223.9 32c-122.4 0-222 99.6-222 222 0 39.1 10.2 77.3 29.6 111L0 480l117.7-30.9c32.4 17.7 68.9 27 106.1 27h.1c122.3 0 224.1-99.6 224.1-222 0-59.3-25.2-115-67.1-157zm-157 341.6c-33.2 0-65.7-8.9-94-25.7l-6.7-4-69.8 18.3L72 359.2l-4.4-7c-18.5-29.4-28.2-63.3-28.2-98.2 0-101.7 82.8-184.5 184.6-184.5 49.3 0 95.6 19.2 130.4 54.1 34.8 34.9 56.2 81.2 56.1 130.5 0 101.8-84.9 184.6-186.6 184.6zm101.2-138.2c-5.5-2.8-32.8-16.2-37.9-18-5.1-1.9-8.8-2.8-12.5 2.8-3.7 5.6-14.3 18-17.6 21.8-3.2 3.7-6.5 4.2-12 1.4-32.6-16.3-54-29.1-75.5-66-5.7-9.8 5.7-9.1 16.3-30.3 1.8-3.7.9-6.9-.5-9.7-1.4-2.8-12.5-30.1-17.1-41.2-4.5-10.8-9.1-9.3-12.5-9.5-3.2-.2-6.9-.2-10.6-.2-3.7 0-9.7 1.4-14.8 6.9-5.1 5.6-19.4 19-19.4 46.3 0 27.3 19.9 53.7 22.6 57.4 2.8 3.7 39.1 59.7 94.8 83.8 35.2 15.2 49 16.5 66.6 13.9 10.7-1.6 32.8-13.4 37.4-26.4 4.6-13 4.6-24.1 3.2-26.4-1.3-2.5-5-3.9-10.5-6.6z"
