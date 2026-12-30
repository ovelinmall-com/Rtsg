package com.ovelinmall.nativeapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Pink = Color(0xFFDB2777)
private val Red = Color(0xFFDC2626)

private fun JSONObject.text(k: String) = if (isNull(k)) "" else optString(k)

/** Polls a JSON document; shows an error line instead of fake values. */
@Composable
private fun loaded(path: String, reload: Int, every: Long = 0): String? {
    var body by remember(path) { mutableStateOf<String?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path, reload) {
        do {
            runCatching { Session.get(path) }.onSuccess { body = it; failed = false }.onFailure { failed = true }
            if (every > 0) delay(every)
        } while (every > 0)
    }
    if (failed) T("تعذر التحميل", 12f, 700, Red)
    return body
}

@Composable
private fun Line(label: String, value: String) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
    T(label, 13f, 400, Muted, Modifier.weight(1f))
    T(value, 13f, 800, Ink)
}

@Composable
private fun Twice(label: String, color: Color = Red, enabled: Boolean = true, action: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    T(if (armed) "تأكيد: $label" else label, 13f, 700, if (enabled) color else Muted,
        Modifier.clickable(enabled = enabled) { if (armed) { armed = false; action() } else armed = true }.padding(8.dp))
}

@Composable
fun AdminAnalyticsLive() {
    T("📊 التحليلات", 18f, 900, Ink)
    loaded("/api/admin/analytics/summary", 0)?.let { text ->
        val t = JSONObject(text).optJSONObject("totals") ?: return@let
        for ((k, label) in listOf("events_24h" to "أحداث 24س", "sessions_24h" to "جلسات 24س", "new_users_24h" to "مستخدمين جدد", "orders_24h" to "طلبات 24س",
            "revenue_24h" to "إيرادات 24س", "pending_orders" to "طلبات معلقة", "pending_deposits" to "إيداعات معلقة", "open_tickets" to "تذاكر مفتوحة")) Line(label, t.optString(k, "—"))
    }
    T("قمع التحويل (آخر 7 أيام)", 15f, 800, Pink)
    loaded("/api/admin/analytics/funnel", 0)?.let { text ->
        val f = JSONObject(text)
        for ((k, label) in listOf("visitors" to "زوار الصفحة الرئيسية", "product_views" to "شاهدوا منتجاً", "users_with_cart" to "أضافوا للسلة", "buyers" to "أكملوا الشراء")) Line(label, f.optString(k, "—"))
    }
}

@Composable
fun AdminProfitsLive() {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    fun run(path: String) {
        busy = true
        scope.launch { message = Session.send(path, JSONObject()); busy = false; reload++ }
    }
    T("💰 أرباحي", 18f, 900, Ink)
    message?.let { T(it, 12f, 700, Red) }
    val d = loaded("/api/admin/profits", reload)?.let { JSONObject(it) } ?: return
    val s = d.optJSONObject("snapshot")
    if (s != null) {
        Line("من", s.text("from").take(10)); Line("إلى", s.text("to").take(10))
        Line("الربح الإجمالي من الطلبات", s.text("grossProfit"))
        Line("خصم إحالات (" + s.optInt("referralCount") + ")", s.text("referralCost"))
        Line(if (s.optBoolean("isLoss")) "صافي الخسارة" else "✅ صافي الربح", s.text("netProfit"))
        Line("طلب منفّذ", s.text("totalOrders"))
        // clearing removes the snapshot on the server
        Twice("مسح البيانات", enabled = !busy) { run("/api/admin/profits/clear") }
    }
    if (d.optBoolean("canReveal")) Twice("📊 اكشف أرباحي", Pink, !busy) { run("/api/admin/profits/reveal") }
    else if (s == null) T("الدورة لسه ما انتهت — تنتهي " + d.text("cycleEndAt").take(10), 13f, 400, Muted)
}

@Composable
fun AdminDbLive() {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    T("🗄️ مساحة قاعدة البيانات", 18f, 900, Ink)
    loaded("/api/admin/db-usage", reload)?.let { text ->
        val d = JSONObject(text)
        Line("المستخدم", d.optString("usedMb") + " MB (" + d.optString("percentUsed") + "%)")
        Line("حد المتابعة", d.optString("limitMb") + " MB")
        Line("المتبقي", d.optString("remainingMb") + " MB")
    }
    T("🧹 تفريغ الطلبات يحذف طلبات قديمة نهائياً", 12f, 700, Red)
    Twice("تفريغ الآن", enabled = !busy) {
        busy = true
        scope.launch { message = Session.send("/api/admin/db-usage/purge-orders", JSONObject()) ?: "تم التفريغ"; busy = false; reload++ }
    }
    message?.let { T(it, 12f, 700, Ink) }
}

@Composable
fun AdminAlertsLive() {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    T("تنبيهات النظام", 18f, 900, Ink)
    T("تحديث", 12f, 700, Pink, Modifier.clickable { reload++ })
    val a = loaded("/api/admin/system-alerts", reload)?.let { JSONObject(it).optJSONArray("alerts") } ?: return
    if (a.length() == 0) T("لا توجد تنبيهات مسجلة حالياً", 13f, 400, Muted)
    for (i in 0 until a.length()) {
        val x = a.getJSONObject(i)
        key(x.getInt("id")) {
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                T(x.text("title"), 14f, 800, Ink)
                T(x.text("message"), 12f, 400, Muted)
                Twice("حذف") { scope.launch { runCatching { Session.delete("/api/admin/system-alerts/" + x.getInt("id")) }; reload++ } }
            }
        }
    }
}

@Composable
fun AdminActivityLive() {
    T("سجل النشاط المباشر", 18f, 900, Ink)
    val text = loaded("/api/admin/activity-feed", 0, 10_000) ?: return
    // accept either a bare array or an object wrapping one
    val a = if (text.trimStart().startsWith("[")) JSONArray(text)
        else JSONObject(text).let { o -> o.keys().asSequence().mapNotNull { o.optJSONArray(it) }.firstOrNull() } ?: JSONArray()
    if (a.length() == 0) T("لا يوجد نشاط بعد", 13f, 400, Muted)
    for (i in 0 until a.length()) {
        val x = a.getJSONObject(i)
        Line("@" + x.text("username") + " • " + x.text("label").ifEmpty { x.text("feedType") }, x.text("amount"))
    }
}
