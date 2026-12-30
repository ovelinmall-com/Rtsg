package com.ovelinmall.nativeapp

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val R16 = RoundedCornerShape(16.dp)

/** Same as the site: POST /admin/auto-login with the signed-in account. The server decides the role. */
@Composable
fun AdminGate(onNavigate: (String) -> Unit, content: @Composable () -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val userId = Session.user?.optInt("id")
    var state by remember(userId) { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(userId, retry) { state = Session.send("/api/admin/auto-login", JSONObject()) ?: "ok" }
    if (state == "ok") content()
    else Column(Modifier.fillMaxSize().background(Color.White).padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        T(state ?: "جارٍ التحقق…", 15f, 700, Ink)
        if (state != null) T("إعادة المحاولة", 14f, 700, Color(0xFFDB2777), Modifier.clickable { state = null; retry++ }.padding(12.dp))
        T("العودة للرئيسية", 13f, 400, Muted, Modifier.clickable { onNavigate("/") }.padding(12.dp))
    }
}

@Composable
private fun Receipt(url: String) {
    var image by remember(url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var failed by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        runCatching {
            val path = if (url.startsWith("/objects/")) "/api/receipts/objects/" + url.removePrefix("/objects/") else url
            val bytes = Session.bytes(path)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val o = BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 1400) }
            image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)!!.asImageBitmap()
        }.onFailure { failed = true }
    }
    image?.let { Image(it, "الإيصال", Modifier.fillMaxWidth().heightIn(max = 420.dp)) }
        ?: T(if (failed) "تعذر تحميل الإيصال" else "جاري تحميل الإيصال…", 11f, 400, Muted)
}

/** DepositRequestsTab with real data: GET list, approve, reject */
@Composable
fun AdminDepositsLive() {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val reasons = remember { mutableStateMapOf<Int, String>() }
    LaunchedEffect(reload) {
        runCatching { JSONArray(Session.get("/api/admin/deposit-requests")) }
            .onSuccess { a -> list = List(a.length()) { a.getJSONObject(it) }.filter { it.optString("status") == "pending" }; failed = false }
            .onFailure { failed = true }
    }
    fun act(id: Int, path: String, body: JSONObject) {
        if (busy) return
        busy = true
        scope.launch { message = Session.send("/api/admin/deposit-requests/$id/$path", body) ?: "تم"; busy = false; confirm = null; reload++ }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        T("طلبات الشحن", 16f, 900, Ink)
        T("تحديث", 12f, 700, Color(0xFFDB2777), Modifier.clickable { reload++ })
        message?.let { T(it, 12f, 700, Ink) }
        if (failed) T("تعذر تحميل الطلبات", 12f, 700, Color(0xFFDC2626))
        val items = list
        if (items == null) { if (!failed) T("…", 14f, 400, Muted) }
        else if (items.isEmpty()) T("لا توجد طلبات شحن بانتظار المراجعة 🎉", 14f, 400, Color(0xFFF472B6))
        else for (r in items) key(r.getInt("id")) {
            val id = r.getInt("id")
            Column(Modifier.fillMaxWidth().background(Color.White, R16).border(2.dp, Color(0xFFFDE68A), R16).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("@" + r.optString("username") + " • #" + id, 14f, 800, Ink)
                T(r.optString("method") + " • المبلغ: " + r.optString("amount"), 14f, 700, Ink)
                T(r.optString("createdAt").take(16).replace('T', ' '), 10f, 400, Muted)
                if (!r.isNull("receiptUrl")) Receipt(r.getString("receiptUrl"))
                Box(Modifier.fillMaxWidth().clickable(enabled = !busy) { if (confirm == id) act(id, "approve", JSONObject()) else confirm = id }
                    .background(Color(0xFF16A34A), R16).padding(12.dp), contentAlignment = Alignment.Center) {
                    T(if (confirm == id) "اضغط مرة ثانية لتأكيد الشحن" else "✅ قبول وشحن المحفظة", 13f, 700, Color.White)
                }
                BasicTextField(reasons[id] ?: "", { reasons[id] = it }, Modifier.fillMaxWidth().border(1.dp, Color(0xFFFBCFE8), R16).padding(12.dp),
                    decorationBox = { f -> Box { if (reasons[id].isNullOrEmpty()) T("سبب الرفض (يُرسل للمستخدم)", 12f, 400, Muted); f() } })
                T("❌ رفض", 13f, 700, Color(0xFFBE185D), Modifier.clickable(enabled = !busy) { act(id, "reject", JSONObject().put("reason", reasons[id] ?: "")) }.padding(6.dp))
            }
        }
    }
}
