package com.ovelinmall.nativeapp

import kotlinx.coroutines.launch
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

private fun c(v: Long) = Color(0xFF000000 or v)
private val P100 = c(0xFCE7F3); private val P200 = c(0xFBCFE8); private val P400 = c(0xF472B6); private val P500 = c(0xEC4899)
private val P600 = c(0xDB2777); private val P700 = c(0xBE185D); private val P900 = c(0x831843)
private val R600 = c(0xE11D48); private val Muted = c(0x64748B); private val Amber = c(0xFBBF24)
private val r12 = RoundedCornerShape(12.dp); private val r16 = RoundedCornerShape(16.dp); private val r24 = RoundedCornerShape(24.dp)
private fun w(a: Float) = Color.White.copy(alpha = a)

private class Chip(val route: String, val icon: String, val label: String, val sub: String, val from: Color, val to: Color, val off: Boolean = false)
private val CHIPS = listOf(
    Chip("/lounge", "crown", "الفخامة", "نقاط/سحوبات", Amber, P500, true),
    Chip("/transfers", "send", "تحويلات", "P2P/هدايا", P500, P500, true),
    Chip("/wallet", "wallet", "المحفظة", "شحن/سحب", P500, R600),
    Chip("/wallet", "circle-dollar-sign", "إضافة أموال", "طرق الدفع", c(0xEF4444), R600),
    Chip("/orders", "shopping-bag", "طلباتي", "0 طلب", P500, P500),
    Chip("/support", "life-buoy", "الدعم", "تذاكرك", P500, P500),
    Chip("/referrals", "gift", "إحالاتي", "0 • 5%", P600, R600),
    Chip("/security", "shield", "الأمان", "كلمة المرور", R600, P700),
    Chip("/help", "circle-help", "المساعدة", "FAQ/حالة", P400, P500),
    Chip("/wishlist", "heart", "المفضلة", "منتجاتي", P500, P600),
    Chip("/notifications", "bell", "الإشعارات", "الجديد", P500, P500),
    Chip("/gift-cards", "gift", "بطاقات الهدايا", "إرسال/استرداد", Amber, P500, true),
    Chip("/prizes", "trophy", "الجوائز", "سحوبات", c(0xF59E0B), P500, true),
    Chip("/status", "activity", "حالة النظام", "الخوادم", c(0x10B981), c(0x14B8A6), true)
)

private fun Modifier.fancy(shape: RoundedCornerShape = r24) = background(Color.White, shape).border(2.dp, Color(0x8CC8C8C8), shape)

/** pages/account.tsx */
@Composable
fun AccountScreen(onNavigate: (String) -> Unit, username: String = "—", referralCode: String = "—", d: AccountData = AccountData()) {
    var password by remember { mutableStateOf(false) }
    var logout by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Hero(username, d, onNavigate) { logout = true }
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Referral(referralCode, d.signupBonus, d.referralEnabled)
                Earnings(d)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Kpi("users", "${d.totalReferrals}", "إجمالي الإحالات", P600, P100, P900, Modifier.weight(1f))
                    Kpi("trending-up", "${money(d.totalEarned)} ج.س", "إجمالي الأرباح", R600, c(0xFFE4E6), c(0xBE123C), Modifier.weight(1f))
                }
                Section("history", "آخر العمولات") { if (d.commissions.isEmpty()) Empty("لم تربح أي عمولة بعد. شارك رابطك لتبدأ الربح فوراً!") else CommissionRows(d.commissions) }
                Section("gift", "أصدقائي", live = false) { if (d.friends.isEmpty()) Empty("لم يسجل أي صديق بعد. شارك رابطك الآن!") else FriendRows(d.friends) }
                Leaderboard(d.leaders)
                Row(Modifier.fillMaxWidth().pressable(0.99f) { password = true }.fancy().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(c(0xFEF3C7), r16).padding(10.dp)) { Lucide("lock", 20.dp, c(0xD97706)) }
                    Column(Modifier.weight(1f)) { T("الأمان", 14f, 700, P900); T("تغيير كلمة المرور", 11f, 400, Muted) }
                    Lucide("chevron-left", 16.dp, P400)
                }
                Section("sparkles", "آخر الطلبات") {
                    if (d.orders.isNotEmpty()) OrderRows(d.orders) { onNavigate("/orders") }
                    else {
                    Empty("لا توجد طلبات بعد")
                    Box(Modifier.align(Alignment.CenterHorizontally).clickable { onNavigate("/categories") }.padding(horizontal = 16.dp, vertical = 8.dp)) { T("ابدأ التسوق", 12f, 700, P600) }
                    }
                }
                Section("activity", "سجل النشاط") {
                    Box(Modifier.align(Alignment.End).padding(bottom = 6.dp)) { Lucide("refresh-ccw", 14.dp, P600) }
                    if (d.activity.isEmpty()) Empty("لا يوجد نشاط بعد") else ActivityRows(d.activity)
                }
                Column(Modifier.fillMaxWidth().fancy().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((k, v) in listOfNotNull("عضو منذ" to d.memberSince, "كود الإحالة" to referralCode, d.referredBy?.let { "تمت دعوتك بواسطة" to it }, "إجمالي الأنشطة" to "${d.activity.size}")) Row {
                        T(k, 11f, 400, c(0x9D174D).copy(alpha = 0.8f), Modifier.weight(1f)); T(v, 11f, 700, P900)
                    }
                }
            }
            AdminPanelButton(if (ADMIN_PREVIEW) "owner" else d.adminRole) { onNavigate("/admin") }
            FooterBlock()
        }
        BottomNav("/account", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
    if (logout) LogoutDialog { logout = false }
    if (password) ChangePasswordModal { password = false }
}

