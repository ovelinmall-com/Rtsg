package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Pink = Color(0xFFDB2777)
private val Red = Color(0xFFDC2626)
private val R12 = RoundedCornerShape(12.dp)

val GAME_PLATFORMS = mapOf(
    "freefire" to "Free+Fire",
    "pubg" to "PUBG+Mobile",
    "cod" to "Call+of+Duty",
    "coc" to "Clash+of+Clans",
    "cr" to "Clash+Royale",
    "ml" to "Mobile+Legends",
    "gi" to "Genshin+Impact",
    "fc" to "EA+FC+Mobile",
    "brawl" to "Brawl+Stars",
    "hok" to "Honor+of+Kings",
    "sg" to "Stumble+Guys",
    "rb" to "Roblox"
)

@Composable
private fun Entry(value: String, hint: String, lines: Int = 1, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, Color(0xFFFBCFE8), R12).padding(10.dp), singleLine = lines == 1, minLines = lines,
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 12f, 400, Muted); f() } })

@Composable
private fun Press(label: String, color: Color = Pink, enabled: Boolean = true, onClick: () -> Unit) =
    T(label, 12f, 700, if (enabled) color else Muted, Modifier.clickable(enabled = enabled, onClick = onClick).border(1.dp, color.copy(alpha = 0.4f), R12).padding(horizontal = 10.dp, vertical = 7.dp))

/** *OrdersTab: same buttons as the site; reject refunds on the server, so it asks twice. */
@Composable
fun AdminGameOrdersLive(game: String) = LiveList("طلبات الشحن", "/api/admin/orders?platform=" + GAME_PLATFORMS.getValue(game), listOf("id", "username", "targetInfo")) { o, act, busy ->
    var confirm by remember { mutableStateOf(false) }
    val id = o.getInt("id")
    val status = o.optString("status")
    fun set(s: String) = act { Session.patch("/api/admin/orders/$id", JSONObject().put("status", s)) }
    T("#$id • @${o.optString("username")} • $status", 13f, 800, Ink)
    T(o.optString("productName"), 12f, 700, Ink)
    T(o.optString("targetInfo"), 14f, 900, Ink)
    T(Sdg.str(o.optString("finalPrice")), 14f, 900, Pink)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (status == "pending") Press("🔄 بدء التنفيذ", enabled = !busy) { set("processing") }
        if (status == "pending" || status == "processing") {
            Press("✅ تم الشحن", Color(0xFF059669), !busy) { set("completed") }
            Press(if (confirm) "تأكيد الرفض" else "❌ رفض + استرداد", Red, !busy) { if (confirm) set("rejected") else confirm = true }
        }
    }
}

/** DirectCodesTab: add codes to a product of the platform. */
@Composable
fun AdminCodesLive(mode: String) {
    val category = when (mode) { "pubg" -> "pubg-codes-uc"; "fortnite" -> "fortnite-code"; "valorant" -> "valorant-code"; else -> "ff-direct-code" }
    LiveList("منتجات الأكواد", "/api/admin/products", listOf("name"), keep = { it.optString("category") == category }) { p, act, busy ->
        var text by remember { mutableStateOf("") }
        T(p.optString("name") + " • " + Sdg.str(p.optString("price")), 13f, 800, Ink)
        Entry(text, "الصق الأكواد (كود في كل سطر، أو مفصولة بفاصلة)", 3) { text = it }
        Press("+ إضافة", enabled = !busy && text.isNotBlank()) {
            val codes = text
            act { Session.send("/api/admin/products/${p.getInt("id")}/codes", JSONObject().put("codes", codes)).also { if (it == null) text = "" } }
        }
    }
}

/** admin-support.tsx: list, conversation, reply, status */
@Composable
fun AdminSupportLive() {
    var open by remember { mutableStateOf<Int?>(null) }
    val id = open
    if (id == null) LiveList("الدعم", "/api/admin/support/tickets", listOf("subject", "username")) { t, _, _ ->
        Column(Modifier.fillMaxWidth().clickable { open = t.getInt("id") }) {
            T(t.optString("subject"), 13f, 800, Ink)
            T("#" + t.getInt("id") + " • @" + t.optString("username") + " • " + t.optString("status"), 11f, 400, Muted)
        }
    } else key(id) { Conversation(id) { open = null } }
}

