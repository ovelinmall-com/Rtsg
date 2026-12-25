package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DAPI_BG = Color(0xFFFFF9FC)
private val DAPI_PINK = Color(0xFFE11D68)
private val DAPI_PINK_DARK = Color(0xFF9F1239)
private val DAPI_INK = Color(0xFF35142A)
private val DAPI_MUTED = Color(0xFF8B7180)
private val DAPI_LINE = Color(0xFFF3D4E1)
private val DAPI_GREEN = Color(0xFF047857)

private fun dapiStr(o: JSONObject, key: String, fallback: String = ""): String = o.optString(key).takeIf { it.isNotBlank() && it != "null" } ?: fallback
private fun dapiIds(o: JSONObject): List<Int> = buildList {
    val a = o.optJSONArray("allowedProductIds") ?: JSONArray()
    for (i in 0 until a.length()) a.optInt(i).takeIf { it > 0 }?.let(::add)
}
private fun dapiDate(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return "لم يُستخدم بعد"
    return runCatching {
        val parsed = java.time.Instant.parse(raw)
        SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale("ar")).format(Date.from(parsed))
    }.getOrDefault(raw.take(16).replace('T', ' '))
}

@Composable
private fun DapiText(value: String, size: Float = 12f, weight: Int = 500, color: Color = DAPI_INK, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Unspecified, maxLines: Int = Int.MAX_VALUE) {
    T(value, size, weight, color, modifier, align = align, maxLines = maxLines)
}

@Composable
private fun DapiButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, outlined: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (outlined) Brush.horizontalGradient(listOf(Color.White, Color.White)) else if (enabled) Brush.horizontalGradient(listOf(DAPI_PINK, DAPI_PINK_DARK)) else Brush.horizontalGradient(listOf(Color.LightGray, Color.Gray)))
            .then(if (outlined) Modifier.border(1.dp, DAPI_LINE, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) { DapiText(label, 11f, 850, if (outlined) DAPI_PINK_DARK else Color.White) }
}

@Composable
private fun DapiInput(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.White).border(1.dp, DAPI_LINE, RoundedCornerShape(13.dp)).padding(horizontal = 12.dp, vertical = 12.dp),
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = DAPI_INK, fontSize = 12.sp),
        decorationBox = { inner -> Box { if (value.isBlank()) DapiText(hint, 11f, 400, DAPI_MUTED); inner() } }
    )
}

@Composable
private fun DapiCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(Color.White).border(1.dp, DAPI_LINE, RoundedCornerShape(23.dp)).padding(15.dp), content = content)
}