@Composable
private fun Hero(username: String, d: AccountData, onNavigate: (String) -> Unit, onLogout: () -> Unit) {
    val tier = tierFor(d.spent)
    Box {
        Column {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(0.dp)).background(cssGrad(GDir.BR, P500, R600, P700))) {
                Box(Modifier.align(Alignment.TopStart).offset(x = (-80).dp, y = (-80).dp).size(288.dp).orb(Color(0x66F9A8D4)))
                Box(Modifier.align(Alignment.BottomEnd).offset(x = 48.dp, y = 64.dp).size(224.dp).orb(Color(0x59FDA4AF)))
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Lucide("sparkles", 14.dp, w(0.8f)); T("OVELIN MALL", 11f, 400, w(0.8f), Modifier.weight(1f))
                        NotificationBell(d.notifications, onNavigate)
                        HeadButton("log-out", onLogout)
                    }
                    Avatar(username.take(1).uppercase(), tier.progress, tier.cur, d.spent >= 500)
                    T("مرحباً بعودتك", 12f, 400, w(0.85f), Modifier.padding(top = 16.dp))
                    T(username, 30f, 900, Color.White)
                    d.displayId?.let { IdBadge(it) }
                    Box(Modifier.padding(top = 8.dp).background(w(0.3f), CircleShape).border(1.dp, w(0.3f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Lucide("crown", 14.dp, Color.White); T("عضوية ${tier.cur.level} ${tier.cur.icon}", 11f, 800, Color.White)
                        }
                    }
                    Row(Modifier.padding(top = 12.dp).widthIn(max = 280.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((k, v) in listOf("نقاط VIP" to "${Math.round(d.spent)}", "نحو ${tier.next.level}" to "${tier.progress}%")) Column(Modifier.weight(1f).background(w(0.25f), r16).border(1.dp, w(0.2f), r16).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            T(k, 10f, 400, w(0.8f)); T(v, 18f, 900, Color.White)
                        }
                    }
                }
            }
        }
    }
    // -mt-12 : draw the chips 48dp up over the header
    Box(Modifier.overlapTop(48).padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        Column(Modifier.fillMaxWidth().cssShadow(20f, 50f, -15f, Color(0x73EC4899), 24f).fancy().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in CHIPS.chunked(4)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (chip in row) {
                    val sub = when (chip.route) { "/orders" -> "${d.orders.size} طلب"; "/referrals" -> "${d.totalReferrals} • 5%"; else -> chip.sub }
                    ActionChip(chip, sub, Modifier.weight(1f)) { onNavigate(chip.route) }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** negative top margin */
private fun Modifier.overlapTop(dp: Int) = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val o = dp.dp.roundToPx()
    layout(p.width, (p.height - o).coerceAtLeast(0)) { p.placeRelative(0, -o) }
}

@Composable
private fun HeadButton(icon: String, onClick: () -> Unit) {
    Box(Modifier.pressable(0.95f, onClick).background(w(0.25f), r16).padding(10.dp)) { Lucide(icon, 16.dp, Color.White) }
}

@Composable
private fun Avatar(letter: String, progress: Int, tier: Tier, vip: Boolean) {
    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.requiredSize(136.dp)) {
            val halo = 68.dp.toPx()
            drawCircle(Brush.radialGradient(0f to Color(0x80EC4899), 0.65f to Color(0x00EC4899), center = center, radius = halo * 1.414f), halo)
            drawCircle(Brush.sweepGradient(listOf(P500, P400, P400, c(0xF9A8D4), P500), center), 47.5.dp.toPx(), style = Stroke(7.dp.toPx()))
        }
        Box(Modifier.size(96.dp).cssShadow(0f, 40f, 0f, Color(0xB3EC4899), 48f).background(cssGrad(GDir.BR, tier.colors), CircleShape).border(4.dp, w(0.6f), CircleShape), contentAlignment = Alignment.Center) {
            T(letter, 30f, 900, Color.White)
        }
        if (vip) T("👑", 24f, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-20).dp))
        Box(Modifier.align(Alignment.BottomEnd).size(16.dp).background(c(0x34D399), CircleShape).border(2.dp, Color.White, CircleShape))
        Canvas(Modifier.requiredSize(112.dp)) {
            val r = size.width * 0.46f
            val s = Stroke(size.width * 0.03f)
            drawCircle(w(0.2f), r, style = s)
            if (progress > 0) drawArc(Color.White, -90f, progress * 3.6f, false, center - androidx.compose.ui.geometry.Offset(r, r), androidx.compose.ui.geometry.Size(r * 2, r * 2), style = s)
        }
    }
}

