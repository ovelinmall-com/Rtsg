package com.ovelinmall.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private val P500 = Color(0xFFEC4899)
private val P600 = Color(0xFFDB2777)
private val P900 = Color(0xFF831843)
private val Muted = Color(0xFF71717A)
private val White = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))
private fun usdMoney(v: Double) = "$" + String.format(java.util.Locale.US, "%,.2f", v) + " USD"

@Composable
private fun Page(onNavigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp), content = content)
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Struck(text: String, size: Float) {
    androidx.compose.foundation.text.BasicText(text, style = tstyle(size, 400, Color(0xFFA1A1AA), 1.4f, TextAlign.Start, 0f, false, null, null)
        .copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
}

/** components/LiveDot.tsx */
@Composable
internal fun BatchLivePill() {
    val ping = rememberInfiniteTransition(label = "ping")
    val t by ping.animateFloat(0f, 1f, infiniteRepeatable(tween(1000)), label = "t")
    Row(Modifier.background(Color.White, CircleShape).border(1.dp, Color(0xFFFBCFE8), CircleShape).padding(8.dp, 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Box(Modifier.size(8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).graphicsLayer { scaleX = 1f + t; scaleY = 1f + t; alpha = 0.75f * (1f - t) }.background(P500, CircleShape))
            Box(Modifier.size(8.dp).background(P500, CircleShape))
        }
        T("مباشر", 10f, 700, Color(0xFFBE185D))
    }
}

/** pages/status.tsx */
@Composable
fun StatusScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val data by produceState<JSONObject?>(null) {
        while (true) { runCatching { JSONObject(Api.text("/api/status")) }.onSuccess { value = it }; delay(15_000) }
    }
    fun meta(s: String) = when (s) {
        "degraded" -> Triple("بطء أداء", "alert-triangle", Color(0xFFD97706))
        "outage" -> Triple("متوقف", "x-circle", P600)
        "maintenance" -> Triple("صيانة", "wrench", Color(0xFF2563EB))
        else -> Triple("يعمل", "check-circle-2", Color(0xFF16A34A))
    }
    val overall = data?.optString("overall") ?: "operational"
    val list = data?.optJSONArray("components")
    Page(onNavigate) {
        PageHeader("حالة الخدمة", "الوضع التشغيلي مباشر", onBack)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val (_, icon, color) = meta(overall)
            Row(White.padding(20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(color, CircleShape), contentAlignment = Alignment.Center) { Lucide(icon, 24.dp, Color.White) }
                Column {
                    T(when (overall) { "degraded" -> "بعض الخدمات تعاني من بطء"; "outage" -> "هناك انقطاع في إحدى الخدمات"; else -> "كل الأنظمة تعمل بشكل مثالي" }, 16f, 800, color)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { T("تحديث مباشر", 12f, 400, color); BatchLivePill() }
                }
            }
            Column(White.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Lucide("activity", 16.dp, P600); T("مكونات النظام", 14f, 700, P900) }
                if (list == null || list.length() == 0) T("جارِ التحميل...", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 24.dp), align = TextAlign.Center)
                else for (i in 0 until list.length()) {
                    val c = list.getJSONObject(i)
                    val (label, ic, col) = meta(c.optString("status"))
                    Row(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFCE7F3), RoundedCornerShape(16.dp)).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Lucide(ic, 20.dp, col)
                        Column(Modifier.weight(1f)) { T(c.optString("name"), 14f, 700, P900, maxLines = 1); T(c.optString("description"), 10f, 400, Muted, maxLines = 1) }
                        T(label, 10f, 700, col)
                    }
                }
            }
            T("يتم تحديث الحالة كل 15 ثانية تلقائياً", 10f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth(), align = TextAlign.Center)
        }
    }
}

