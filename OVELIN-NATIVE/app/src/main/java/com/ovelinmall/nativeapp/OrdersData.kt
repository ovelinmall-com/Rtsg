package com.ovelinmall.nativeapp

import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() }

/** GET /api/orders/me */
suspend fun loadOrders(): List<OrderItem> {
    val a = JSONArray(Session.get("/api/orders/me"))
    return List(a.length()) { i ->
        val o = a.getJSONObject(i)
        OrderItem(
            id = o.getInt("id"), productName = o.optString("productName"),
            price = o.str("price")?.toDoubleOrNull() ?: 0.0, status = o.optString("status"), createdAt = o.optString("createdAt"),
            finalPrice = o.str("finalPrice")?.toDoubleOrNull(), targetInfo = o.str("targetInfo"), notes = o.str("notes")
        )
    }
}

@Composable
fun OrdersRoute(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var orders by remember { mutableStateOf<List<OrderItem>?>(null) }
    var reload by remember { mutableStateOf(0) }
    var pending by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    fun toast(t: String) = android.widget.Toast.makeText(context, t, android.widget.Toast.LENGTH_LONG).show()
    val signedIn = Session.user != null
    LaunchedEffect(signedIn, reload) {
        if (!signedIn) { orders = null; return@LaunchedEffect }
        // same as the site: keep the list fresh while the page is open
        while (true) {
            runCatching { loadOrders() }.onSuccess { orders = it }.onFailure { if (orders == null) toast("تعذر تحميل الطلبات") }
            delay(15_000)
        }
    }
    if (!signedIn) { LoginScreen(onNavigate); return }
    OrdersScreen(
        onNavigate, onBack, orders = orders ?: emptyList(), loading = orders == null, reorderPending = pending,
        onRefresh = { reload++ },
        onCancel = { id ->
            scope.launch {
                toast(Session.send("/api/orders/$id/cancel", JSONObject()) ?: "تم إلغاء الطلب")
                reload++
            }
        },
        onReorder = { id ->
            if (!pending) {
                pending = true
                scope.launch {
                    val error = Session.send("/api/orders/$id/reorder", JSONObject())
                    toast(error ?: "تم إرسال الطلب")
                    pending = false
                    reload++
                }
            }
        }
    )
}

/** Buy button and balance note of pages/product.tsx */
@Composable
fun BuyButton(productId: Int, price: Double, target: String, notes: String, onNavigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val signedIn = Session.user != null
    var balance by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(signedIn) {
        if (signedIn) runCatching { balance = JSONObject(Session.get("/api/wallet")).str("balance") }
    }
    val money = "$" + String.format(java.util.Locale.US, "%,.2f", price)
    PurchaseButton(if (!signedIn) "سجّل الدخول للطلب" else if (busy) "جارٍ..." else "اطلب • $money USD") {
        when {
            !signedIn -> onNavigate("/login")
            busy -> Unit
            target.isBlank() -> error = "أدخل رابط أو معلومات الحساب"
            else -> {
                busy = true; error = null
                scope.launch {
                    val body = JSONObject().put("productId", productId).put("targetInfo", target.trim())
                    if (notes.isNotBlank()) body.put("notes", notes.trim())
                    error = Session.send("/api/orders", body)
                    busy = false
                    if (error == null) onNavigate("/orders")
                }
            }
        }
    }
    error?.let { T(it, 12f, 700, androidx.compose.ui.graphics.Color(0xFFDC2626)) }
    if (signedIn) T("سيتم خصم المبلغ من رصيدك. رصيدك: $" + (balance ?: "—"), 11f, 400, androidx.compose.ui.graphics.Color(0xFF8A5C73))
}
