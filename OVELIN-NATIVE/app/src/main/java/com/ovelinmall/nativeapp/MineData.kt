package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val R16 = RoundedCornerShape(16.dp)

/** Loads a JSON array of the signed-in user. Null while loading. */
@Composable
private fun mine(path: String, reload: Int): List<JSONObject>? {
    var items by remember { mutableStateOf<List<JSONObject>?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(path, reload) {
        runCatching { JSONArray(Session.get(path)) }
            .onSuccess { a -> items = List(a.length()) { a.getJSONObject(it) } }
            .onFailure { android.widget.Toast.makeText(context, "تعذر التحميل", android.widget.Toast.LENGTH_LONG).show() }
    }
    return items
}

/** GET /api/my-codes */
@Composable
fun MyCodesRoute(onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val list = mine("/api/my-codes", 0)
    if (list != null && list.isEmpty()) { MyCodesScreen(onNavigate); return }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("‹ الرئيسية", 13f, 700, Color(0xFFDB2777), Modifier.clickable { onNavigate("/") })
        T("أكوادي", 18f, 900, Ink)
        if (list == null) T("…", 14f, 400, Muted)
        else for (o in list) Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFCE7F3), R16).padding(12.dp)) {
            T(o.optString("productName"), 14f, 800, Ink)
            T("\u2066" + o.optString("code") + "\u2069", 16f, 900, Color(0xFF18181B), Modifier.padding(vertical = 6.dp))
            T(Sdg.withUnit(o.optString("price").toDoubleOrNull() ?: 0.0) + " • " + o.optString("soldAt").take(10), 11f, 400, Muted)
            T("نسخ الكود", 12f, 700, Color(0xFFDB2777), Modifier.clickable { clipboard.setText(androidx.compose.ui.text.AnnotatedString(o.optString("code"))) }.padding(top = 6.dp))
        }
    }
}

/** GET /api/subscriptions/my with cancel and auto-renew */
@Composable
fun MySubscriptionsList() {
    if (Session.user == null) { T("سجّل دخولك لعرض اشتراكاتك", 14f, 400, Muted); return }
    val scope = rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val list = mine("/api/subscriptions/my", reload)
    fun post(path: String) {
        if (busy) return
        busy = true
        scope.launch { error = Session.send(path, JSONObject()); busy = false; confirm = null; reload++ }
    }
    error?.let { T(it, 12f, 700, Color(0xFFDC2626)) }
    if (list == null) T("…", 14f, 400, Muted)
    else if (list.isEmpty()) T("لا توجد اشتراكات", 16f, 400, Color(0xFF71717A))
    else for (s in list) Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFCE7F3), R16).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val id = s.getInt("id")
        val active = s.optString("status") == "active"
        T(s.optString("productName") + " • " + s.optString("planName"), 14f, 800, Ink)
        T(Sdg.withUnit(s.optString("price").toDoubleOrNull() ?: 0.0) + " • " + s.optString("status"), 12f, 700, Color(0xFFDB2777))
        T(s.optString("targetInfo"), 11f, 400, Muted)
        if (active) {
            T("التجديد القادم: " + s.optString("nextBillingAt").take(10), 11f, 400, Muted)
            T(if (s.optBoolean("autoRenew")) "إيقاف التجديد التلقائي" else "تفعيل التجديد التلقائي", 12f, 700, Ink,
                Modifier.clickable(enabled = !busy) { post("/api/subscriptions/$id/toggle-renew") }.padding(top = 6.dp))
            T(if (confirm == id) "اضغط مرة ثانية لتأكيد الإلغاء" else "إلغاء الاشتراك", 12f, 700, Color(0xFFDC2626),
                Modifier.clickable(enabled = !busy) { if (confirm == id) post("/api/subscriptions/$id/cancel") else confirm = id }.padding(top = 6.dp))
        }
    }
}
