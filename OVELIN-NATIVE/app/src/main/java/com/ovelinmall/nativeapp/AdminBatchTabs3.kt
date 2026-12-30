package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)

private class Card(val icon: String, val label: String, val value: String, val a: Long, val b: Long)

private fun Modifier.fancy(r: Int, border: Long = 0xE4E4E7) = fillMaxWidth().background(Color.White, RoundedCornerShape(r.dp)).border(2.dp, c(border), RoundedCornerShape(r.dp))

/** StatsTab, ActiveUsersTab, ReferralWithdrawalsTab of dashboard.tsx. UI only: values are zero until wired. */
@Composable
fun AdminBatchTab3(id: String, onTab: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (id) {
            "stats" -> Stats(onTab)
            "active-users" -> ActiveUsers()
            else -> Withdrawals()
        }
    }
}

@Composable
private fun Gradient(k: Card, modifier: Modifier, small: Boolean) {
    Column(modifier.background(cssGrad(GDir.BR, c(k.a), c(k.b)), RoundedCornerShape(16.dp)).padding(if (small) 12.dp else 16.dp),
        horizontalAlignment = if (small) Alignment.CenterHorizontally else Alignment.Start) {
        Lucide(k.icon, if (small) 16.dp else 20.dp, Color.White.copy(alpha = 0.9f))
        T(k.value, if (small) 20f else 24f, 900, Color.White)
        T(k.label, if (small) 9f else 11f, 400, Color.White.copy(alpha = 0.9f))
    }
}

@Composable
private fun Stats(onTab: (String) -> Unit) {
    var live by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { org.json.JSONObject(Session.get("/api/admin/stats")) }.onSuccess { live = it }.onFailure { failed = true } }
    // "—" until the server answers, never a fake zero
    fun n(k: String) = live?.optString(k) ?: "—"
    if (failed) T("تعذر تحميل الإحصائيات", 12f, 700, c(0xDC2626))
    Column(Modifier.fancy(24, 0xFEF3C7).padding(16.dp)) {
        T("● تتطلب اهتمامك", 14f, 900, c(0x92400E), Modifier.padding(bottom = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in listOf(
                Card("shopping-bag", "طلبات معلقة", n("pendingOrders"), 0xF59E0B, 0xF97316),
                Card("wallet", "إيداعات بانتظار", n("pendingDeposits"), 0x3B82F6, 0x6366F1),
                Card("life-buoy", "تذاكر مفتوحة", "—", 0xEC4899, 0xDB2777)
            )) Gradient(k, Modifier.weight(1f), true)
        }
    }
    if (ADMIN_PREVIEW) AdminDayStats()
    val cards = listOf(
        Card("users", "المستخدمون", n("totalUsers"), 0xEC4899, 0xEC4899),
        Card("shopping-bag", "إجمالي الطلبات", n("totalOrders"), 0xEC4899, 0xDB2777),
        Card("clock", "قيد التنفيذ", n("pendingOrders"), 0xF59E0B, 0xF97316),
        Card("check-circle-2", "مكتملة", n("completedOrders"), 0x22C55E, 0x059669),
        Card("dollar-sign", "الإيرادات", "$" + n("totalRevenue") + " USD", 0xEC4899, 0xBE185D),
        Card("trending-up", "إيداعات معلقة", n("pendingDeposits"), 0xEC4899, 0xE11D48)
    )
    for (row in cards.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (k in row) Gradient(k, Modifier.weight(1f), false)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Shortcut("trending-up", "التحليلات", "رسوم بيانية • إيرادات", 0xA855F7, 0x4F46E5, Modifier.weight(1f)) { onTab("analytics") }
        Shortcut("activity", "النشاط المباشر", "طلبات • إيداعات • مستخدمون", 0x10B981, 0x0D9488, Modifier.weight(1f)) { onTab("activity") }
    }
    Column(Modifier.fancy(24).padding(16.dp)) { T("آخر الطلبات", 16f, 700, c(0x831843)); if (ADMIN_PREVIEW) AdminRecentOrderRow() }
}

@Composable
private fun Shortcut(icon: String, title: String, sub: String, a: Long, b: Long, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.pressable(0.97f, onClick).background(Color.White, RoundedCornerShape(24.dp)).border(2.dp, c(0xE4E4E7), RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(40.dp).background(cssGrad(GDir.BR, c(a), c(b)), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Lucide(icon, 20.dp, Color.White) }
        T(title, 14f, 900, c(0x831843))
        T(sub, 10f, 400, c(0x8A5C73))
    }
}

@Composable
private fun Head(icon: String, title: String, sub: String) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), RoundedCornerShape(16.dp)).padding(8.dp)) { Lucide(icon, 16.dp, Color.White) }
        Column {
            T(title, 14f, 800, Th.OnSurface)
            T(sub, 10f, 400, Th.OnSurfaceMuted)
        }
    }

@Composable
private fun ActiveUsers() {
    Head("wifi", "المستخدمون النشطون الآن", "يتجدد تلقائياً كل 5 ثوانٍ")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((label, color, line) in listOf(Triple("إجمالي النشطين", 0x16A34AL, 0xDCFCE7L), Triple("📱 APK", 0x2563EBL, 0xDBEAFEL), Triple("🌐 متصفح", 0x9333EAL, 0xF3E8FFL))) {
            Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, c(line), RoundedCornerShape(16.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("0", 24f, 900, c(color))
                T(label, 10f, 600, c(0x8A5C73))
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(4.dp).background(c(line), RoundedCornerShape(50)))
            }
        }
    }
    if (ADMIN_PREVIEW) AdminActiveRow() else
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lucide("wifi", 40.dp, c(0xFBCFE8))
        T("لا يوجد مستخدمون متصلون الآن", 14f, 600, c(0xF472B6))
        T("يظهر هنا المستخدمون الذين فتحوا التطبيق", 11f, 400, Th.OnSurfaceMuted)
    }
}

@Composable
private fun Withdrawals() {
    Head("banknote", "سحب من المحفظة", "0 طلب إجمالاً — 0 قيد الانتظار")
    if (ADMIN_PREVIEW) AdminWithdrawCard() else
    T("لا توجد طلبات سحب بعد", 14f, 600, c(0xF472B6), Modifier.fillMaxWidth().padding(vertical = 40.dp), align = TextAlign.Center)
}
