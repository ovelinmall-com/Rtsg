package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val RSCard = Color(0xFF0B2745)
private val RSPink = Color(0xFFF01F80)
private val RSMuted = Color(0xFF93A8C0)

@Composable
fun VerifyEmailScreen(token: String, onNavigate: (String) -> Unit) {
    var state by remember { mutableStateOf("loading") }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(token) {
        if (token.isBlank()) { state = "error"; message = "رمز التحقق مفقود" }
        else try {
            val result = Api.postJson("/api/auth/verify-email", JSONObject().put("token", token))
            if (result.optBoolean("ok")) state = "success" else { state = "error"; message = result.optString("error", "رمز غير صالح أو منتهي") }
        } catch (e: Exception) { state = "error"; message = e.message ?: "تعذر الاتصال بالخادم" }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFFFDF2F8)).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(28.dp)).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48)))), contentAlignment = Alignment.Center) { T("✦", 34f, 800, Color.White) }
            when (state) {
                "loading" -> { CircularProgressIndicator(color = RSPink); T("جارٍ التحقق...", 15f, 700, Color(0xFF831843)) }
                "success" -> { T("✓", 48f, 900, Color(0xFF22C55E)); T("تم التحقق!", 24f, 900, Color(0xFF831843)); T("تم تأكيد بريدك الإلكتروني بنجاح", 13f, 500, Color(0xFF9D174D)); RSButton("الذهاب لحسابي") { onNavigate("/account") } }
                else -> { T("×", 48f, 900, Color(0xFFF87171)); T("فشل التحقق", 22f, 900, Color(0xFF831843)); T(message, 13f, 500, Color(0xFF9D174D), align = TextAlign.Center); Text("العودة لحسابي لإعادة الإرسال", color = RSPink, modifier = Modifier.clickable { onNavigate("/account") }) }
            }
        }
    }
}

@Composable
fun CartSuccessScreen(orderId: String, onNavigate: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xFFFDF2F8)).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Box(Modifier.size(112.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48)))), contentAlignment = Alignment.Center) { T("✓", 64f, 900, Color.White) }
            T("تم استلام طلبك! 🎉", 27f, 900, Color(0xFF831843), align = TextAlign.Center)
            T("سنبدأ بتنفيذ طلبك خلال دقائق.\nستتلقى إشعاراً عند التسليم.", 13f, 500, Color(0xFF9D174D), align = TextAlign.Center)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(24.dp)).padding(18.dp)) {
                T("رقم الطلب", 11f, 500, RSMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    T("#${orderId}", 25f, 900, Color(0xFF831843))
                    Text(if (copied) "✓" else "نسخ", color = RSPink, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFCE7F3)).clickable { clipboard.setText(AnnotatedString("#$orderId")); copied = true }.padding(12.dp))
                }
                Spacer(Modifier.height(12.dp)); T("★  ربحت نقاط ولاء بهذا الطلب — تحقق من حسابك!", 11f, 600, Color(0xFF9D174D), align = TextAlign.Center)
            }
            RSButton("تتبع طلبك") { onNavigate("/orders") }
            Text("طلب جديد", color = Color(0xFF9D174D), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { onNavigate("/") }.padding(15.dp))
        }
    }
}

@Composable
fun AdminAnalyticsScreen(onNavigate: (String) -> Unit) {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var funnel by remember { mutableStateOf<JSONObject?>(null) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        try { data = Api.getJson("/api/admin/analytics/summary"); funnel = runCatching { Api.getJson("/api/admin/analytics/funnel") }.getOrNull(); error = "" }
        catch (e: Exception) { error = e.message ?: "تعذر تحميل التحليلات" }
    }
    LaunchedEffect(Unit) { load() }
    val totals = data?.optJSONObject("totals") ?: JSONObject()
    Column(Modifier.fillMaxSize().background(Color(0xFF0B0B12)).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(Modifier.fillMaxWidth().background(Color(0xE60B0B12)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            T("📊 التحليلات", 18f, 800, Color(0xFFF4C842)); Text("رجوع", color = RSPink, modifier = Modifier.clickable { onNavigate("/admin") })
        }
        if (error.isNotBlank()) T("⚠️ $error", 12f, 600, Color(0xFFFCA5A5), modifier = Modifier.padding(16.dp))
        if (data == null) Box(Modifier.fillMaxWidth().padding(50.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RSPink) }
        else {
            val stats = listOf("أحداث 24س" to totals.optString("events_24h", "0"), "جلسات 24س" to totals.optString("sessions_24h", "0"), "مستخدمين جدد" to totals.optString("new_users_24h", "0"), "طلبات 24س" to totals.optString("orders_24h", "0"), "إيرادات 24س" to "${totals.optDouble("revenue_24h", 0.0).let { "%.2f".format(it) }}$", "طلبات معلقة" to totals.optString("pending_orders", "0"), "إيداعات معلقة" to totals.optString("pending_deposits", "0"), "تذاكر مفتوحة" to totals.optString("open_tickets", "0"))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { (label, value) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFBE185D)))).padding(13.dp)) { T(label, 11f, 600, Color.White); T(value, 23f, 800, Color.White) } }; if(row.size == 1) Spacer(Modifier.weight(1f)) } }
            }
            funnel?.let { f ->
                AnalyticsPanel("قمع التحويل (آخر 7 أيام)") {
                    val visitors = f.optDouble("visitors", 0.0)
                    listOf("زوار الصفحة الرئيسية" to "visitors", "شاهدوا منتجاً" to "product_views", "أضافوا للسلة" to "users_with_cart", "أكملوا الشراء" to "buyers").forEach { (label, key) ->
                        val v = f.optDouble(key, 0.0); val pct = if (visitors > 0) (v / visitors).toFloat().coerceIn(0f,1f) else 0f
                        T("$label   ${v.toInt()}", 11f, 600, Color.White)
                        Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Color(0xFF252535))) { Box(Modifier.fillMaxWidth(pct).fillMaxHeight().background(Brush.horizontalGradient(listOf(RSPink, Color(0xFFBE185D))))) }
                    }
                }
            }
            data?.optJSONArray("eventsByType")?.let { arr -> if (arr.length() > 0) AnalyticsPanel("أنواع الأحداث الأكثر شيوعاً") { repeat(arr.length()) { i -> val e = arr.optJSONObject(i) ?: JSONObject(); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { T(e.optString("type"), 11f, 500, Color.White); T(e.optString("count"), 11f, 800, RSPink) } } } }
            data?.optJSONArray("topProducts")?.let { arr -> if (arr.length() > 0) AnalyticsPanel("أكثر المنتجات مشاهدة") { repeat(arr.length()) { i -> val p = arr.optJSONObject(i) ?: JSONObject(); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { T(p.optString("name"), 11f, 600, Color.White, modifier = Modifier.weight(1f)); T("${p.optInt("views")} 👁   ${p.optInt("sales_count")} 🛒", 10f, 600, RSMuted) } } } }
        }
    }
}

@Composable private fun AnalyticsPanel(title: String, content: @Composable ColumnScope.() -> Unit) { Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF171725)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { T(title, 14f, 800, Color(0xFFF4C842)); content() } }
@Composable private fun RSButton(label: String, onClick: () -> Unit) { Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48)))).clickable(onClick = onClick).padding(15.dp)) }
