package com.ovelinmall.nativeapp

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual-only native translations of account.tsx, orders.tsx and support.tsx.
 *  These screens intentionally contain no account, wallet, order or ticket API calls.
 */
private object WP {
    val White = Color(0xFFFFFFFF)
    val Pink50 = Color(0xFFFDF2F8)
    val Pink100 = Color(0xFFFCE7F3)
    val Pink200 = Color(0xFFFBCFE8)
    val Pink300 = Color(0xFFF9A8D4)
    val Pink400 = Color(0xFFF472B6)
    val Pink500 = Color(0xFFEC4899)
    val Pink600 = Color(0xFFDB2777)
    val Pink700 = Color(0xFFBE185D)
    val Pink800 = Color(0xFF9D174D)
    val Pink900 = Color(0xFF831843)
    val Rose500 = Color(0xFFF43F5E)
    val Rose600 = Color(0xFFE11D48)
    val Rose700 = Color(0xFFBE123C)
    val Fuchsia700 = Color(0xFFA21CAF)
    val Text = Color(0xFF581C3A)
    val Muted = Color(0xFF8F8290)
    val Border = Color(0xFFC8C8C8).copy(alpha = 0.55f)
    val Green = Color(0xFF059669)
    val Amber = Color(0xFFD97706)
    val Blue = Color(0xFF1D4ED8)
    val Gray = Color(0xFF71717A)
}

private fun pinkHeroBrush() = Brush.linearGradient(
    colors = listOf(WP.Pink500, WP.Rose600, Color(0xFFBE185D))
)

private fun Modifier.overlapTop(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) {
        placeable.placeRelative(0, -shift)
    }
}

private fun Modifier.webCard(corner: Dp = 24.dp): Modifier {
    val shape = RoundedCornerShape(corner)
    return this
        .cssShadow(12f, 30f, -8f, Color.Black.copy(alpha = 0.065f), corner.value)
        .clip(shape)
        .background(WP.White, shape)
        .border(1.5.dp, WP.Border, shape)
}

@Composable
private fun WebFrame(
    route: String,
    onNavigate: (String) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(Modifier.fillMaxSize().background(WP.White)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 104.dp),
            content = content
        )
        BottomNav(route, onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
fun AccountScreen(onNavigate: (String) -> Unit) {
    WebFrame("/account", onNavigate) {
        AccountHero()
        Box(Modifier.fillMaxWidth().overlapTop(46.dp).padding(horizontal = 16.dp)) {
            AccountQuickActions(onNavigate)
        }
        Spacer(Modifier.height(8.dp))
        DeveloperApiCard(onNavigate)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReferralCard()
            EarningsCard()
            ReferralStats()
            EmptyFeedCard("history", "آخر العمولات", "لم تربح أي عمولة بعد. شارك رابطك لتبدأ الربح فوراً!")
            EmptyFeedCard("gift", "أصدقائي", "لم يسجل أي صديق بعد. شارك رابطك الآن!", showLive = false)
            LeaderboardCard()
            SecurityRow()
            RecentOrdersCard(onNavigate)
            ActivityCard()
            AccountMetaCard()
        }
        WebFooter()
    }
}