@Composable
private fun ActionChip(chip: Chip, sub: String, modifier: Modifier, onClick: () -> Unit) {
    // disabled: grayscale opacity-45
    fun tone(x: Color): Color { if (!chip.off) return x; val g = 0.2126f * x.red + 0.7152f * x.green + 0.0722f * x.blue; return Color(g, g, g) }
    val base = if (chip.off) modifier.alpha(0.45f) else modifier.pressable(onClick = onClick)
    Column(base.fancy(r16).padding(vertical = 10.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.background(cssGrad(GDir.BR, tone(chip.from), tone(chip.to)), r12).padding(8.dp)) { Lucide(chip.icon, 16.dp, Color.White) }
        T(chip.label, 11f, 800, tone(P900), Modifier.padding(top = 6.dp), align = TextAlign.Center)
        T(sub, 9.5f, 400, Muted, maxLines = 1)
    }
}

@Composable
private fun Referral(code: String, bonus: Double, enabled: Boolean) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { kotlinx.coroutines.delay(1500); copied = false } }
    val link = "https://ovelinmall.com/register?ref=$code"
    fun copy() { clipboard.setText(AnnotatedString(link)); copied = true }
    Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, P500, P600, c(0xBE123C)), r24).padding(24.dp)) {
        if (bonus > 0 && enabled) Box(Modifier.padding(bottom = 8.dp).background(Color(0x40FACC15), CircleShape).border(1.dp, Color(0x66FDE047), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
            T("🎁 مكافأة التسجيل ${money(bonus)} ج.س", 12f, 800, c(0xFEF9C3))
        }
        if (!enabled) Row(Modifier.padding(bottom = 12.dp).fillMaxWidth().background(Color(0x66DC2626), r16).border(1.dp, Color(0x99F87171), r16).padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide("alert-circle", 16.dp, c(0xFECACA))
            Column { T("نظام الإحالة موقوف حالياً", 12f, 800, Color.White); T("لن تُمنح أي مكافآت ريثما يُعاد تفعيله", 11f, 400, c(0xFECACA)) }
        }
        T("كود الإحالة الخاص بك", 24f, 900, Color.White)
        Row(Modifier.padding(top = 16.dp).fillMaxWidth().background(w(0.3f), r16).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            T(code, 20f, 800, Color.White, Modifier.weight(1f), spacing = 0.1f)
            Row(Modifier.pressable(0.95f) { copy() }.background(Color.White, r12).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("copy", 14.dp, P600); T(if (copied) "تم" else "نسخ", 12f, 700, P600)
            }
        }
        Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(w(0.25f), r16).padding(horizontal = 12.dp, vertical = 10.dp)) {
            T("رابط الدعوة", 10f, 400, w(0.8f)); T("\u200E$link", 12f, 700, Color.White, maxLines = 1)
        }
        Box(Modifier.padding(top = 16.dp).fillMaxWidth().pressable(0.95f) { copy() }.background(Color.White, r16).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            T(if (copied) "✓ تم نسخ رابط الدعوة!" else "نسخ رابط الدعوة", 16f, 700, P600)
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val enc = Uri.encode(link)
            val pitch = Uri.encode("جرّب OVELIN MALL — أفضل متجر خدمات رقمية")
            listOf(
                Triple("واتساب", c(0x10B981), "https://wa.me/?text=" + Uri.encode("جرّب OVELIN MALL — أفضل متجر خدمات رقمية. سجّل عبر رابطي وابدأ:\n$link")),
                Triple("تيليجرام", c(0x0EA5E9), "https://t.me/share/url?url=$enc&text=$pitch"),
                Triple("تويتر", c(0x18181B), "https://twitter.com/intent/tweet?text=" + Uri.encode("جرّب OVELIN MALL! $link")),
                Triple("فيسبوك", c(0x2563EB), "https://www.facebook.com/sharer/sharer.php?u=$enc")
            ).forEach { (name, color, url) ->
                Box(Modifier.weight(1f).pressable(0.95f) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        .onFailure { Toast.makeText(context, "ما في تطبيق يفتح الرابط", Toast.LENGTH_SHORT).show() }
                }.background(color, r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T(name, 11f, 700, Color.White) }
            }
        }
    }
}

