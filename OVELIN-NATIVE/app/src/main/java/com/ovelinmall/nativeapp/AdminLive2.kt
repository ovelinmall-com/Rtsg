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

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(Color.White, R12).border(2.dp, Color(0x8CC8C8C8), R12).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp), content = content)

@Composable
private fun Entry(value: String, hint: String, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, Color(0xFFFBCFE8), R12).padding(10.dp),
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 12f, 400, Muted); f() } })

@Composable
private fun Press(label: String, color: Color = Pink, enabled: Boolean = true, onClick: () -> Unit) =
    T(label, 13f, 700, if (enabled) color else Muted, Modifier.clickable(enabled = enabled, onClick = onClick).border(1.dp, color.copy(alpha = 0.4f), R12).padding(horizontal = 12.dp, vertical = 8.dp))

/** POST /admin/users/topup-by-display-id adds to the balance. */
@Composable
fun AdminTopupLive() {
    val scope = rememberCoroutineScope()
    var id by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val value = amount.toDoubleOrNull()
    Card {
        T("⚡ شحن رصيد بالـ ID", 14f, 800, Ink)
        Entry(id, "ID المستخدم (8 أرقام)") { id = it; confirm = false }
        Entry(amount, "المبلغ ج.س") { amount = it; confirm = false }
        Entry(note, "ملاحظة (اختياري)") { note = it }
        Press(if (confirm) "تأكيد: إضافة $amount ج.س إلى ID $id" else "شحن الرصيد",
            enabled = !busy && id.isNotBlank() && value != null && value.isFinite() && value > 0) {
            if (!confirm) confirm = true
            else {
                busy = true; confirm = false
                scope.launch {
                    val error = Session.send("/api/admin/users/topup-by-display-id", JSONObject().put("displayId", id.trim()).put("amount", Sdg.usdStr(amount)).put("note", note.trim()))
                    busy = false
                    message = error ?: "✅ تم الشحن"
                    if (error == null) { id = ""; amount = ""; note = "" }
                }
            }
        }
        message?.let { T(it, 12f, 700, Ink) }
    }
}

/** GET + PATCH /admin/referral-withdrawals */
@Composable
fun AdminWithdrawalsLive() {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val notes = remember { mutableStateMapOf<Int, String>() }
    LaunchedEffect(reload) {
        runCatching { JSONArray(Session.get("/api/admin/referral-withdrawals")) }
            .onSuccess { a -> list = List(a.length()) { a.getJSONObject(it) }; failed = false }
            .onFailure { failed = true }
    }
    T("سحب من المحفظة", 16f, 900, Ink)
    Press("تحديث") { reload++ }
    message?.let { T(it, 12f, 700, Ink) }
    if (failed) T("تعذر التحميل", 12f, 700, Red)
    if (list?.isEmpty() == true) T("لا توجد طلبات سحب بعد", 14f, 600, Color(0xFFF472B6))
    for (w in list.orEmpty()) key(w.getInt("id")) {
        val id = w.getInt("id")
        val status = w.optString("status")
        Card {
            T("@" + w.optString("username") + " • " + Sdg.str(w.optString("amount")) + " • " + status, 13f, 800, Ink)
            T("الطريقة: " + w.optString("method"), 12f, 400, Muted)
            for ((k, label) in listOf("phoneNumber" to "الهاتف", "accountNumber" to "رقم الحساب", "accountName" to "اسم الحساب", "referralBalanceSnapshot" to "رصيد الإحالة وقت الطلب"))
                if (!w.isNull(k) && w.optString(k).isNotEmpty()) T("$label: ${w.optString(k)}", 12f, 600, Ink)
            if (status == "pending") {
                Entry(notes[id] ?: "", "ملاحظات الأدمن (تُرسل للمستخدم عند الرفض)") { notes[id] = it }
                for ((next, label) in listOf("approved" to "موافقة", "rejected" to "رفض"))
                    Press(if (confirm == "$id$next") "اضغط مرة ثانية: $label" else label, if (next == "rejected") Red else Color(0xFF15803D), !busy) {
                        if (confirm != "$id$next") confirm = "$id$next"
                        else {
                            busy = true; confirm = null
                            scope.launch {
                                message = Session.patch("/api/admin/referral-withdrawals/$id", JSONObject().put("status", next).put("adminNotes", notes[id] ?: "")) ?: "تم"
                                busy = false; reload++
                            }
                        }
                    }
            }
        }
    }
}

/** GET/PUT /admin/payment-methods. The loaded document is edited in place and sent back whole,
 *  so fields this screen does not show are preserved. */