@Composable
private fun AccountHero() {
    Box(Modifier.fillMaxWidth().background(pinkHeroBrush())) {
        Box(
            Modifier.offset(x = 206.dp, y = (-74).dp).size(286.dp)
                .background(Brush.radialGradient(listOf(Color(0x66F9A8D4), Color.Transparent)), CircleShape)
        )
        Box(
            Modifier.align(Alignment.BottomStart).offset(x = (-66).dp, y = 72.dp).size(228.dp)
                .background(Brush.radialGradient(listOf(Color(0x55FDA4AF), Color.Transparent)), CircleShape)
        )
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 66.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Lucide("sparkles", 14.dp, Color.White)
                    T("OVELIN MALL", 11f, 700, Color.White.copy(alpha = 0.85f), spacing = 0.02f)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.25f))
                        .clickable { }.padding(10.dp)
                ) { Lucide("log-out", 17.dp, Color.White) }
            }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White.copy(alpha = 0.22f), style = Stroke(width = 3.dp.toPx()))
                    drawArc(
                        Brush.sweepGradient(listOf(Color(0xFFFDE68A), Color.White, WP.Pink200, Color(0xFFFDE68A))),
                        -90f, 1.8f, false, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Box(
                    Modifier.size(96.dp).background(
                        Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316))), CircleShape
                    ).border(4.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    T("U", 34f, 900, Color.White)
                    Box(Modifier.align(Alignment.BottomEnd).padding(1.dp).size(17.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(12.dp).background(Color(0xFF34D399), CircleShape))
                    }
                }
                T("👑", 23f, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp))
            }
            Spacer(Modifier.height(14.dp))
            T("مرحباً بعودتك", 12f, 500, Color.White.copy(alpha = 0.86f))
            T("اسم المستخدم", 30f, 900, Color.White, spacing = 0.02f, shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.12f), androidx.compose.ui.geometry.Offset(0f, 1f), 2f))
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.28f))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Lucide("crown", 14.dp, Color.White)
                T("عضوية برونزي", 11f, 800, Color.White)
                T("🥉", 12f)
            }
            Row(Modifier.widthIn(max = 280.dp).fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroMetric("نقاط VIP", "0", Modifier.weight(1f))
                HeroMetric("نحو فضي", "0%", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp)).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        T(label, 10f, 500, Color.White.copy(alpha = 0.86f))
        T(value, 18f, 900, Color.White)
    }
}

private data class ActionItem(
    val icon: String, val label: String, val sub: String, val route: String,
    val colors: List<Color>, val disabled: Boolean = false
)

@Composable
private fun AccountQuickActions(onNavigate: (String) -> Unit) {
    val items = listOf(
        ActionItem("crown", "الفخامة", "نقاط/سحوبات", "/lounge", listOf(Color(0xFFFBBF24), WP.Pink500), true),
        ActionItem("send", "تحويلات", "P2P/هدايا", "/transfers", listOf(WP.Pink500, WP.Pink600), true),
        ActionItem("wallet", "المحفظة", "شحن/سحب", "/wallet", listOf(WP.Pink500, WP.Rose600)),
        ActionItem("circle-dollar-sign", "إضافة أموال", "طرق الدفع", "/wallet", listOf(Color(0xFFEF4444), WP.Rose600)),
        ActionItem("shopping-bag", "طلباتي", "0 طلب", "/orders", listOf(WP.Pink500, WP.Pink600)),
        ActionItem("key", "أكواد الألعاب", "أكواد مشترياتي", "/my-codes", listOf(Color(0xFF059669), Color(0xFF0F766E))),
        ActionItem("life-buoy", "الدعم", "تذاكرك", "/support", listOf(WP.Pink500, WP.Pink600)),
        ActionItem("gift", "إحالاتي", "0 • 5%", "/referrals", listOf(WP.Pink600, WP.Rose600)),
        ActionItem("shield", "الأمان", "كلمة المرور", "/security", listOf(WP.Rose600, WP.Pink700)),
        ActionItem("help-circle", "المساعدة", "FAQ/حالة", "/help", listOf(WP.Pink400, WP.Pink500)),
        ActionItem("heart", "المفضلة", "منتجاتي", "/wishlist", listOf(WP.Pink500, WP.Pink600)),
        ActionItem("bell", "الإشعارات", "الجديد", "/notifications", listOf(WP.Pink500, WP.Pink600)),
        ActionItem("gift", "بطاقات الهدايا", "إرسال/استرداد", "/gift-cards", listOf(Color(0xFFFBBF24), WP.Pink500), true),
        ActionItem("trophy", "الجوائز", "سحوبات", "/prizes", listOf(Color(0xFFF59E0B), WP.Pink500), true),
        ActionItem("activity", "حالة النظام", "الخوادم", "/status", listOf(Color(0xFF10B981), Color(0xFF0F766E)), true)
    )
    Column(Modifier.webCard(24.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(4).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { item ->
                    ActionChip(item, Modifier.weight(1f)) { if (!item.disabled) onNavigate(item.route) }
                }
                repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ActionChip(item: ActionItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 82.dp).then(if (item.disabled) Modifier.alpha(0.46f) else Modifier)
            .clip(RoundedCornerShape(16.dp)).background(WP.White, RoundedCornerShape(16.dp))
            .border(1.5.dp, WP.Border, RoundedCornerShape(16.dp)).clickable(enabled = !item.disabled, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(34.dp).background(Brush.linearGradient(item.colors), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Lucide(item.icon, 16.dp, Color.White) }
        Spacer(Modifier.height(5.dp))
        T(item.label, 10.5f, 850, WP.Pink900, maxLines = 1, align = TextAlign.Center)
        T(item.sub, 8.7f, 400, WP.Muted, maxLines = 1, align = TextAlign.Center)
    }
}

@Composable
private fun DeveloperApiCard(onNavigate: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFD60063), Color(0xFFE51B7B), Color(0xFF7C1D68))))
            .clickable { onNavigate("/developer-api") }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp)).border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Lucide("code-2", 20.dp, Color.White)
        }
        Column(Modifier.weight(1f)) {
            T("واجهة المطوّرين API", 14f, 900, Color.White)
            T("اربط موقعك واختر الخدمات المسموح بها لكل مفتاح", 10f, 500, Color.White.copy(alpha = 0.82f), maxLines = 2)
        }
        Lucide("chevron-left", 16.dp, Color.White)
    }
}

