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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Pink = Color(0xFFDB2777)
private val Red = Color(0xFFDC2626)
private val R12 = RoundedCornerShape(12.dp)

@Composable
private fun Entry(value: String, hint: String, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, Color(0xFFFBCFE8), R12).padding(10.dp),
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 12f, 400, Muted); f() } })

@Composable
private fun Press(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    T(label, 13f, 700, if (enabled) Pink else Muted, Modifier.clickable(enabled = enabled, onClick = onClick).border(1.dp, Color(0xFFFBCFE8), R12).padding(horizontal = 12.dp, vertical = 8.dp))

/** "edit" link that opens the given text fields of an admin item and saves them. */
@Composable
fun EditFields(item: JSONObject, path: String, fields: List<Pair<String, String>>, put: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val values = remember { mutableStateMapOf<String, String>() }
    val scope = rememberCoroutineScope()
    fun orig(k: String): String = if (item.isNull(k)) "" else if (k in Sdg.MONEY_KEYS) Sdg.editText(item.optString(k).toDoubleOrNull()) else item.optString(k)
    Press(if (open) "إغلاق التعديل" else "✎ تعديل") {
        open = !open
        if (open) for ((k, _) in fields) values[k] = orig(k)
    }
    if (open) {
        for ((k, label) in fields) { T(label, 11f, 700, Muted); Entry(values[k] ?: "", "") { values[k] = it } }
        Press("حفظ", !busy) {
            busy = true
            // PUT replaces the row, so it starts from the loaded item to keep the other columns
            val body = if (put) JSONObject(item.toString()).apply { remove("id"); remove("createdAt"); remove("updatedAt") } else JSONObject()
            for ((k, _) in fields) {
                val text = values[k] ?: ""
                if (text != orig(k))
                    body.put(k, if (item.opt(k) is Number) text.toDoubleOrNull()?.let { if (k in Sdg.MONEY_KEYS) Sdg.toUsd(it) else it }?.let { if (it % 1 == 0.0) it.toLong() else it } ?: item.get(k) else if (k in Sdg.MONEY_KEYS) Sdg.usdStr(text) else text)
            }
            scope.launch {
                message = if (put) Session.put(path, body) ?: "تم الحفظ — اضغط تحديث" else Session.patch(path, body) ?: "تم الحفظ — اضغط تحديث"
                busy = false
            }
        }
    }
    message?.let { T(it, 12f, 700, Ink) }
}

private val SET_MONEY = setOf("referralSignupBonus", "minWithdraw", "minReferralWithdraw")

private val SETTING_LABELS = listOf(
    "referralEnabled" to "نظام الإحالة مفعّل", "referralSignupBonus" to "مكافأة تسجيل المُحال (ج.س)", "referralCommissionPct" to "نسبة عمولة المشتريات (%)",
    "referralNotificationTemplate" to "نص إشعار الإحالة", "cashbackPct" to "نسبة الكاش باك (%)", "minWithdraw" to "الحد الأدنى للسحب المعتاد (ج.س)",
    "minReferralWithdraw" to "الحد الأدنى لسحب رصيد الإحالة (ج.س)", "callVerifyNumber" to "رقم التحقق بالاتصال", "vipBronzeMin" to "VIP برونزي",
    "vipSilverMin" to "VIP فضي", "vipGoldMin" to "VIP ذهبي", "vipDiamondMin" to "VIP ماسي", "appInstallEnabled" to "شاشة تحميل التطبيق",
    "appInstallForced" to "إجبار تحميل التطبيق", "appInstallDesc" to "وصف تحت زر التحميل", "googleLoginEnabled" to "تسجيل الدخول بـ Google",
    "supportWhatsapp" to "واتساب الدعم", "supportTelegram" to "تيليجرام الدعم", "siteName" to "اسم الموقع",
    "profitMarginSdg" to "هامش الربح (SDG)", "profitMarginSdg2" to "هامش الربح 2 (SDG)"
)

/** The rest of the site settings. Only changed keys are sent. */
@Composable
fun AdminMoreSettings() {
    var loaded by remember { mutableStateOf<JSONObject?>(null) }
    val values = remember { mutableStateMapOf<String, String>() }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(reload) {
        runCatching { JSONObject(Session.get("/api/admin/settings")) }.onSuccess { o ->
            values.clear()
            for ((k, _) in SETTING_LABELS) if (o.has(k) && !o.isNull(k)) values[k] = if (k in SET_MONEY) Sdg.editText(o.get(k).toString().toDoubleOrNull()) else o.get(k).toString()
            loaded = o
        }.onFailure { message = "تعذر التحميل" }
    }
    message?.let { T(it, 12f, 700, Ink) }
    val old = loaded ?: return
    for ((k, label) in SETTING_LABELS) {
        if (!old.has(k)) continue
        if (old.opt(k) is Boolean) Press((if (values[k] == "true") "☑ " else "☐ ") + label) { values[k] = (values[k] != "true").toString(); confirm = false }
        else { T(label, 12f, 700, Ink); Entry(values[k] ?: "", "") { values[k] = it; confirm = false } }
    }
    val body = JSONObject()
    for ((k, v) in values) if (v != (if (old.isNull(k)) "" else if (k in SET_MONEY) Sdg.editText(old.opt(k)?.toString()?.toDoubleOrNull()) else old.opt(k)?.toString() ?: ""))
        body.put(k, when (old.opt(k)) { is Boolean -> v == "true"; is Number -> v.toDoubleOrNull()?.let { if (k in SET_MONEY) Sdg.toUsd(it) else it } ?: old.get(k); else -> if (k in SET_MONEY) Sdg.usdStr(v) else v })
    Press(if (confirm) "تأكيد الحفظ (${body.length()})" else "💾 حفظ باقي الإعدادات", !busy && body.length() > 0) {
        if (!confirm) confirm = true
        else {
            busy = true; confirm = false
            scope.launch {
                val error = Session.patch("/api/admin/settings", body)
                busy = false
                message = error ?: "تم الحفظ"
                if (error == null) reload++
            }
        }
    }
}

/** Automatic crypto deposit (NOWPayments): POST creates an address, GET follows its status. */
@Composable
fun CryptoAutoDeposit() {
    val coins = listOf("usdttrc20" to "USDT · TRC20", "xrp" to "XRP", "usdcsol" to "USDC · Solana", "btc" to "BTC", "eth" to "ETH", "ltc" to "LTC")
    var coin by remember { mutableStateOf("usdttrc20") }
    var amount by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val d = order?.let { JSONObject(it) }
    Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFEE2E2), R12).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("شحن تلقائي بالعملات الرقمية", 15f, 900, Ink)
        if (d == null) {
            for (row in coins.chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((id, label) in row) Press((if (coin == id) "● " else "") + label) { coin = id }
            }
            Entry(amount, "المبلغ بالدولار (1 — 10,000)") { amount = it }
            val v = amount.toDoubleOrNull()
            Press(if (busy) "جارٍ إنشاء العنوان…" else "إنشاء عنوان الدفع", !busy && v != null && v >= 1 && v <= 10000) {
                busy = true; error = null
                scope.launch {
                    runCatching { Session.post("/api/wallet/crypto-deposit", JSONObject().put("amountUsd", v).put("payCurrency", coin)) }
                        .onSuccess { (status, text) ->
                            if (status in 200..299) order = text
                            else error = runCatching { JSONObject(text).getString("error") }.getOrDefault("فشل الطلب ($status)")
                        }.onFailure { error = "انقطع الاتصال. راجع سجل المعاملات قبل إعادة المحاولة" }
                    busy = false
                }
            }
        } else {
            val id = d.optInt("id")
            LaunchedEffect(id) {
                while (true) {
                    delay(15_000)
                    runCatching { JSONObject(Session.get("/api/wallet/crypto-deposit/$id")) }.onSuccess { order = it.toString() }
                }
            }
            T("أرسل بالضبط: " + d.optString("payAmount") + " " + d.optString("payCurrency").uppercase(), 16f, 900, Ink)
            T("\u2066" + d.optString("payAddress") + "\u2069", 13f, 700, Ink)
            Press("نسخ العنوان") { clipboard.setText(AnnotatedString(d.optString("payAddress"))) }
            val memo = if (d.isNull("payinExtraId")) "" else d.optString("payinExtraId")
            if (memo.isNotEmpty()) {
                T("⚠️ لازم ترسل الـ Memo/Tag مع التحويل، وإلا يضيع المبلغ: $memo", 13f, 900, Red)
                Press("نسخ الـ Tag") { clipboard.setText(AnnotatedString(memo)) }
            }
            T("الحالة: " + d.optString("status") + " • ينتهي: " + d.optString("expirationDate").take(16), 11f, 400, Muted)
            Press("طلب جديد") { order = null; amount = "" }
        }
        error?.let { T(it, 12f, 700, Red) }
    }
}
