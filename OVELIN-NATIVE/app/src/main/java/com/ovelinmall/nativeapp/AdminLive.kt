package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
private val R16 = RoundedCornerShape(16.dp)

/** Search box, paging and states shared by the three lists. */
@Composable
fun LiveList(title: String, path: String, fields: List<String>, keep: (JSONObject) -> Boolean = { true }, row: @Composable (JSONObject, (suspend () -> String?) -> Unit, Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(30) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reload) {
        runCatching { JSONArray(Session.get(path)) }
            .onSuccess { a -> list = List(a.length()) { a.getJSONObject(it) }.filter(keep); failed = false }
            .onFailure { failed = true }
    }
    val act: (suspend () -> String?) -> Unit = { block ->
        if (!busy) {
            busy = true
            scope.launch { message = block() ?: "تم"; busy = false; reload++ }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T(title + (list?.let { " (${it.size})" } ?: ""), 16f, 900, Ink)
        Entry(query, "بحث...") { query = it; shown = 30 }
        T("تحديث", 12f, 700, Pink, Modifier.clickable { reload++ })
        message?.let { T(it, 12f, 700, Ink) }
        if (failed) T("تعذر التحميل", 12f, 700, Red)
        val all = list
        if (all == null) { if (!failed) T("…", 14f, 400, Muted) }
        else {
            val found = all.filter { o -> query.isBlank() || fields.any { o.optString(it).contains(query.trim(), true) } }
            if (found.isEmpty()) T("لا توجد نتائج", 13f, 400, Muted)
            for (o in found.take(shown)) key(o.getInt("id")) {
                Column(Modifier.fillMaxWidth().background(Color.White, R16).border(2.dp, Color(0x8CC8C8C8), R16).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { row(o, act, busy) }
            }
            if (found.size > shown) T("عرض المزيد", 13f, 700, Pink, Modifier.clickable { shown += 30 }.padding(8.dp))
        }
    }
}

@Composable
private fun Entry(value: String, hint: String, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, Color(0xFFFBCFE8), R12).padding(10.dp), singleLine = true,
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 12f, 400, Muted); f() } })

@Composable
private fun Chip(label: String, color: Color = Pink, enabled: Boolean = true, onClick: () -> Unit) =
    T(label, 11f, 700, color, Modifier.clickable(enabled = enabled, onClick = onClick).border(1.dp, color.copy(alpha = 0.4f), R12).padding(horizontal = 10.dp, vertical = 6.dp))

/** OrdersTab: PATCH status. Rejecting or cancelling refunds on the server, so it asks twice. */
@Composable
fun AdminOrdersLive() = LiveList("الطلبات", "/api/admin/orders", listOf("id", "username", "productName", "targetInfo")) { o, act, busy ->
    var confirm by remember { mutableStateOf<String?>(null) }
    val id = o.getInt("id")
    val status = o.optString("status")
    T("#$id • @${o.optString("username")}", 13f, 800, Ink)
    T(o.optString("productName"), 13f, 700, Ink)
    T("الهدف: " + o.optString("targetInfo"), 11f, 400, Muted)
    T(Sdg.str(o.optString("finalPrice")) + " • " + status, 12f, 700, Pink)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (s in listOf("pending", "processing", "completed", "cancelled", "rejected")) if (s != status) {
            val refunds = s == "cancelled" || s == "rejected"
            Chip(if (confirm == s) "تأكيد $s + استرداد" else s, if (refunds) Red else Pink, !busy) {
                if (refunds && confirm != s) confirm = s
                else { confirm = null; act { Session.patch("/api/admin/orders/$id", JSONObject().put("status", s)) } }
            }
        }
    }
}

/** UsersTab: PATCH balance / block. */
@Composable
fun AdminUsersLive() = LiveList("المستخدمون", "/api/admin/users", listOf("username", "email", "displayId")) { u, act, busy ->
    val id = u.getInt("id")
    val current = u.optString("balance")
    var editing by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val blocked = u.optBoolean("isBlocked")
    T("@" + u.optString("username") + " • ID " + u.optString("displayId"), 13f, 800, Ink)
    T(u.optString("email"), 11f, 400, Muted)
    T("الرصيد: ${Sdg.str(current)} • الصرف: " + Sdg.str(u.optString("totalSpent")), 12f, 700, Pink)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip("تعديل المحفظة") { editing = !editing; value = current; confirm = false }
        Chip(if (confirm && !editing) "تأكيد" else if (blocked) "فك التجميد" else "تجميد الحساب", Red, !busy) {
            if (!confirm) { editing = false; confirm = true }
            else { confirm = false; act { Session.patch("/api/admin/users/$id", JSONObject().put("isBlocked", !blocked)) } }
        }
    }
    if (editing) {
        Entry(value, "الرصيد الجديد (ج.س)") { value = it; confirm = false }
        val amount = value.toDoubleOrNull()
        val valid = amount != null && amount.isFinite() && amount >= 0
        // the server replaces the balance, it does not add to it
        Chip(if (confirm) "تأكيد: الرصيد سيصبح $value ج.س بدل ${Sdg.str(current)}" else "حفظ", enabled = valid && !busy) {
            if (!confirm) confirm = true
            else { confirm = false; editing = false; act { Session.patch("/api/admin/users/$id", JSONObject().put("balance", Sdg.usdStr(value))) } }
        }
    }
}

/** ProductsTab: PATCH price / active. */
@Composable
fun AdminProductsLive() = LiveList("المنتجات", "/api/admin/products", listOf("name", "platform", "category")) { p, act, busy ->
    val id = p.getInt("id")
    var editing by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf("") }
    val active = p.optBoolean("active", true)
    T(p.optString("name"), 13f, 800, Ink)
    T(p.optString("platform") + " • " + Sdg.str(p.optString("price")) + " • " + if (active) "نشط" else "موقوف", 11f, 700, Muted)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip("✎ السعر (ج.س)") { editing = !editing; price = Sdg.editText(p.optString("price").toDoubleOrNull()) }
        Chip(if (active) "إيقاف" else "تفعيل", Red, !busy) { act { Session.patch("/api/admin/products/$id", JSONObject().put("active", !active)) } }
    }
    if (editing) {
        Entry(price, "السعر بالجنيه السوداني") { price = it }
        val v = price.toDoubleOrNull()
        Chip("حفظ", enabled = v != null && v.isFinite() && v > 0 && !busy) {
            editing = false
            act { Session.patch("/api/admin/products/$id", JSONObject().put("price", Sdg.usdStr(price))) }
        }
    }
}