@Composable
private fun ReferralCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
            Brush.linearGradient(listOf(WP.Pink500, WP.Pink600, WP.Rose700))
        ).cssShadow(18f, 46f, -14f, WP.Pink700.copy(alpha = 0.45f), 24f).padding(20.dp)
    ) {
        T("كود الإحالة الخاص بك", 23f, 900, Color.White, lh = 1.2f)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.30f)).padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            T("OVELIN", 20f, 900, Color.White, spacing = 0.08f)
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("copy", 13.dp, WP.Pink600)
                T("نسخ", 11f, 800, WP.Pink600)
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.25f)).padding(10.dp)) {
            T("رابط الدعوة", 10f, 500, Color.White.copy(alpha = 0.82f))
            T("ovelinmall.com/register?ref=OVELIN", 11f, 800, Color.White, maxLines = 1)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color.White).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Lucide("copy", 15.dp, WP.Pink600)
            Spacer(Modifier.width(7.dp))
            T("نسخ رابط الدعوة", 13f, 800, WP.Pink600)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SharePill("واتساب", Color(0xFF10B981), Modifier.weight(1f))
            SharePill("تيليجرام", Color(0xFF0EA5E9), Modifier.weight(1f))
            SharePill("تويتر", Color(0xFF18181B), Modifier.weight(1f))
            SharePill("فيسبوك", Color(0xFF2563EB), Modifier.weight(1f))
        }
    }
}

@Composable
private fun SharePill(label: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(color).padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
        T(label, 10f, 800, Color.White, align = TextAlign.Center)
    }
}

@Composable
private fun EarningsCard() {
    Column(Modifier.fillMaxWidth().webCard().padding(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Lucide("bar-chart-3", 17.dp, WP.Pink500)
            T("أرباحي", 14f, 900, WP.Pink900)
            LiveBadge()
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            MetricCard("هذا الشهر", "$0.00", Modifier.weight(1f), WP.Pink50)
            MetricCard("الشهر الماضي", "$0.00", Modifier.weight(1f), Color(0xFFFFF1F2))
            MetricCard("إجمالي", "$0.00", Modifier.weight(1f), WP.Pink50)
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier, bg: Color) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(WP.White, bg))).padding(vertical = 12.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(label, 9.5f, 600, WP.Pink700, align = TextAlign.Center, maxLines = 1)
        T(value, 14f, 900, WP.Pink900, align = TextAlign.Center)
        T("USD", 9f, 600, WP.Pink700)
    }
}

