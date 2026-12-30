package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Pink = Color(0xFFDB2777)
private val Deep = Color(0xFF831843)
private val Line = Color(0xFFFBCFE8)
private val Grad = cssGrad(GDir.BR, Color(0xFFEC4899), Color(0xFFE11D48))
private val Panel = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))

@Composable
private fun Frame(onNavigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp), content = content)
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Field(value: String, hint: String, lines: Int = 1, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { inner ->
            Box(Modifier.background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Line, RoundedCornerShape(16.dp)).padding(16.dp, 12.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF))
                inner()
            }
        })
}

/** pages/help.tsx */
@Composable
fun HelpScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var tab by remember { mutableStateOf("faq") }
    var cat by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<Int?>(null) }
    var voted by remember { mutableStateOf(mapOf<Int, Boolean>()) }
    val scope = rememberCoroutineScope()
    val faq by produceState(JSONArray()) { runCatching { JSONArray(Api.text("/api/faq")) }.onSuccess { value = it } }
    val status by produceState(JSONArray()) {
        while (true) { runCatching { JSONArray(Api.text("/api/status")) }.onSuccess { value = it }; delay(30_000) }
    }
    Frame(onNavigate) {
        PageHeader("المساعدة", "أسئلة شائعة وحالة الخدمة", onBack)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Panel.padding(6.dp), Arrangement.spacedBy(6.dp)) {
                for ((id, label) in listOf("faq" to "أسئلة شائعة", "status" to "حالة الخدمات"))
                    T(label, 12f, 700, if (tab == id) Color.White else Pink,
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).then(if (tab == id) Modifier.background(Grad) else Modifier).clickable { tab = id }.padding(vertical = 8.dp), align = TextAlign.Center)
            }
            if (tab == "faq") {
                Field(search, "ابحث في الأسئلة...") { search = it }
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
                    for ((id, label) in listOf("all" to "الكل", "wallet" to "المحفظة", "orders" to "الطلبات", "account" to "الحساب", "lounge" to "صالة الفخامة", "general" to "عام"))
                        T(label, 11f, 700, if (cat == id) Color.White else Pink,
                            Modifier.clip(RoundedCornerShape(12.dp)).background(if (cat == id) Pink else Color.White).clickable { cat = id }.padding(12.dp, 6.dp))
                }
                val rows = (0 until faq.length()).map { faq.getJSONObject(it) }.filter {
                    (cat == "all" || it.optString("category") == cat) && (search.isEmpty() || it.optString("question").contains(search) || it.optString("answer").contains(search))
                }
                Column(Panel) {
                    for (f in rows) {
                        val id = f.getInt("id")
                        Row(Modifier.fillMaxWidth().clickable { open = if (open == id) null else id }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            T(f.optString("question"), 14f, 700, Deep, Modifier.weight(1f).padding(end = 8.dp))
                            Lucide("chevron-down", 16.dp, Pink, Modifier.rotate(if (open == id) 180f else 0f))
                        }
                        if (open == id) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            T(f.optString("answer"), 12f, 400, Pink, lh = 2f)
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                                T("هل كانت الإجابة مفيدة؟", 11f, 400, Pink, Modifier.weight(1f))
                                for ((up, icon) in listOf(true to "thumbs-up", false to "thumbs-down")) {
                                    val on = voted[id] == up
                                    val col = if (up) Color(0xFF059669) else Pink
                                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) col else Color.White).border(1.dp, col.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                        .clickable(enabled = id !in voted) {
                                            voted = voted + (id to up)
                                            scope.launch { runCatching { Api.post("/api/faq/$id/feedback", JSONObject().put("helpful", up)) } }
                                        }.padding(6.dp)) { Lucide(icon, 14.dp, if (on) Color.White else col) }
                                }
                            }
                            if (voted[id] == false) T("لم أحصل على إجابتي — افتح تذكرة", 11f, 700, Color.White,
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Grad).clickable { onNavigate("/support/new") }.padding(vertical = 8.dp), align = TextAlign.Center)
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFFDF2F8)))
                    }
                    if (rows.isEmpty()) T("لا توجد نتائج", 12f, 400, Color(0xFF71717A), Modifier.fillMaxWidth().padding(24.dp), align = TextAlign.Center)
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Grad).clickable { onNavigate("/support/new") }.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Lucide("life-buoy", 20.dp, Color.White)
                    Column(Modifier.weight(1f)) {
                        T("لم تجد إجابتك؟", 14f, 800, Color.White)
                        T("افتح تذكرة دعم — رد فوري من AI ثم متابعة بشرية خلال دقائق", 11f, 400, Color.White)
                    }
                    Lucide("message-square-plus", 20.dp, Color.White)
                }
            } else {
                val items = (0 until status.length()).map { status.getJSONObject(it) }
                val down = items.any { it.optString("status") == "down" }
                val ok = items.all { it.optString("status") == "operational" }
                val col = if (down) Pink else if (ok) Color(0xFF059669) else Color(0xFFD97706)
                Row(Modifier.fillMaxWidth().background(col, RoundedCornerShape(24.dp)).padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Lucide(if (down) "x-circle" else if (ok) "check-circle-2" else "alert-triangle", 24.dp, Color.White)
                    T(if (down) "بعض الخدمات معطّلة" else if (ok) "جميع الخدمات تعمل بشكل ممتاز" else "أداء متراجع في بعض الخدمات", 16f, 800, Color.White)
                }
                Column(Panel) {
                    for (c in items) Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { T(c.optString("name"), 14f, 700, Deep); T(c.optString("description"), 10f, 400, Pink) }
                        Column(horizontalAlignment = Alignment.End) {
                            val s = c.optString("status")
                            T(if (s == "operational") "يعمل" else if (s == "degraded") "متراجع" else "متعطل", 10f, 800, if (s == "operational") Color(0xFF059669) else if (s == "degraded") Color(0xFFD97706) else Pink)
                            T(String.format(java.util.Locale.US, "%.2f%% uptime", c.optString("uptimePct").toDoubleOrNull() ?: 0.0), 10f, 400, Pink)
                        }
                    }
                }
            }
        }
    }
}