@Composable
fun NativeDeveloperApiScreen(onNavigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var keys by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var products by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var productsLoading by remember { mutableStateOf(false) }
    var createOpen by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf<Pair<String, String>?>(null) }
    var busyKeyId by remember { mutableStateOf<Int?>(null) }
    var busyAction by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var createError by remember { mutableStateOf("") }

    suspend fun loadKeys() {
        loading = true
        try {
            keys = Api.getArray("/api/account/developer-api/keys").let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
            error = ""
            if (keys.any { !it.optBoolean("allServices") } && products.isEmpty()) {
                productsLoading = true
                try {
                    products = Api.getArray("/api/account/developer-api/products").let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
                } catch (e: Throwable) { error = e.message ?: "تعذر تحميل قائمة الخدمات" }
                productsLoading = false
            }
        } catch (e: Throwable) {
            error = e.message ?: "تعذر تحميل مفاتيح API"
            if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
        } finally { loading = false }
    }

    LaunchedEffect(Unit) { loadKeys() }

    Column(Modifier.fillMaxSize().background(DAPI_BG)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 22.dp)) {
            // Native rendering of the original developer portal hero section.
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF35142A), Color(0xFF4C1736), Color(0xFF24101D)))).padding(horizontal = 20.dp, vertical = 23.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    DapiText("‹ رجوع", 11f, 800, Color.White, Modifier.clickable { onNavigate("/account") }.padding(6.dp))
                    DapiText("OVELIN MALL / API", 10f, 900, Color(0xFFFBCFE8))
                }
                Spacer(Modifier.height(14.dp))
                DapiText("خدماتنا، من داخل منصّتك.", 27f, 900, Color.White)
                DapiText("واجهة API لمطوري مواقع التسويق الاجتماعي. أنشئ المفتاح مرة واحدة، واستخدم رقم الخدمة الظاهر بجانب شارة «آلي» في كرت المتجر.", 11f, 500, Color(0xFFFCE7F3), Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(15.dp))
                listOf(
                    "🔐 المفتاح للخادم إلى الخادم فقط، وليس للمتصفح.",
                    "🛡 المفتاح الجديد يتيح كل خدمات الرشق النشطة؛ استخدم رقم الخدمة في طلبك.",
                    "✓ الطلبات تخصم من رصيد محفظتك الحالي بالدولار."
                ).forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .07f)).border(1.dp, Color.White.copy(alpha = .1f), RoundedCornerShape(14.dp)).padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        DapiText(line, 10f, 650, Color(0xFFFFF1F7))
                    }
                }
                DapiText("⚠ لا توجد نقطة API لإعادة التعبئة أو التعويض. أرسل الطلبات من خادمك مع مفتاح تكرار فريد لتجنب الخصم المكرر.", 10f, 700, Color(0xFFFDE68A), Modifier.padding(top = 9.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .08f)).padding(11.dp))
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (error.isNotBlank()) DapiCard {
                    DapiText(error, 11f, 700, Color(0xFFB91C1C))
                    DapiButton("إعادة المحاولة", onClick = { scope.launch { loadKeys() } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        DapiText("إدارة الوصول", 9f, 900, DAPI_PINK)
                        DapiText("مفاتيح API", 20f, 900)
                        DapiText("${keys.size} من 10 مفاتيح فعّالة كحد أقصى", 9f, 500, DAPI_MUTED)
                    }
                    DapiButton("＋ مفتاح جديد", enabled = keys.count { it.optBoolean("isActive") } < 10, onClick = { createError = ""; newName = ""; createOpen = true })
                }
                when {
                    loading -> repeat(2) { DapiCard { DapiText("جار تحميل مفاتيح API…", 11f, 600, DAPI_MUTED) } }
                    keys.isEmpty() && error.isBlank() -> DapiCard {
                        DapiText("⌘", 30f, 900, DAPI_PINK, Modifier.fillMaxWidth(), TextAlign.Center)
                        DapiText("ابدأ بمفتاح مخصص", 15f, 900, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
                        DapiText("أنشئ مفتاحاً لكل موقع أو بيئة، ثم استخدم رقم الخدمة الذي يرجعه دليل API.", 10f, 500, DAPI_MUTED, Modifier.fillMaxWidth(), TextAlign.Center)
                        DapiButton("إنشاء أول مفتاح", Modifier.fillMaxWidth(), onClick = { createError = ""; createOpen = true })
                    }
                    else -> keys.forEach { apiKey ->
                        DeveloperApiKeyCardNative(
                            apiKey = apiKey,
                            products = products,
                            productsLoading = productsLoading,
                            busy = busyKeyId == apiKey.optInt("id"),
                            onUpdate = { name, ids ->
                                val id = apiKey.optInt("id")
                                scope.launch {
                                    busyKeyId = id; busyAction = "update"; error = ""; info = ""
                                    try {
                                        val body = JSONObject().put("name", name)
                                        if (ids != null) body.put("allowedProductIds", JSONArray(ids))
                                        Api.patch("/api/account/developer-api/keys/$id", body)
                                        info = "تم حفظ إعدادات المفتاح"
                                        loadKeys()
                                    } catch (e: Throwable) { error = e.message ?: "تعذر تحديث المفتاح"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") }
                                    busyKeyId = null; busyAction = ""
                                }
                            },
                            onRotate = {
                                val id = apiKey.optInt("id")
                                scope.launch {
                                    busyKeyId = id; busyAction = "rotate"; error = ""; info = ""
                                    try {
                                        val result = Api.postJson("/api/account/developer-api/keys/$id/rotate", JSONObject())
                                        secret = result.optString("key") to dapiStr(result.optJSONObject("keyInfo") ?: JSONObject(), "name", dapiStr(apiKey, "name"))
                                        loadKeys()
                                    } catch (e: Throwable) { error = e.message ?: "تعذر تدوير المفتاح" }
                                    busyKeyId = null; busyAction = ""
                                }
                            },
                            onRevoke = {
                                val id = apiKey.optInt("id")
                                scope.launch {
                                    busyKeyId = id; busyAction = "revoke"; error = ""; info = ""
                                    try { Api.delete("/api/account/developer-api/keys/$id"); info = "تم إلغاء المفتاح"; loadKeys() }
                                    catch (e: Throwable) { error = e.message ?: "تعذر إلغاء المفتاح" }
                                    busyKeyId = null; busyAction = ""
                                }
                            }
                        )
                    }
                }
                if (info.isNotBlank()) DapiText(info, 10f, 800, DAPI_GREEN)

                DapiText("مرجع سريع", 10f, 900, DAPI_PINK)
                DapiText("ابدأ مع API", 20f, 900)
                DapiText("أرسل المفتاح في ترويسة Authorization: Bearer من خادمك، وليس من المتصفح. الخدمة الجديدة تُختار برقمها من قائمة الخدمات، واستخدم Idempotency-Key فريداً لكل طلب.", 10f, 500, DAPI_MUTED)
                DeveloperApiExampleNative("استعراض الخدمات والأسعار بالدولار", "GET", "/api/v1/services", "curl https://ovelinmall.com/api/v1/services \\\n  -H \"Authorization: Bearer YOUR_API_KEY\"", clipboard)
                DeveloperApiExampleNative("معرفة رصيد المحفظة بالدولار", "GET", "/api/v1/balance", "curl https://ovelinmall.com/api/v1/balance \\\n  -H \"Authorization: Bearer YOUR_API_KEY\"", clipboard)
                DeveloperApiExampleNative("إنشاء طلب — المفتاح الفريد يمنع تكرار الخصم", "POST", "/api/v1/orders", "curl -X POST https://ovelinmall.com/api/v1/orders \\\n  -H \"Authorization: Bearer YOUR_API_KEY\" \\\n  -H \"Idempotency-Key: order-2026-000001\" \\\n  -H \"Content-Type: application/json\" \\\n  -d '{\n    \"service\": 123,\n    \"link\": \"https://example.com/profile\",\n    \"quantity\": 500\n  }'", clipboard)
                DeveloperApiExampleNative("متابعة حالة طلب", "GET", "/api/v1/orders/{orderId}", "curl https://ovelinmall.com/api/v1/orders/98765 \\\n  -H \"Authorization: Bearer YOUR_API_KEY\"", clipboard)
                DapiCard {
                    DapiText("حقول الطلب", 13f, 900)
                    listOf(
                        "service — رقم الخدمة من كتالوج الخدمات.",
                        "link — رابط الوجهة المطلوب تنفيذ الخدمة عليه.",
                        "quantity — العدد للخدمات العادية. لخدمات التعليقات المخصصة أرسل comments كسطور منفصلة بدل الكمية."
                    ).forEach { DapiText("• $it", 10f, 500, DAPI_MUTED, Modifier.padding(top = 5.dp)) }
                }
                DapiCard {
                    DapiText("ممارسات أمان أساسية", 13f, 900)
                    listOf("خزّن السر في متغيرات بيئة الخادم، وليس في شفرة الواجهة.", "أنشئ مفتاحاً منفصلاً لكل موقع وامنحه أقل صلاحية لازمة.", "دوّر المفتاح فوراً عند الاشتباه بتسربه؛ المفتاح القديم يتوقف عن العمل.").forEach { DapiText("• $it", 10f, 500, DAPI_MUTED, Modifier.padding(top = 6.dp)) }
                }
            }
        }
    }

    if (createOpen) {
        Dialog(onDismissRequest = { if (busyAction != "create") createOpen = false }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(DAPI_BG).padding(19.dp)) {
                DapiText("تفعيل مباشر", 9f, 900, DAPI_PINK)
                DapiText("إنشاء مفتاح API", 19f, 900)
                DapiText("اكتب اسماً للموقع وسيُنشأ المفتاح تلقائياً للخدمات كلها.", 10f, 500, DAPI_MUTED, Modifier.padding(top = 5.dp))
                DapiText("اسم واضح للمفتاح", 11f, 800, DAPI_PINK_DARK, Modifier.padding(top = 15.dp))
                DapiInput(newName, { newName = it.take(80) }, "مثال: الموقع الرئيسي — إنتاج")
                DapiText("المفتاح يتيح خدمات الرشق النشطة كلها. استخدم رقم الخدمة الظاهر بجانب شارة «آلي» في كرت المتجر، وتُخصم الطلبات من رصيد محفظتك بالدولار.", 10f, 600, Color(0xFF92400E), Modifier.padding(top = 12.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFFFF3CD)).padding(11.dp))
                if (createError.isNotBlank()) DapiText(createError, 10f, 700, Color(0xFFB91C1C), Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DapiButton(if (busyAction == "create") "جار الإنشاء…" else "إنشاء المفتاح", Modifier.weight(1f), enabled = newName.trim().length >= 2 && busyAction != "create") {
                        scope.launch {
                            busyAction = "create"; createError = ""
                            try {
                                val created = Api.postJson("/api/account/developer-api/keys", JSONObject().put("name", newName.trim()))
                                secret = created.optString("key") to dapiStr(created.optJSONObject("keyInfo") ?: JSONObject(), "name", newName.trim())
                                createOpen = false; newName = ""; loadKeys()
                            } catch (e: Throwable) { createError = e.message ?: "تعذر إنشاء المفتاح"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") }
                            busyAction = ""
                        }
                    }
                    DapiButton("إلغاء", outlined = true, enabled = busyAction != "create") { createOpen = false }
                }
            }
        }
    }

    secret?.let { (key, name) ->
        Dialog(onDismissRequest = { secret = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(DAPI_BG).padding(18.dp)) {
                DapiText("🔐 احفظ مفتاحك الآن", 18f, 900)
                DapiText("$name · لن يظهر هذا السر مرة أخرى", 10f, 600, DAPI_MUTED, Modifier.padding(top = 4.dp))
                DapiText("مفتاح API الكامل", 10f, 800, DAPI_PINK_DARK, Modifier.padding(top = 14.dp))
                DapiText(key, 11f, 800, Color(0xFFFCE7F3), Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).clip(RoundedCornerShape(12.dp)).background(Color(0xFF281421)).padding(13.dp))
                DapiText("هذا المفتاح اعتماد سري للخادم إلى الخادم. لا تضعه في المتصفح أو تطبيق العميل، ولا ترسله لأحد.", 10f, 600, Color(0xFF92400E), Modifier.padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF3CD)).padding(10.dp))
                Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DapiButton("نسخ المفتاح", Modifier.weight(1f), onClick = { clipboard.setText(AnnotatedString(key)); info = "تم نسخ المفتاح" })
                    DapiButton("انتهيت", outlined = true, onClick = { secret = null })
                }
            }
        }
    }
}