@Composable
private fun ReferralStats() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).webCard().padding(14.dp)) {
            Box(Modifier.background(WP.Pink100, RoundedCornerShape(12.dp)).padding(9.dp)) { Lucide("users", 20.dp, WP.Pink600) }
            Spacer(Modifier.height(7.dp))
            T("0", 30f, 900, WP.Pink900)
            T("إجمالي الإحالات", 11f, 500, WP.Muted)
        }
        Column(Modifier.weight(1f).webCard().padding(14.dp)) {
            Box(Modifier.background(Color(0xFFFFE4E6), RoundedCornerShape(12.dp)).padding(9.dp)) { Lucide("trending-up", 20.dp, WP.Rose600) }
            Spacer(Modifier.height(7.dp))
            T("$0.00", 25f, 900, WP.Rose700)
            T("إجمالي الأرباح", 11f, 500, WP.Muted)
        }
    }
}

@Composable
private fun EmptyFeedCard(icon: String, title: String, message: String, showLive: Boolean = true) {
    Column(Modifier.fillMaxWidth().webCard().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Lucide(icon, 17.dp, WP.Pink500)
            T(title, 14f, 850, WP.Pink900)
            if (showLive) LiveBadge()
        }
        Spacer(Modifier.height(16.dp))
        T(message, 11f, 500, WP.Muted, Modifier.fillMaxWidth(), align = TextAlign.Center, lh = 1.55f)
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun LeaderboardCard() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).border(1.dp, WP.Pink100, RoundedCornerShape(24.dp))) {
        Row(
            Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(WP.Rose600, WP.Pink600, WP.Fuchsia700))).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(38.dp).background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Lucide("trophy", 21.dp, Color(0xFFFDE68A))
            }
            Column {
                T("أفضل المُحيلين", 15f, 900, Color.White, lh = 1.2f)
                T("قائمة الشرف الحية", 10f, 500, Color.White.copy(alpha = 0.78f))
            }
        }
        Column(Modifier.fillMaxWidth().background(WP.White).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("🏆", 30f)
            Spacer(Modifier.height(6.dp))
            T("كن أول من يدخل قائمة الشرف!", 11f, 800, WP.Pink700)
        }
    }
}

@Composable
private fun SecurityRow() {
    Row(Modifier.fillMaxWidth().webCard().clickable { }.padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.background(Color(0xFFFEF3C7), RoundedCornerShape(14.dp)).padding(10.dp)) { Lucide("lock", 20.dp, WP.Amber) }
        Column(Modifier.weight(1f)) {
            T("الأمان", 13f, 850, WP.Pink900)
            T("تغيير كلمة المرور", 10.5f, 500, WP.Muted)
        }
        Lucide("chevron-left", 16.dp, WP.Pink400)
    }
}