/** pages/forgot-password.tsx */
@Composable
fun ForgotScreen(onNavigate: (String) -> Unit) {
    var id by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sent by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(Th.Page), contentAlignment = Alignment.Center) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AsyncImage(Api.BASE + "/icon-192.png", "Ovelin", Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)))
            T("نسيت كلمة المرور؟", 30f, 900, Color.White, Modifier.padding(top = 16.dp))
            T("أدخل بريدك وسنرسل لك رابط إعادة التعيين", 14f, 400, Th.OnSurfaceSoft, Modifier.padding(top = 4.dp, bottom = 32.dp))
            Column(White.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (sent) {
                    Lucide("check-circle-2", 56.dp, Color(0xFF22C55E))
                    T("تم الإرسال!", 20f, 900, P900)
                    T("إذا كان هذا البريد مسجّلاً لدينا، فستصلك رسالة برابط إعادة تعيين كلمة المرور", 14f, 400, P900, align = TextAlign.Center)
                    T("في حال لم يصلك البريد، يُرجى التوجه إلى مجلد الرسائل غير المرغوب فيها (Spam)، وستجده هناك.", 12f, 400, P500, align = TextAlign.Center)
                    T("الرابط صالح لمدة 30 دقيقة", 12f, 400, P500)
                    T("العودة لتسجيل الدخول", 14f, 700, P600, Modifier.clickable { onNavigate("/login") })
                } else {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Lucide("mail", 14.dp, P900); T("البريد الإلكتروني", 12f, 600, P900) }
                    BasicTextField(id, { id = it }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Left, 0f, false, null, null).copy(textDirection = TextDirection.Ltr),
                        decorationBox = { inner ->
                            Box(Modifier.border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp)).padding(16.dp, 12.dp)) {
                                if (id.isEmpty()) T("you@gmail.com", 14f, 400, Color(0xFF9CA3AF))
                                inner()
                            }
                        })
                    error?.let { T(it, 12f, 400, Color(0xFFDC2626)) }
                    T(if (loading) "جارٍ الإرسال..." else "تأكيد", 16f, 700, Color.White,
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cssGrad(GDir.R, P500, Color(0xFFE11D48))).clickable(enabled = !loading) {
                            val v = id.trim()
                            if (v.isEmpty()) error = "أدخل بريدك الإلكتروني" else {
                                error = null; loading = true
                                scope.launch {
                                    runCatching { Api.post("/api/auth/forgot-password", JSONObject().put("identifier", v)) }
                                        .onSuccess { (ok, msg) -> if (ok) sent = true else error = msg }
                                        .onFailure { error = "تعذر الاتصال بالخادم" }
                                    loading = false
                                }
                            }
                        }.padding(vertical = 14.dp), align = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { T("تذكّرت كلمة المرور؟", 12f, 400, Muted); T("تسجيل الدخول", 12f, 700, P600, Modifier.clickable { onNavigate("/login") }) }
                }
            }
        }
    }
}