@Composable
private fun DeveloperApiKeyCardNative(
    apiKey: JSONObject,
    products: List<JSONObject>,
    productsLoading: Boolean,
    busy: Boolean,
    onUpdate: (String, List<Int>?) -> Unit,
    onRotate: () -> Unit,
    onRevoke: () -> Unit
) {
    val keyId = apiKey.optInt("id")
    val allServices = apiKey.optBoolean("allServices")
    val isActive = apiKey.optBoolean("isActive")
    var editing by remember(keyId) { mutableStateOf(false) }
    var name by remember(keyId) { mutableStateOf(dapiStr(apiKey, "name")) }
    var selectedIds by remember(keyId) { mutableStateOf(dapiIds(apiKey)) }
    var serviceSearch by remember(keyId) { mutableStateOf("") }
    var confirmRevoke by remember(keyId) { mutableStateOf(false) }
    val allowedCount = dapiIds(apiKey).size
    DapiCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DapiText("⚿", 22f, 900, if (isActive) DAPI_GREEN else DAPI_PINK)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    DapiText(dapiStr(apiKey, "name"), 14f, 900, modifier = Modifier.weight(1f), maxLines = 1)
                    DapiText(if (isActive) "نشط" else "ملغى", 9f, 850, if (isActive) DAPI_GREEN else DAPI_PINK_DARK, Modifier.clip(CircleShape).background(if (isActive) Color(0xFFDCFCE7) else Color(0xFFFFE4E6)).padding(horizontal = 9.dp, vertical = 5.dp))
                }
                DapiText(dapiStr(apiKey, "tokenPrefix") + "••••••••", 10f, 600, DAPI_PINK_DARK, Modifier.fillMaxWidth(), maxLines = 1)
            }
            DapiButton(if (editing) "إخفاء" else "تعديل", outlined = true) { editing = !editing; if (editing) { name = dapiStr(apiKey, "name"); selectedIds = dapiIds(apiKey) } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF5F9)).padding(10.dp)) {
                DapiText("الخدمات المسموحة", 9f, 600, DAPI_PINK_DARK)
                DapiText(if (allServices) "كل خدمات الرشق" else "$allowedCount خدمة", 12f, 900)
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF5F9)).padding(10.dp)) {
                DapiText("آخر استخدام", 9f, 600, DAPI_PINK_DARK)
                DapiText(dapiDate(dapiStr(apiKey, "lastUsedAt").ifBlank { null }), 9f, 700, maxLines = 2)
            }
        }
        DapiText("أُنشئ في ${dapiDate(dapiStr(apiKey, "createdAt"))}", 9f, 500, DAPI_MUTED, Modifier.padding(top = 8.dp))
        if (editing) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(DAPI_LINE))
            DapiText("اسم المفتاح", 10f, 800, DAPI_PINK_DARK, Modifier.padding(top = 12.dp, bottom = 5.dp))
            DapiInput(name, { name = it.take(80) }, "اسم المفتاح")
            if (allServices) {
                DapiText("هذا المفتاح يستخدم كل خدمات الرشق النشطة. رقم الخدمة الذي تضعه في كود موقعك يظهر بجانب شارة «آلي» في كرت الخدمة بالمتجر، وتُخصم الطلبات من رصيد محفظتك.", 9f, 600, Color(0xFF92400E), Modifier.padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF3CD)).padding(10.dp))
            } else {
                DapiText("الخدمات المسموحة للمفتاح • ${selectedIds.size} مختارة", 11f, 900, DAPI_PINK_DARK, Modifier.padding(top = 10.dp))
                DapiInput(serviceSearch, { serviceSearch = it }, "ابحث باسم الخدمة أو المنصة")
                if (productsLoading) DapiText("جار تحميل الخدمات…", 9f, 500, DAPI_MUTED)
                val filtered = products.filter { p -> serviceSearch.isBlank() || listOf(dapiStr(p, "name"), dapiStr(p, "description"), dapiStr(p, "platform")).any { it.contains(serviceSearch, true) } }.take(60)
                Column(Modifier.heightIn(max = 270.dp).verticalScroll(rememberScrollState())) {
                    filtered.forEach { p ->
                        val productId = p.optInt("productId")
                        val checked = productId in selectedIds
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(13.dp)).background(if (checked) Color(0xFFFFF0F5) else Color.White).border(1.dp, if (checked) Color(0xFFF3B4CD) else DAPI_LINE, RoundedCornerShape(13.dp)).clickable { selectedIds = if (checked) selectedIds.filterNot { it == productId } else selectedIds + productId }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            DapiText(if (checked) "☑" else "□", 17f, 900, DAPI_PINK)
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                DapiText(dapiStr(p, "name"), 10f, 850)
                                DapiText(dapiStr(p, "description", dapiStr(p, "platform")), 8f, 500, DAPI_MUTED, maxLines = 2)
                                DapiText("${dapiStr(p, "platform")} • $${String.format(Locale.US, "%.2f", p.optDouble("price"))} لكل 1000 • الحد ${p.optInt("min")}–${p.optInt("max")}", 8f, 600, DAPI_PINK_DARK)
                            }
                        }
                    }
                    if (filtered.isEmpty()) DapiText("لا توجد خدمات مطابقة للبحث.", 10f, 600, DAPI_MUTED, Modifier.fillMaxWidth().padding(12.dp), TextAlign.Center)
                }
                if (selectedIds.isEmpty()) DapiText("اختر خدمة واحدة على الأقل.", 9f, 700, Color(0xFFB91C1C))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                DapiButton(if (busy) "جار الحفظ…" else "حفظ التغييرات", Modifier.weight(1f), enabled = !busy && name.trim().length >= 2 && (allServices || selectedIds.isNotEmpty()), onClick = { onUpdate(name.trim(), if (allServices) null else selectedIds) })
                DapiButton("تدوير المفتاح", outlined = true, enabled = !busy && isActive, onClick = onRotate)
            }
            if (!confirmRevoke) DapiButton("إلغاء هذا المفتاح", Modifier.fillMaxWidth().padding(top = 8.dp), outlined = true, enabled = !busy && isActive) { confirmRevoke = true }
            else DapiCard(Modifier.padding(top = 8.dp)) {
                DapiText("سيُمنع هذا المفتاح من تقديم طلبات جديدة. هل تريد المتابعة؟", 10f, 800, Color(0xFF991B1B))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DapiButton("تأكيد الإلغاء", Modifier.weight(1f), enabled = !busy, onClick = onRevoke)
                    DapiButton("تراجع", outlined = true, onClick = { confirmRevoke = false })
                }
            }
        }
    }
}

@Composable
private fun DeveloperApiExampleNative(title: String, method: String, path: String, code: String, clipboard: androidx.compose.ui.platform.ClipboardManager) {
    var copied by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF281421)).border(1.dp, Color(0xFF57354B), RoundedCornerShape(18.dp))) {
        Row(Modifier.fillMaxWidth().padding(11.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                DapiText(method, 8f, 900, if (method == "POST") Color(0xFFFDE68A) else Color(0xFF86EFAC), Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 7.dp, vertical = 5.dp))
                DapiText(path, 9f, 700, Color(0xFFFCE7F3), maxLines = 1)
            }
            DapiText(if (copied) "نُسخ" else "نسخ", 9f, 800, Color(0xFFFBCFE8), Modifier.clickable { clipboard.setText(AnnotatedString(code)); copied = true }.padding(5.dp))
        }
        DapiText(code, 9f, 500, Color(0xFFF7DCE9), Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 13.dp, vertical = 11.dp))
        DapiText(title, 9f, 800, Color(0xFFFCE7F3), Modifier.fillMaxWidth().background(Color.White.copy(alpha = .06f)).padding(10.dp), TextAlign.End)
    }
}