@Composable
private fun RecentOrdersCard(onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().webCard().padding(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Lucide("sparkles", 16.dp, WP.Pink500)
                T("آخر الطلبات", 13f, 850, WP.Pink900)
                LiveBadge()
            }
            Row(Modifier.clickable { onNavigate("/orders") }, verticalAlignment = Alignment.CenterVertically) {
                T("الكل", 11f, 800, WP.Pink600)
                Lucide("chevron-left", 14.dp, WP.Pink600)
            }
        }
        Spacer(Modifier.height(20.dp))
        T("لا توجد طلبات بعد", 11f, 500, WP.Muted, Modifier.fillMaxWidth(), align = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(12.dp)).background(WP.Pink50).clickable { onNavigate("/") }.padding(horizontal = 14.dp, vertical = 8.dp)) {
            T("ابدأ التسوق", 10.5f, 800, WP.Pink600)
        }
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun ActivityCard() {
    Column(Modifier.fillMaxWidth().webCard().padding(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Lucide("activity", 16.dp, WP.Pink500)
                T("سجل النشاط", 13f, 850, WP.Pink900)
                LiveBadge()
            }
            Lucide("refresh-ccw", 14.dp, WP.Pink600)
        }
        Spacer(Modifier.height(14.dp))
        T("لا يوجد نشاط بعد", 11f, 500, WP.Muted, Modifier.fillMaxWidth(), align = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AccountMetaCard() {
    Column(Modifier.fillMaxWidth().webCard().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MetaRow("عضو منذ", "—")
        MetaRow("كود الإحالة", "OVELIN")
        MetaRow("إجمالي الأنشطة", "0")
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        T(label, 10.5f, 500, WP.Pink800)
        T(value, 10.5f, 850, WP.Pink900)
    }
}

@Composable
private fun LiveBadge() {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFE8F9F0)).padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(5.dp).background(Color(0xFF10B981), CircleShape))
        T("مباشر", 8f, 800, Color(0xFF059669))
    }
}

@Composable
fun OrdersScreen(onNavigate: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("all") }
    val tabs = listOf("all" to "الكل", "pending" to "قيد الانتظار", "processing" to "قيد التنفيذ", "completed" to "مكتمل", "cancelled" to "ملغي")
    WebFrame("/orders", onNavigate) {
        PageHeaderNative("طلباتي", "تتبّع تنفيذ خدماتك لحظياً", onBack = { onNavigate("/account") })
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(WP.White, WP.Pink50, WP.White)))
                    .border(1.dp, WP.Pink100, RoundedCornerShape(24.dp)).cssShadow(8f, 22f, -6f, WP.Pink600.copy(alpha = 0.10f), 24f)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(7.dp).background(Color(0xFF10B981), CircleShape))
                    T("يتم التحديث تلقائياً كل 5 ثواني", 10.5f, 600, WP.Pink800)
                }
                Lucide("refresh-ccw", 15.dp, WP.Pink600)
            }
            SearchField(search, { search = it }, "ابحث برقم الطلب أو اسم المنتج...")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { (id, label) ->
                    val active = selected == id
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (active) Brush.linearGradient(listOf(WP.Pink500, WP.Pink600)) else Brush.linearGradient(listOf(WP.White, WP.White)))
                            .border(1.dp, if (active) Color.Transparent else WP.Pink200, RoundedCornerShape(16.dp))
                            .clickable { selected = id }.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        T(label, 10.5f, 800, if (active) Color.White else WP.Pink700)
                        Box(Modifier.background(if (active) Color.White.copy(alpha = 0.25f) else WP.Pink100, CircleShape).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            T("0", 9f, 850, if (active) Color.White else WP.Pink700)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(76.dp).background(Brush.linearGradient(listOf(WP.Pink100, WP.Pink50)), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                    Lucide("shopping-bag", 39.dp, WP.Pink500)
                }
                Spacer(Modifier.height(14.dp))
                T(if (search.isNotBlank() || selected != "all") "لا توجد نتائج مطابقة" else "لم تقم بأي طلب بعد", 16f, 900, WP.Pink900)
                Spacer(Modifier.height(4.dp))
                T(if (search.isNotBlank() || selected != "all") "جرّب فلتر آخر" else "ابدأ بتصفح خدماتنا الرائعة", 11f, 500, WP.Muted)
                if (search.isBlank() && selected == "all") {
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(WP.Pink500, WP.Pink600))).clickable { onNavigate("/") }.padding(horizontal = 22.dp, vertical = 12.dp)) {
                        T("تصفح الخدمات", 12f, 900, Color.White)
                    }
                }
            }
        }
        WebFooter()
    }
}