/** pages/flash.tsx */
@Composable
fun FlashScreen(onNavigate: (String) -> Unit) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val sales by produceState(org.json.JSONArray()) {
        while (true) { value = runCatching { org.json.JSONArray(Api.text("/api/flash-sales/active")) }.getOrDefault(org.json.JSONArray()); delay(15_000) }
    }
    Page(onNavigate) {
        Row(Modifier.fillMaxWidth().padding(16.dp, 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T("⚡ العروض السريعة", 20f, 700, Color(0xFFBE185D)); T("رجوع", 14f, 400, P500, Modifier.clickable { onNavigate("/") })
        }
        if (sales.length() == 0) {
            T("🌸", 48f, 400, Color.Unspecified, Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 12.dp), align = TextAlign.Center)
            T("لا توجد عروض سريعة حالياً\nتابعنا للحصول على آخر العروض", 16f, 400, Muted, Modifier.fillMaxWidth(), align = TextAlign.Center)
        } else for (row in (0 until sales.length()).chunked(2)) Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp)) {
            for (i in row) {
                val s = sales.getJSONObject(i)
                val price = s.optString("price").toDoubleOrNull() ?: 0.0
                val off = s.optInt("discountPct")
                val img = if (s.isNull("imageUrl")) "" else s.optString("imageUrl").let { if (it.startsWith("/")) Api.BASE + it else it }
                val end = runCatching { java.time.Instant.parse(s.optString("endsAt")).toEpochMilli() }.getOrDefault(now)
                val left = ((end - now) / 1000).coerceAtLeast(0)
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { onNavigate("/product/${s.optInt("productId")}") }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFFFCE7F3)), contentAlignment = Alignment.Center) {
                        if (img.isEmpty()) T("🔥", 48f) else AsyncImage(img, s.optString("productName"), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        T("-$off%", 12f, 700, Color.White, Modifier.align(Alignment.TopStart).padding(8.dp).background(P500, CircleShape).padding(8.dp, 4.dp))
                    }
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        T(s.optString("productName"), 14f, 500, Color(0xFF1F2937), maxLines = 2)
                        T(usdMoney(price * (100 - off) / 100), 16f, 700, P600)
                        Struck(usdMoney(price), 12f)
                        T(String.format(java.util.Locale.US, "%02d:%02d:%02d", left / 3600, left % 3600 / 60, left % 60), 14f, 700, P600)
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** pages/category.tsx */
@Composable
fun CategoryScreen(slug: String, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val name by produceState("القسم") { runCatching { Api.categories() }.onSuccess { l -> l.firstOrNull { it.slug == slug }?.let { value = it.name } } }
    val products by produceState<List<Product>?>(null) { value = runCatching { Api.products(slug, "category") }.getOrDefault(emptyList()) }
    Page(onNavigate) {
        PageHeader(name, "", onBack)
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val list = products
            if (list == null) repeat(3) { Box(Modifier.fillMaxWidth().height(112.dp).background(Color(0x80FCE7F3), RoundedCornerShape(24.dp))) }
            else if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Lucide("tag", 32.dp, P500)
                T("لا توجد خدمات حالياً", 16f, 700, Color.White, Modifier.padding(top = 12.dp))
                T("جرّب قسماً آخر أو عُد لاحقاً", 12f, 400, Th.OnSurfaceMuted)
            } else for (p in list) Column(White.clip(RoundedCornerShape(24.dp)).clickable { onNavigate("/product/${p.id}") }) {
                Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, Color.White, Color.White, Color(0xFFFCE7F3))).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        CATS.firstOrNull { it.slug == slug }?.let { Lucide(it.icon, 28.dp, P600) }
                    }
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            T(p.name, 14f, 800, Color(0xFF500724), Modifier.weight(1f), lh = 1.375f, maxLines = 2)
                            if (p.badge.isNotEmpty()) T(p.badge, 9f, 700, Color.White, Modifier.padding(top = 2.dp).background(cssGrad(GDir.R, P500, Color(0xFFE11D48)), CircleShape).padding(8.dp, 2.dp))
                        }
                        T(p.description, 11f, 400, Color(0xB3BE185D), Modifier.padding(top = 4.dp), lh = 1.625f, maxLines = 2)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFFDF2F8)))
                Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    T(usdMoney(p.price), 20f, 900, P600, lh = 1f)
                    p.oldPrice?.let {
                        Struck(usdMoney(it), 11f)
                        T("خصم", 9f, 700, Color(0xFF15803D), Modifier.background(Color(0xFFDCFCE7), CircleShape).padding(6.dp, 2.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    T("★★★★★", 10f, 600, Color(0xFFFBBF24))
                    Row(Modifier.background(cssGrad(GDir.L, P600, Color(0xFFE11D48)), CircleShape).padding(12.dp, 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                        T("اطلب الآن", 11f, 700, Color.White); Lucide("arrow-left", 12.dp, Color.White)
                    }
                }
            }
        }
    }
}
