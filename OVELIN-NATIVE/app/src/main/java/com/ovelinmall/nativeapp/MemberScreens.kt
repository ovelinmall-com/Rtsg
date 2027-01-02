package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONArray

private val Pink = Color(0xFFDB2777)
private val Deep = Color(0xFF831843)
private val Gray = Color(0xFF71717A)
private val Grad = cssGrad(GDir.R, Color(0xFFEC4899), Color(0xFFE11D48))
private val Panel = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))

@Composable
private fun Shell(onNavigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp), content = content)
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

/** plain header of cart.tsx / crypto.tsx */
@Composable
private fun TitleRow(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp, 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T(title, 20f, 700, Color(0xFFF9A8D4)); T("رجوع", 14f, 400, Color(0xFFEC4899), Modifier.clickable(onClick = onBack))
    }
}

@Composable
private fun Empty(icon: String, title: String, sub: String, button: String? = null, onClick: () -> Unit = {}) {
    Column(Panel.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Lucide(icon, 32.dp, Color(0xFFF472B6))
        T(title, 16f, 700, Deep, Modifier.padding(top = 8.dp))
        if (sub.isNotEmpty()) T(sub, 12f, 400, Gray, align = TextAlign.Center)
        button?.let { T(it, 12f, 700, Color.White, Modifier.padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Grad).clickable(onClick = onClick).padding(20.dp, 10.dp)) }
    }
}

/** pages/cart.tsx, empty */
@Composable
fun CartScreen(onNavigate: (String) -> Unit) = Shell(onNavigate) {
    TitleRow("🛒 سلة التسوق") { onNavigate("/") }
    Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T("🛒", 48f, 400, Color.Unspecified, Modifier.padding(bottom = 12.dp))
        T("سلتك فارغة", 16f, 400, Th.OnSurfaceMuted)
        T("تصفح المنتجات", 14f, 400, Color.White, Modifier.padding(top = 16.dp).clip(CircleShape).background(Color(0xFFEC4899)).clickable { onNavigate("/categories") }.padding(20.dp, 8.dp))
    }
}

/** pages/wishlist.tsx, empty */
@Composable
fun WishlistScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Shell(onNavigate) {
    PageHeader("مفضلتي", "0 عنصر", onBack)
    Box(Modifier.padding(20.dp, 12.dp)) { Empty("heart", "مفضلتك فارغة", "احفظ الخدمات التي تعجبك للرجوع إليها لاحقاً", "تصفح الأقسام") { onNavigate("/categories") } }
}

/** pages/notifications.tsx, empty */
@Composable
fun NotificationsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Shell(onNavigate) {
    PageHeader("الإشعارات", "0 غير مقروء", onBack)
    Box(Modifier.padding(20.dp, 12.dp)) { Empty("inbox", "لا توجد إشعارات", "سنخبرك بكل ما يخص حسابك هنا") }
}

/** pages/crypto.tsx, empty history */
@Composable
fun CryptoScreen(onNavigate: (String) -> Unit) = Shell(onNavigate) {
    var amount by remember { mutableStateOf("10") }
    var currency by remember { mutableStateOf("USDT") }
    val currencies by produceState(emptyList<Pair<String, String>>()) {
        runCatching { JSONArray(Api.text("/api/crypto/currencies")) }.onSuccess { a ->
            value = (0 until a.length()).map { a.getJSONObject(it) }.map { it.optString("code") to "${it.optString("icon")} ${it.optString("label")}" }
        }
    }
    TitleRow("💎 شحن بالعملات الرقمية") { onNavigate("/wallet") }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Panel.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("العملة", 12f, 400, Gray)
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                for ((code, label) in currencies) T(label, 13f, 700, if (code == currency) Color.White else Pink,
                    Modifier.clip(CircleShape).background(if (code == currency) Pink else Color(0xFFFDF2F8)).clickable { currency = code }.padding(12.dp, 6.dp))
            }
            T("المبلغ", 12f, 400, Gray)
            BasicTextField(amount, { amount = it }, Modifier.fillMaxWidth().border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(8.dp)).padding(12.dp, 8.dp), singleLine = true,
                textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null))
            T("إنشاء طلب شحن", 16f, 700, Color.White, Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFFEC4899)).clickable { onNavigate("/login") }.padding(vertical = 10.dp), align = TextAlign.Center)
        }
        T("سجل المعاملات", 14f, 700, Color(0xFFF9A8D4), Modifier.padding(top = 12.dp))
        T("لا توجد معاملات", 12f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth().padding(vertical = 16.dp), align = TextAlign.Center)
    }
}

/** pages/prizes.tsx */
@Composable
fun PrizesScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Shell(onNavigate) {
    val draws by produceState(JSONArray()) { runCatching { JSONArray(Api.text("/api/prize-draws")) }.onSuccess { value = it } }
    val spend = draws.optJSONObject(0)?.optString("ticketsPerSpend") ?: "10"
    PageHeader("سحوبات الجوائز", "فرص للفوز كل شهر", onBack)
    Column(Modifier.padding(20.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val gold = cssGrad(GDir.BR, Color(0xFFFBBF24), Color(0xFFEC4899), Color(0xFFE11D48))
        Column(Modifier.fillMaxWidth().background(gold, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { T("🎁 OVELIN MALL", 18f, 800, Color.White); LivePill() }
            T("كل ${Sdg.withUnit(spend.toDoubleOrNull() ?: 0.0)} إنفاق = تذكرة سحب مجانية. عضو PRIME = تذاكر مضاعفة!", 12f, 400, Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, v) in listOf("تذاكري" to "0", "سحوبات نشطة" to draws.length().toString()))
                    Column(Modifier.weight(1f).background(Color(0x26FFFFFF), RoundedCornerShape(16.dp)).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(label, 10f, 400, Color.White); T(v, 18f, 900, Color.White)
                    }
            }
        }
        T("السحوبات النشطة", 14f, 700, Color.White)
        if (draws.length() == 0) Empty("trophy", "لا توجد سحوبات الآن", "ترقّب سحوبات قريبة قادمة")
        else for (i in 0 until draws.length()) {
            val d = draws.getJSONObject(i)
            val ms = runCatching { java.time.Instant.parse(d.optString("endsAt")).toEpochMilli() - System.currentTimeMillis() }.getOrDefault(0L)
            val days = ms / 86_400_000; val h = ms % 86_400_000 / 3_600_000; val m = ms % 3_600_000 / 60_000
            val left = if (ms <= 0) "انتهى" else if (days > 0) "${days}ي ${h}س" else if (h > 0) "${h}س ${m}د" else "${m}د"
            Column(Modifier.fillMaxWidth().background(gold, RoundedCornerShape(24.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    Column(Modifier.weight(1f)) { T(d.optString("title"), 18f, 800, Color.White); T(d.optString("description"), 11f, 400, Color.White, maxLines = 2) }
                    Column(horizontalAlignment = Alignment.End) { T("القيمة", 10f, 400, Color.White); T(Sdg.withUnit(d.optString("prizeValue").toDoubleOrNull() ?: 0.0), 14f, 800, Color.White) }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    for (s in listOf("🕒 $left", "🎟 ${d.optInt("totalTickets")} تذكرة", "👑 ${d.optInt("totalParticipants")} مشارك"))
                        T(s, 11f, 400, Color.White, Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(12.dp)).padding(8.dp, 4.dp))
                }
            }
        }
        T("🎁 سجّل الآن وابدأ تجميع التذاكر", 14f, 700, Color.White, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Grad).clickable { onNavigate("/login") }.padding(vertical = 12.dp), align = TextAlign.Center)
    }
}