@Composable
private fun PageHeaderNative(title: String, subtitle: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(WP.White)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.background(Brush.linearGradient(listOf(WP.Pink400, WP.Pink500, WP.Pink600)), RoundedCornerShape(16.dp)).padding(2.dp)) {
                Box(Modifier.background(WP.White, RoundedCornerShape(14.dp)).clickable { onBack() }.padding(8.dp)) {
                    Lucide("arrow-right", 20.dp, WP.Pink700)
                }
            }
            Column(Modifier.weight(1f)) {
                T(title, 18f, 900, WP.Pink900, lh = 1.2f)
                T(subtitle, 11f, 650, WP.Pink700.copy(alpha = 0.82f), maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(WP.Pink100.copy(alpha = 0.7f)))
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(WP.White)
            .border(1.dp, WP.Pink100, RoundedCornerShape(16.dp)).cssShadow(4f, 14f, -5f, WP.Pink900.copy(alpha = 0.05f), 16f)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Lucide("search", 17.dp, WP.Pink400)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) T(placeholder, 11.5f, 400, WP.Muted)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = WP.Pink900, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.clickable { onValueChange("") }) { Lucide("x", 15.dp, WP.Pink400) }
        }
    }
}

@Composable
fun SupportScreen(onNavigate: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("all") }
    val uri = LocalUriHandler.current
    val filters = listOf("all" to "الكل", "open" to "مفتوحة", "waiting_user" to "بانتظارك", "resolved" to "محلولة", "closed" to "مغلقة")
    WebFrame("/support", onNavigate) {
        Box(Modifier.fillMaxWidth().background(pinkHeroBrush())) {
            Box(Modifier.offset(x = 210.dp, y = (-30).dp).size(192.dp).background(Brush.radialGradient(listOf(Color(0x66F9A8D4), Color.Transparent)), CircleShape))
            Box(Modifier.align(Alignment.BottomStart).offset(x = (-55).dp, y = 42.dp).size(160.dp).background(Brush.radialGradient(listOf(Color(0x44FDA4AF), Color.Transparent)), CircleShape))
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(48.dp).background(Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                            Lucide("life-buoy", 25.dp, Color.White)
                        }
                        Column {
                            T("مركز الدعم الفني", 11f, 500, Color.White.copy(alpha = 0.82f))
                            T("تذاكر المساعدة", 21f, 900, Color.White, lh = 1.18f)
                        }
                    }
                    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Lucide("plus", 15.dp, WP.Pink600)
                        T("جديدة", 11f, 900, WP.Pink600)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Lucide("sparkles", 16.dp, Color.White)
                    T("فريق OVELIN MALL يرد خلال دقائق غالباً. أنشئ تذكرة جديدة لأي استفسار أو مشكلة.", 11f, 500, Color.White.copy(alpha = 0.94f), modifier = Modifier.weight(1f), lh = 1.5f)
                }
            }
        }
        Column(Modifier.fillMaxWidth().overlapTop(20.dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SupportAgentCard { uri.openUri("https://wa.me/249902288265") }
            Column(Modifier.fillMaxWidth().webCard().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchField(search, { search = it }, "ابحث برقم التذكرة أو الموضوع...")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    filters.forEach { (id, label) ->
                        val active = selected == id
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(if (active) Brush.linearGradient(listOf(WP.Pink600, WP.Pink600)) else Brush.linearGradient(listOf(WP.White, WP.White)))
                                .border(1.dp, if (active) Color.Transparent else WP.Pink200, RoundedCornerShape(12.dp))
                                .clickable { selected = id }.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) { T(label, 10f, 800, if (active) Color.White else WP.Pink700) }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().webCard().padding(horizontal = 20.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(64.dp).background(WP.White, CircleShape), contentAlignment = Alignment.Center) {
                    Lucide("message-circle", 34.dp, WP.Pink500)
                }
                Spacer(Modifier.height(10.dp))
                T(if (search.isBlank() && selected == "all") "لا توجد تذاكر بعد" else "لا توجد نتائج تطابق الفلتر", 14f, 850, WP.Pink900)
                Spacer(Modifier.height(4.dp))
                T(if (search.isBlank() && selected == "all") "ابدأ محادثة مع فريق الدعم في أي وقت" else "جرّب تغيير الفلتر أو مسح كلمة البحث", 10.5f, 500, WP.Muted, align = TextAlign.Center)
                if (search.isBlank() && selected == "all") {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(WP.Pink500, WP.Rose600))).padding(horizontal = 17.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Lucide("plus", 14.dp, Color.White)
                        T("فتح تذكرة جديدة", 11f, 850, Color.White)
                    }
                }
            }
        }
        WebFooter()
    }
}

