package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Red = Color(0xFFDC2626)
private val R16 = RoundedCornerShape(16.dp)

@Composable
private fun Action(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)
        .background(if (enabled) Color(0xFFEC4899) else Color(0xFFF9A8D4), R16).padding(12.dp)) {
        T(label, 14f, 700, Color.White, Modifier.fillMaxWidth(), align = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun Entry(value: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, Modifier.fillMaxWidth().border(1.dp, Color(0xFFFBCFE8), R16).padding(12.dp), singleLine = true,
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 13f, 400, Muted); f() } })
}

/** Cart. Checkout places every item through POST /api/orders, so balance rules stay on the server. */
@Composable
fun CartRoute(onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<JSONObject>?>(null) }
    var coupon by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var balance by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        runCatching { JSONArray(Session.get("/api/cart")) }
            .onSuccess { a -> items = List(a.length()) { a.getJSONObject(it) } }
            .onFailure { message = "تعذر تحميل السلة" }
        runCatching { balance = JSONObject(Session.get("/api/wallet")).optString("balance") }
    }
    val list = items
    val ready = list?.filter { it.optBoolean("active", true) }.orEmpty()
    val total = ready.sumOf { it.optString("price").toDoubleOrNull() ?: 0.0 }
    fun money(v: Double) = Sdg.fmt(v)

    fun checkout() {
        busy = true; confirm = false; message = null
        scope.launch {
            var sent = 0
            var error: String? = null
            for (item in ready) {
                val body = JSONObject().put("productId", item.getInt("productId")).put("targetInfo", item.optString("targetInfo"))
                if (!item.isNull("notes")) body.put("notes", item.optString("notes"))
                if (coupon.isNotBlank()) body.put("couponCode", coupon.trim())
                error = Session.send("/api/orders", body)
                if (error != null) break
                sent++
                // remove only what was really ordered, so a retry cannot buy it twice
                runCatching { Session.delete("/api/cart/" + item.getInt("id")) }
                    .onFailure { error = "تم الطلب لكن تعذر حذفه من السلة — احذفه يدوياً ولا تعيد شراءه" }
                if (error != null) break
            }
            busy = false
            if (error == null) onNavigate("/orders")
            else { message = if (sent > 0) "تم $sent طلب، ثم توقف: $error" else error; reload++ }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            PageHeader("سلة التسوق", if (list == null) "…" else "${list.size} عنصر", { onNavigate("/") }, light = true)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                message?.let { T(it, 12f, 700, Red) }
                if (list != null && list.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Lucide("shopping-cart", 48.dp, Color(0xFFF9A8D4))
                        T("سلتك فارغة", 16f, 800, Ink)
                        Action("تصفح الأقسام") { onNavigate("/categories") }
                    }
                }
                for (item in list.orEmpty()) Row(Modifier.fillMaxWidth().background(Color.White, R16).border(1.dp, Color(0xFFFBCFE8), R16).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.background(Color(0xFFFDF2F8), R16).padding(10.dp)) { Lucide("shopping-bag", 20.dp, Color(0xFFDB2777)) }
                    Column(Modifier.weight(1f)) {
                        T(item.optString("productName"), 14f, 800, Ink)
                        T(item.optString("targetInfo"), 11f, 400, Muted, maxLines = 1)
                        T(money(item.optString("price").toDoubleOrNull() ?: 0.0) + " ج.س", 14f, 900, Color(0xFFDB2777))
                        if (!item.optBoolean("active", true)) T("غير متاح حالياً", 11f, 700, Red)
                    }
                    Box(Modifier.clickable(enabled = !busy) {
                        scope.launch { runCatching { Session.delete("/api/cart/" + item.getInt("id")) }.onFailure { message = "تعذر الحذف" }; reload++ }
                    }.background(Color(0xFFFEF2F2), R16).padding(10.dp)) { Lucide("trash-2", 16.dp, Red) }
                }
                if (ready.isNotEmpty()) Column(Modifier.fillMaxWidth().background(Color(0xFFFDF2F8), R16).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row { T("الإجمالي", 14f, 700, Ink, Modifier.weight(1f)); T(money(total) + " ج.س", 18f, 900, Ink) }
                    T("رصيدك: " + (balance?.let { Sdg.str(it.toString()) } ?: "—"), 12f, 400, Muted)
                    Entry(coupon, "كود الخصم (اختياري)") { coupon = it }
                    Action(if (busy) "جارٍ الشراء…" else if (confirm) "تأكيد: خصم ${money(total)} ج.س من رصيدك" else "إتمام الشراء", !busy) {
                        if (confirm) checkout() else confirm = true
                    }
                }
            }
        }
        BottomNav("/cart", onNavigate, Modifier.align(Alignment.BottomCenter))
    }
}