@Composable
private fun Conversation(id: Int, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reload) {
        runCatching { JSONObject(Session.get("/api/admin/support/tickets/$id")) }.onSuccess { data = it }.onFailure { message = "تعذر التحميل" }
    }
    fun run(block: suspend () -> String?) {
        if (busy) return
        busy = true
        scope.launch { message = block(); busy = false; reload++ }
    }
    T("← العودة", 12f, 700, Pink, Modifier.clickable(onClick = onBack).padding(6.dp))
    message?.let { T(it, 12f, 700, Red) }
    val messages = data?.optJSONArray("messages") ?: JSONArray()
    for (i in 0 until messages.length()) {
        val m = messages.getJSONObject(i)
        Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFCE7F3), R12).padding(10.dp)) {
            T(m.optString("authorName") + " • " + m.optString("sender"), 10f, 800, Pink)
            T(m.optString("body"), 14f, 400, Ink)
        }
    }
    Entry(text, "اكتب رد الدعم الفني...", 3) { text = it }
    Press("إرسال الرد", enabled = !busy && text.isNotBlank()) {
        val body = text
        run { Session.send("/api/admin/support/tickets/$id/reply", JSONObject().put("body", body)).also { if (it == null) text = "" } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Press("محلولة", enabled = !busy) { run { Session.patch("/api/admin/support/tickets/$id", JSONObject().put("status", "resolved")) } }
        Press("إغلاق", Red, !busy) { run { Session.patch("/api/admin/support/tickets/$id", JSONObject().put("status", "closed")) } }
    }
}

/** NotifyTab: one user. An empty id means everyone, so it asks twice. */
@Composable
fun AdminNotifyLive() {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    T("إرسال إشعار", 16f, 900, Ink)
    Entry(user, "رقم المستخدم (فارغ = الجميع)") { user = it; confirm = false }
    Entry(title, "العنوان") { title = it; confirm = false }
    Entry(body, "نص الإشعار", 3) { body = it; confirm = false }
    Entry(link, "رابط (اختياري) مثل /wallet") { link = it }
    val userOk = user.isBlank() || user.trim().toIntOrNull() != null
    Press(if (!confirm) "إرسال" else if (user.isBlank()) "تأكيد الإرسال للجميع" else "تأكيد الإرسال", enabled = !busy && userOk && title.isNotBlank() && body.isNotBlank()) {
        if (!confirm) confirm = true
        else {
            busy = true; confirm = false
            val o = JSONObject().put("title", title.trim()).put("body", body.trim())
            if (user.isNotBlank()) o.put("userId", user.trim().toInt())
            if (link.isNotBlank()) o.put("url", link.trim())
            scope.launch {
                val error = Session.send("/api/admin/notify-user", o)
                busy = false
                message = error ?: "تم الإرسال"
                if (error == null) { title = ""; body = "" }
            }
        }
    }
    message?.let { T(it, 12f, 700, Ink) }
}

/** *PricingTab: the game's products of category game_cards; add, edit, delete. */
@Composable
fun AdminPricingLive(platform: String, unit: String) {
    var newName by remember { mutableStateOf("") }
    var newPrice by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val price = newPrice.toDoubleOrNull()
    Entry(newName, "اسم الباقة ($unit)") { newName = it }
    Entry(newPrice, "السعر (ج.س)") { newPrice = it }
    Press("➕ إضافة باقة", enabled = !busy && newName.isNotBlank() && price != null && price.isFinite() && price > 0) {
        busy = true
        val name = newName.trim()
        val body = JSONObject().put("name", name).put("description", "$name — $platform $unit").put("price", Sdg.usdStr(newPrice))
            .put("category", "game_cards").put("platform", platform).put("active", true)
        name.takeWhile { it.isDigit() }.toIntOrNull()?.let { body.put("quantity", it) }
        scope.launch {
            val error = Session.send("/api/admin/products", body)
            busy = false
            message = error ?: "تمت الإضافة"
            if (error == null) { newName = ""; newPrice = ""; version++ }
        }
    }
    message?.let { T(it, 12f, 700, Ink) }
    key(version) {
        LiveList("الباقات", "/api/admin/products", listOf("name"),
            keep = { it.optString("platform") == platform && it.optString("category") == "game_cards" }) { p, act, working ->
            val id = p.getInt("id")
            var name by remember { mutableStateOf(p.optString("name")) }
            var value by remember { mutableStateOf(Sdg.editText(p.optString("price").toDoubleOrNull())) }
            var confirm by remember { mutableStateOf(false) }
            val v = value.toDoubleOrNull()
            Entry(name, "الاسم") { name = it }
            Entry(value, "السعر (ج.س)") { value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Press("حفظ", enabled = !working && name.isNotBlank() && v != null && v.isFinite() && v > 0) {
                    act { Session.patch("/api/admin/products/$id", JSONObject().put("name", name.trim()).put("price", Sdg.usdStr(value))) }
                }
                Press(if (confirm) "تأكيد الحذف" else "حذف", Red, !working) {
                    if (!confirm) confirm = true
                    else act { runCatching { Session.delete("/api/admin/products/$id") }.fold({ null }, { "تعذر الحذف" }) }
                }
            }
        }
    }
}