@Composable
private fun SupportAgentCard(onWhatsApp: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "support-agent-ring")
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3500, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "ring-rotation"
    )
    Column(Modifier.fillMaxWidth().webCard().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }
                    .border(4.dp, WP.Rose600, CircleShape)
            )
            Box(Modifier.size(90.dp).background(Brush.linearGradient(listOf(Color(0xFFEF4444), WP.Rose600, Color(0xFFB91C1C))), CircleShape), contentAlignment = Alignment.Center) {
                Lucide("user", 42.dp, Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).background(Color(0xFF34D399), CircleShape))
            T("متاح الآن", 11f, 900, Color(0xFF059669))
        }
        Spacer(Modifier.height(3.dp))
        T("متوفر على مدار اليوم 24 ساعة", 13f, 900, WP.Pink900)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF25D366), Color(0xFF128C7E))))
                .cssShadow(6f, 20f, -7f, Color(0xFF25D366).copy(alpha = 0.42f), 16f)
                .clickable(onClick = onWhatsApp).padding(vertical = 14.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BrandIcon(ChatbotPath, 20.dp, Color.White)
            Spacer(Modifier.width(9.dp))
            T("اضغط هنا لمراسلة الدعم عبر الواتساب", 11.5f, 900, Color.White)
        }
    }
}

@Composable
private fun WebFooter() {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 24.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
                Brush.linearGradient(listOf(WP.Pink600, WP.Rose600, Color(0xFFBE185D)))
            ).cssShadow(20f, 60f, -20f, WP.Pink700.copy(alpha = 0.35f), 24f).padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lucide("sparkles", 19.dp, Color.White)
                T("متجرك الموثوق رقم 1", 13f, 700, Color.White.copy(alpha = 0.90f))
            }
            Spacer(Modifier.height(8.dp))
            T("OVELIN MALL", 24f, 900, Color.White, lh = 1.25f)
            Spacer(Modifier.height(4.dp))
            T("يثق بنا آلاف العملاء يومياً — ولسبب وجيه. آلاف الطلبات المكتملة بنجاح، ثقتك هي أهم ما نملك. خدمة موثوقة، تسليم مضمون، ورضاك خطنا الأحمر. لا نُقدّم وعوداً فارغة — أرقامنا تتكلم عن نفسها. كل طلب نُنفّذه أمانة — وكل عميل راضٍ شهادة نفخر بها.", 11.5f, 500, Color.White.copy(alpha = 0.90f), lh = 1.62f)
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FooterFeature("shield-check", "دفع آمن", "رصيد محفوظ بالكامل", Modifier.weight(1f))
                FooterFeature("headphones", "دعم 24/7", "رد خلال دقائق", Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(18.dp))
        T("OVELIN MALL © 2026", 10f, 500, WP.Pink400.copy(alpha = 0.65f), Modifier.fillMaxWidth(), align = TextAlign.Center, spacing = 0.02f)
    }
}

@Composable
private fun FooterFeature(icon: String, title: String, sub: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)).padding(11.dp)) {
        Lucide(icon, 20.dp, Color.White)
        Spacer(Modifier.height(4.dp))
        T(title, 11f, 850, Color.White)
        T(sub, 9f, 500, Color.White.copy(alpha = 0.82f))
    }
}
