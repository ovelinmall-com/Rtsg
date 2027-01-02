package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Red = Color(0xFFDC2626)

private fun JSONObject.text(k: String) = if (isNull(k)) "" else optString(k)

@Composable
private fun Twice(label: String, color: Color = Red, enabled: Boolean = true, action: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    T(if (armed) "تأكيد: $label" else label, 12f, 700, if (enabled) color else Muted,
        Modifier.clickable(enabled = enabled) { if (armed) { armed = false; action() } else armed = true }.padding(8.dp))
}

private suspend fun remove(path: String): String? = runCatching { Session.delete(path) }.fold({ null }, { "تعذر التنفيذ" })

@Composable
fun AdminTransactionsLive() = LiveList("المعاملات", "/api/admin/transactions", listOf("username", "reference", "type", "status")) { t, act, busy ->
    val id = t.getInt("id")
    val status = t.text("status")
    T("#$id • @" + t.text("username") + " • " + t.text("type"), 13f, 800, Ink)
    T(Sdg.str(t.text("amount")) + " • " + status, 13f, 700, Color(0xFFDB2777))
    T(t.text("method") + " " + t.text("reference") + " • " + t.text("createdAt").take(10), 11f, 400, Muted)
    // changing a status can move money, so only pending rows are editable and each asks twice
    if (status == "pending") Row {
        for (next in listOf("completed", "rejected")) Twice(next, if (next == "rejected") Red else Color(0xFF15803D), !busy) {
            act { Session.patch("/api/admin/transactions/$id", JSONObject().put("status", next)) }
        }
    }
}

@Composable
fun AdminActiveUsersLive() {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            runCatching { JSONObject(Session.get("/api/admin/active-users")) }.onSuccess { data = it; failed = false }.onFailure { failed = true }
            delay(5_000)
        }
    }
    T("المستخدمون النشطون الآن", 16f, 900, Ink)
    if (failed) T("تعذر التحميل", 12f, 700, Red)
    val d = data ?: return
    T("إجمالي: ${d.optInt("total")} • 📱 ${d.optInt("mobile")} • 🌐 ${d.optInt("desktop")}", 14f, 800, Ink)
    val users = d.optJSONArray("users")
    for (i in 0 until (users?.length() ?: 0)) {
        val u = users!!.getJSONObject(i)
        T("@" + u.text("username"), 13f, 700, Ink, Modifier.fillMaxWidth().background(Color(0xFFFDF2F8), RoundedCornerShape(12.dp)).padding(10.dp))
    }
}

@Composable
fun AdminPostsLive() {
    var version by remember { mutableStateOf(0) }
    var cover by remember { mutableStateOf<String?>(null) }
    // posts store the image inline as a data URL, like the website
    ImagePick("صورة المنشور", cover != null) { context, uri -> attachmentDataUrl(context, uri)?.also { cover = it } != null }
    Creator("➕ منشور جديد", listOf("title" to "عنوان المنشور *", "summary" to "ملخص قصير", "body" to "نص المنشور الكامل", "category" to "القسم (مثل: تحديثات)"),
        "/api/admin/posts", emptySet(), setOf("title"), extra = { b -> cover?.let { b.put("imageUrl", it) } }) { cover = null; version++ }
    key(version) {
        LiveList("المنشورات", "/api/admin/posts", listOf("title", "category")) { p, act, busy ->
            T(p.text("title"), 13f, 800, Ink)
            T(p.text("category") + " • " + if (p.optBoolean("published")) "✓ منشور" else "مسودة", 11f, 400, Muted)
            EditFields(p, "/api/admin/posts/" + p.getInt("id"), listOf("title" to "العنوان", "summary" to "ملخص", "body" to "النص", "category" to "القسم"), put = true)
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/posts/" + p.getInt("id")) } }
        }
    }
}

@Composable
fun AdminFfAccountsLive() {
    var version by remember { mutableStateOf(0) }
    val images = remember { mutableStateListOf<String>() }
    ImagePick("صور الحساب (${images.size})", images.isNotEmpty()) { context, uri ->
        runCatching { Session.upload("/api/admin/freefire-accounts/upload-image", "image", "url", receiptJpeg(context, uri)) }
            .onSuccess { images.add(it) }.isSuccess
    }
    Creator("إضافة حساب جديد", listOf("account_name" to "اسم الحساب *", "price" to "السعر (ج.س) *", "level" to "المستوى", "rank" to "الرتبة",
        "server" to "السيرفر", "description" to "وصف الحساب"), "/api/admin/freefire-accounts", setOf("price", "level"), setOf("account_name", "price"),
        extra = { b -> if (images.isNotEmpty()) b.put("images", org.json.JSONArray(images)).put("cover_image", images.first()) }) { images.clear(); version++ }
    key(version) {
        // the public list; the admin route has no GET of its own
        LiveList("حسابات Free Fire", "/api/freefire-accounts", listOf("account_name")) { a, act, busy ->
            T(a.text("account_name") + " • " + Sdg.str(a.text("price")), 13f, 800, Ink)
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/freefire-accounts/" + a.getInt("id")) } }
        }
    }
}

@Composable
private fun ImagePick(label: String, picked: Boolean, handle: suspend (android.content.Context, android.net.Uri) -> Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<String?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { state = "جارٍ رفع الصورة…"; state = if (handle(context, uri)) null else "تعذر رفع الصورة" }
    }
    T((if (picked) "✓ " else "📷 ") + label, 13f, 700, Color(0xFFDB2777), Modifier.clickable(enabled = state != "جارٍ رفع الصورة…") { picker.launch("image/*") }.padding(8.dp))
    state?.let { T(it, 11f, 700, Red) }
}