/** pages/product.tsx, signed-out state */
@Composable
fun ProductScreen(id: Int, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var data by remember { mutableStateOf<Pair<Product, String>?>(null) }
    var price by remember { mutableStateOf<Double?>(null) }
    var target by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    LaunchedEffect(id) {
        runCatching { Api.product(id) }.onSuccess { data = it }
        loading = false
        runCatching { JSONObject(Api.text("/api/dynamic-pricing/$id")) }.onSuccess { if (!it.isNull("price")) price = it.optDouble("price") }
        runCatching { JSONArray(Api.text("/api/flash-sales/active")) }.onSuccess { a ->
            (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.optInt("productId") == id }
                ?.let { price = it.optDouble("price") * (100 - it.optInt("discountPct")) / 100 }
        }
    }
    val found = data
    if (found != null && found.second == "app_subscriptions") {
        cache[id] = found.first
        SubDetailScreen(id, onNavigate, onBack)
        return
    }
    val cat = found?.second
    val meta = CATS.firstOrNull { it.slug == cat }
    val catName by produceState("الخدمة", cat) { runCatching { Api.categories() }.onSuccess { l -> l.firstOrNull { it.slug == cat }?.let { value = it.name } } }
    Frame(onNavigate) {
        PageHeader(if (loading) "تفاصيل الخدمة" else if (found == null) "غير موجود" else catName, "", onBack)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (loading) for (h in listOf(160, 96)) Box(Modifier.fillMaxWidth().height(h.dp).background(Color(0x80FCE7F3), RoundedCornerShape(24.dp)))
            else if (found == null) T("الخدمة غير موجودة", 16f, 700, Color.White, Modifier.fillMaxWidth().padding(vertical = 40.dp), align = TextAlign.Center)
            else {
                val p = found.first
                Column(Modifier.fillMaxWidth().background(if (meta != null) cssGrad(GDir.BR, Color(meta.c1), Color(meta.c2), Color(meta.c3)) else Grad, RoundedCornerShape(24.dp)).padding(20.dp)) {
                    meta?.let { Lucide(it.icon, 28.dp, Color.White, Modifier.padding(bottom = 12.dp)) }
                    T(p.name, 20f, 800, Color.White, lh = 1.25f)
                    T(p.description, 14f, 400, Color.White, Modifier.padding(top = 6.dp))
                    T("السعر", 11f, 400, Color.White, Modifier.padding(top = 16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        T("$" + String.format(java.util.Locale.US, "%,.2f", price ?: p.price) + " USD", 30f, 900, Color.White, Modifier.weight(1f))
                        if (p.badge.isNotEmpty()) T(p.badge, 12f, 700, Color.White, Modifier.background(Color(0x33FFFFFF), RoundedCornerShape(50)).padding(12.dp, 4.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val stats = listOf(
                        Triple("clock", "التسليم", p.delivery.ifEmpty { "خلال يوم" }),
                        if (p.quantity.isNotEmpty()) Triple("sparkles", "الكمية", p.quantity) else Triple("zap", "السرعة", "سريع"),
                        Triple("shield-check", "ضمان", "100%"))
                    for ((icon, label, v) in stats) Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Lucide(icon, 20.dp, Pink); T(label, 10f, 400, Color(0xFF71717A)); T(v, 12f, 700, Deep)
                    }
                }
                Column(Panel.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    T("بيانات التنفيذ", 16f, 700, Deep)
                    T("رابط الحساب أو الكود", 12f, 600, Deep)
                    Field(target, "مثال: @ovelin أو https://...") { target = it }
                    T("ملاحظات (اختياري)", 12f, 600, Deep)
                    Field(notes, "أي تفاصيل إضافية تساعدنا", 3) { notes = it }
                    BuyButton(id, price ?: p.price, target, notes, onNavigate)
                    AddToCartButton(id, target, notes, onNavigate)
                }
            }
        }
    }
}

@Composable
fun PurchaseButton(label: String, onClick: () -> Unit) {
    T(label, 16f, 700, Color.White, Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Grad).clickable(onClick = onClick).padding(vertical = 12.dp), align = TextAlign.Center)
}