@Composable
fun AdminPaymentsLive() {
    val scope = rememberCoroutineScope()
    var doc by remember { mutableStateOf<JSONObject?>(null) }
    var changed by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { JSONObject(Session.get("/api/admin/payment-methods")) }.onSuccess { doc = it }.onFailure { message = "تعذر التحميل" }
    }
    T("إدارة طرق الدفع", 16f, 900, Ink)
    message?.let { T(it, 12f, 700, Ink) }
    val d = doc ?: return
    key(changed) { JsonFields(d, "") { changed++ } }
    Press(if (busy) "جارٍ الحفظ…" else "حفظ إعدادات طرق الدفع", enabled = !busy) {
        busy = true
        scope.launch {
            message = Session.put("/api/admin/payment-methods", d) ?: "تم حفظ إعدادات طرق الدفع."
            busy = false
        }
    }
}

private val LABELS = mapOf("regular" to "طرق الدفع العادية", "crypto" to "العملات الرقمية", "bankak" to "بنكك", "mycashi" to "ماي كاشي", "ocash" to "أوكاش",
    "enabled" to "تفعيل", "accountNumber" to "رقم الحساب", "accountName" to "اسم صاحب الحساب", "currencies" to "العملات", "binancePay" to "Binance Pay")

@Composable
private fun JsonFields(o: JSONObject, path: String, onToggle: () -> Unit) {
    for (k in o.keys().asSequence().toList()) {
        val label = LABELS[k] ?: LABELS[k.lowercase()] ?: k
        when (val v = o.get(k)) {
            is JSONObject -> Card { T(label, 13f, 900, Ink); JsonFields(v, "$path.$k", onToggle) }
            is Boolean -> T((if (v) "☑ " else "☐ ") + label, 13f, 700, Ink, Modifier.clickable { o.put(k, !v); onToggle() }.padding(6.dp))
            is String -> {
                var text by remember("$path.$k") { mutableStateOf(v) }
                T(label, 11f, 700, Muted)
                Entry(text, "") { text = it; o.put(k, it) }
            }
        }
    }
}

/** A few site settings: only the changed keys are PATCHed. */
@Composable
fun AdminSettingsLive() {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf<JSONObject?>(null) }
    var rate by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var bar by remember { mutableStateOf("") }
    var maintenance by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { JSONObject(Session.get("/api/admin/settings")) }.onSuccess {
            loaded = it; rate = it.optString("usdToSdg"); notice = it.optString("maintenanceMessage"); bar = it.optString("announcementBar")
            maintenance = it.optBoolean("maintenanceMode")
        }.onFailure { message = "تعذر التحميل" }
    }
    T("إعدادات الموقع العامة", 16f, 900, Ink)
    message?.let { T(it, 12f, 700, Ink) }
    val old = loaded ?: return
    Card {
        T("سعر الدولار بالجنيه السوداني", 12f, 700, Ink)
        Entry(rate, "") { rate = it; confirm = false }
        T((if (maintenance) "☑ " else "☐ ") + "🛠️ وضع الصيانة (يغلق الموقع للزوار)", 13f, 700, if (maintenance) Red else Ink, Modifier.clickable { maintenance = !maintenance; confirm = false }.padding(6.dp))
        Entry(notice, "رسالة الصيانة المعروضة للزوار") { notice = it }
        Entry(bar, "شريط إعلاني (اتركه فارغاً للإخفاء)") { bar = it }
    }
    val body = JSONObject()
    if (rate != old.optString("usdToSdg")) body.put("usdToSdg", rate.trim())
    if (maintenance != old.optBoolean("maintenanceMode")) body.put("maintenanceMode", maintenance)
    if (notice != old.optString("maintenanceMessage")) body.put("maintenanceMessage", notice)
    if (bar != old.optString("announcementBar")) body.put("announcementBar", bar)
    val rateOk = !body.has("usdToSdg") || (rate.trim().toDoubleOrNull() ?: 0.0) >= 1
    Press(if (confirm) "تأكيد الحفظ" else "💾 حفظ التغييرات", enabled = !busy && body.length() > 0 && rateOk) {
        if (!confirm) confirm = true
        else {
            busy = true; confirm = false
            scope.launch {
                val error = Session.patch("/api/admin/settings", body)
                busy = false
                message = error ?: "تم الحفظ"
                if (error == null) loaded = JSONObject(old.toString()).apply { body.keys().forEach { put(it, body.get(it)) } }
            }
        }
    }
}