@Composable
private fun Section(icon: String, title: String, live: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().fancy().padding(16.dp)) {
        Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide(icon, 16.dp, P500); T(title, 16f, 700, P900); if (live) LivePill()
        }
        content()
    }
}

@Composable
private fun Empty(text: String) = T(text, 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 16.dp), align = TextAlign.Center)

@Composable
private fun Earnings(d: AccountData) = Section("bar-chart-3", "أرباحي") {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, k) in listOf("هذا الشهر", "الشهر الماضي", "إجمالي").withIndex()) Column(
            Modifier.weight(1f).background(cssGrad(GDir.BR, Color.White, if (i == 1) c(0xFFE4E6) else P100), r16).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T(k, 10f, 400, P700); T(money(listOf(d.thisMonth, d.lastMonth, d.allTime)[i]), 16f, 900, P900); T("ج.س", 10f, 900, P900)
        }
    }
    MonthlyBars(d.monthly)
}

@Composable
private fun Kpi(icon: String, value: String, label: String, tint: Color, bg: Color, ink: Color, modifier: Modifier) {
    Column(modifier.fancy().padding(16.dp)) {
        Box(Modifier.background(bg, r12).padding(8.dp)) { Lucide(icon, 20.dp, tint) }
        T(value, if (icon == "users") 30f else 20f, 900, ink, Modifier.padding(top = 8.dp))
        T(label, 11f, 400, Muted)
    }
}

@Composable
private fun Leaderboard(list: List<Leader>) {
    Column(Modifier.fillMaxWidth().clip(r24).border(1.dp, P100, r24)) {
        Row(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, R600, P600, c(0xA21CAF))).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(36.dp).background(w(0.3f), r16), contentAlignment = Alignment.Center) { Lucide("trophy", 20.dp, c(0xFCD34D)) }
            Column(Modifier.weight(1f)) { T("أفضل المُحيلين", 15f, 900, Color.White); T("قائمة الشرف الحية", 10f, 400, w(0.7f)) }
            LivePill()
        }
        if (list.isNotEmpty()) LeaderRows(list) else Column(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("🏆", 30f); T("كن أول من يدخل قائمة الشرف!", 12f, 700, P700, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun LogoutDialog(onClose: () -> Unit) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Dialog(onDismissRequest = onClose) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
        Column(Modifier.fillMaxWidth().background(Color.White, r24).border(1.dp, P200, r24).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.background(cssGrad(GDir.BR, P500, R600), r16).padding(12.dp)) { Lucide("log-out", 24.dp, Color.White) }
            T("تسجيل الخروج", 20f, 800, P900, Modifier.padding(top = 8.dp))
            T("هل أنت متأكد من رغبتك في تسجيل الخروج من حسابك؟\nستحتاج إلى إعادة تسجيل الدخول للوصول إلى حسابك مرة أخرى.", 14f, 400, P700.copy(alpha = 0.8f), Modifier.padding(vertical = 8.dp), align = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).clickable(onClick = onClose).border(1.dp, P200, r16).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T("إلغاء", 14f, 700, c(0x9D174D)) }
                Box(Modifier.weight(1f).clickable { scope.launch { Session.logout(); onClose() } }.background(cssGrad(GDir.L, P600, R600), r16).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T("تسجيل الخروج", 14f, 700, Color.White) }
            }
        }
        }
    }
}

private class Tier(val level: String, val min: Double, val colors: List<Color>, val icon: String)
private class TierState(val cur: Tier, val next: Tier, val progress: Int)
private val TIERS = listOf(
    Tier("برونزي", 0.0, listOf(Amber, c(0xF97316)), "🥉"),
    Tier("فضي", 100.0, listOf(c(0xD4D4D8), c(0x71717A)), "🥈"),
    Tier("ذهبي", 500.0, listOf(c(0xFACC15), c(0xD97706)), "🥇"),
    Tier("بلاتيني", 2000.0, listOf(c(0xFB7185), R600), "💎"),
    Tier("ماسي", 5000.0, listOf(P400, P500, P600), "👑")
)
private fun tierFor(spent: Double): TierState {
    val i = TIERS.indexOfLast { spent >= it.min }.coerceAtLeast(0)
    val cur = TIERS[i]
    val next = TIERS.getOrElse(i + 1) { cur }
    val progress = if (next.min == cur.min) 100 else minOf(100, Math.round((spent - cur.min) / (next.min - cur.min) * 100).toInt())
    return TierState(cur, next, progress)
}