/** "add to cart" next to every purchase button */
@Composable
fun AddToCartButton(productId: Int, target: String, notes: String, onNavigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var message by remember(productId) { mutableStateOf<String?>(null) }
    var added by remember(productId, target, notes) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
        when {
            added -> onNavigate("/cart")
            Session.user == null -> onNavigate("/login")
            target.isBlank() -> message = "أدخل رابط أو معلومات الحساب"
            else -> {
                busy = true
                scope.launch {
                    val body = JSONObject().put("productId", productId).put("qty", 1).put("targetInfo", target.trim())
                    if (notes.isNotBlank()) body.put("notes", notes.trim())
                    message = Session.send("/api/cart", body)
                    added = message == null
                    busy = false
                }
            }
        }
    }.background(Color.White, R16).border(2.dp, Color(0xFFEC4899), R16).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Lucide("shopping-cart", 16.dp, Color(0xFFDB2777))
        T(if (busy) "جارٍ..." else if (added) "✓ أضيف — عرض السلة" else "أضف للسلة", 14f, 800, Color(0xFFDB2777))
    }
    message?.let { T(it, 12f, 700, Red) }
}

/** subscribe dialog: POST /api/subscriptions/subscribe */
@Composable
fun SubscribeDialog(plan: Plan, onClose: () -> Unit, onNavigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var target by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T(plan.name, 16f, 900, Ink)
            T(Sdg.withUnit(plan.price.toString().toDoubleOrNull() ?: 0.0) + " • كل " + plan.days + " يوم", 13f, 700, Color(0xFFDB2777))
            Entry(target, "معلومات الحساب") { target = it }
            message?.let { T(it, 12f, 700, if (done) Color(0xFF15803D) else Red) }
            Action(if (busy) "جارٍ..." else "اشترك الآن", !busy && !done && target.isNotBlank()) {
                busy = true
                scope.launch {
                    val error = Session.send("/api/subscriptions/subscribe", JSONObject().put("planId", plan.id).put("targetInfo", target.trim()))
                    busy = false
                    done = error == null
                    message = error ?: "تم الاشتراك"
                }
            }
            T("إغلاق", 12f, 700, Muted, Modifier.clickable(enabled = !busy, onClick = onClose))
        }
    }
}

/** instant code purchase: POST /api/orders/instant-buy */
@Composable
fun InstantBuy(code: CodePackage) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var codes by remember { mutableStateOf<List<String>>(emptyList()) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    error?.let { T(it, 12f, 700, Red) }
    for (c in codes) T("\u2066$c\u2069  ⧉", 15f, 900, Ink, Modifier.clickable { clipboard.setText(androidx.compose.ui.text.AnnotatedString(c)) }.padding(vertical = 4.dp))
    if (codes.isEmpty()) Action(if (busy) "جارٍ..." else "شراء الآن • " + Sdg.withUnit(code.price.toString().toDoubleOrNull() ?: 0.0), !busy) {
        if (Session.user == null) error = "سجّل الدخول للطلب"
        else {
            busy = true; error = null
            scope.launch {
                runCatching { Session.post("/api/orders/instant-buy", JSONObject().put("productId", code.id).put("quantity", 1)) }
                    .onSuccess { (status, text) ->
                        val o = runCatching { JSONObject(text) }.getOrNull()
                        if (status in 200..299) {
                            val a = o?.optJSONArray("codes")
                            codes = if (a != null) List(a.length()) { a.getString(it) } else listOfNotNull(o?.optString("code"))
                        } else error = o?.optString("error") ?: "فشل الطلب"
                    }
                    .onFailure { error = "انقطع الاتصال. راجع طلباتك قبل إعادة الشراء" }
                busy = false
            }
        }
    }
}
