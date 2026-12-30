package com.ovelinmall.nativeapp

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

class Product(val id: Int, val name: String, val description: String, val price: Double, val oldPrice: Double?, val platform: String,
    val quantity: String, val delivery: String, val image: String, val badge: String, val rating: Double, val ratings: Int, val sales: Int)

val SUB_PLATFORMS: Map<String, String> = mapOf("netflix" to "netflix", "shahid-vip" to "shahid", "spotify" to "spotify", "youtube-premium" to "youtube", "chatgpt-plus" to "openai", "disney-plus" to "disney", "apple-music" to "apple_music", "telegram-premium" to "telegram", "canva-pro" to "canva", "amazon-prime" to "amazon", "microsoft-365" to "microsoft", "anghami" to "anghami", "osn-plus" to "osn", "playstation-plus" to "playstation", "xbox-game-pass" to "xbox", "discord-nitro" to "discord", "duolingo" to "duolingo", "crunchyroll" to "crunchyroll", "apple-tv" to "apple_tv", "google-ai" to "google_ai", "starzplay" to "starzplay", "claude" to "claude", "adobe-cc" to "adobe", "nordvpn" to "nordvpn", "tarteel-premium" to "tarteel", "itqan-pos" to "itqan", "scientific-papers" to "papers", "telegram-stars" to "tgstars", "freepik" to "freepik", "capcut-pro" to "capcut", "perplexity-pro" to "perplexity", "manus-pro" to "manus", "envato-elements" to "envato", "zoom-pro" to "zoom", "linkedin-premium" to "linkedin", "autodesk" to "autodesk", "notion" to "notion", "camscanner" to "camscanner", "ilovepdf" to "ilovepdf", "starlink-bills" to "starlink", "visa-payments" to "visa", "telegram-fee" to "tgfee", "canva-edu" to "canvaedu")

private class Brand(val color: Color, val dark: Color, val logo: String, val features: String)
private val BRANDS = mapOf(
    "netflix" to Brand(Color(0xFFE50914), Color(0xFF831010), "🎬", "أفلام ومسلسلات بلا حدود|دقة 4K Ultra HD|تشغيل على أجهزة متعددة|محتوى عربي وعالمي|تحميل للمشاهدة أوفلاين"),
    "spotify" to Brand(Color(0xFF1DB954), Color(0xFF158040), "🎵", "موسيقى بلا إعلانات|تشغيل أوفلاين|جودة صوت عالية|بودكاست وراديو|مشاركة مع العائلة"),
    "youtube" to Brand(Color(0xFFFF0000), Color(0xFF990000), "▶️", "بدون إعلانات تماماً|تحميل الفيديوهات|تشغيل في الخلفية|YouTube Music مجاناً|محتوى حصري"),
    "shahid" to Brand(Color(0xFF8B5CF6), Color(0xFF5B21B6), "📺", "مسلسلات خليجية ومصرية|أفلام عربية حصرية|دقة عالية HD|بث مباشر للمسابقات|محتوى للعائلة"),
    "anghami" to Brand(Color(0xFF6B48FF), Color(0xFF4B2FCC), "🎶", "ملايين أغنية عربية وأجنبية|بدون إعلانات|تشغيل أوفلاين|كلمات الأغاني|جودة صوت فائقة"),
    "canva" to Brand(Color(0xFF00C4CC), Color(0xFF0099A8), "🎨", "قوالب احترافية بلا حدود|أدوات الذكاء الاصطناعي|تعاون مع الفريق|تصاميم بدون علامة مائية|تخزين سحابي"),
    "chatgpt" to Brand(Color(0xFF10A37F), Color(0xFF0A6B54), "🤖", "GPT-4 بلا حدود|إنشاء صور AI|تحليل ملفات وبيانات|وصول لأحدث النماذج|استخدام API")
)
private val ALIASES = mapOf("openai" to "chatgpt", "chatgpt plus" to "chatgpt", "youtube premium" to "youtube", "spotify premium" to "spotify", "spotify family" to "spotify", "netflix premium" to "netflix", "نتفليكس" to "netflix", "سبوتيفاي" to "spotify", "يوتيوب" to "youtube", "شاهد" to "shahid", "انغامي" to "anghami", "كانفا" to "canva")
private val GENERIC = Brand(Color(0xFFEC4899), Color(0xFFE11D48), "📦", "خدمة مميزة|تسليم سريع|دعم فني 24/7|ضمان 100%|أفضل سعر")
private val PINK900 = Color(0xFF831843)
private val PINK_TEXT = Color(0xFFEC4899)

// products already loaded by the list, read by the detail page
internal val cache = HashMap<Int, Product>()

private fun sdg(v: Double) = String.format(java.util.Locale.US, "%,.2f", v)
private fun whole(v: Double) = String.format(java.util.Locale.US, "%.0f", v)

/** pages/game.tsx, isSubscription branch */
@Composable
fun SubPackagesScreen(platform: String, onNavigate: (String) -> Unit) {
    val products by produceState<List<Product>?>(null, platform) {
        value = runCatching { Api.products(platform) }.getOrDefault(emptyList()).onEach { cache[it.id] = it }
    }
    Box(Modifier.fillMaxSize().background(Th.Surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lucide("sparkles", 16.dp, Color(0xFFDB2777))
                T("اختر الباقة", 16f, 800, PINK900)
                Box(Modifier.weight(1f).height(1.dp).background(cssGrad(GDir.R, Color(0xFFFCA5A5), Color.Transparent)))
                T("اضغط للشراء", 10f, 700, PINK_TEXT)
            }
            val list = products
            if (list == null) repeat(4) { Box(Modifier.fillMaxWidth().height(88.dp).background(Color(0x99FCE7F3), RoundedCornerShape(16.dp))) }
            else if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("📦", 48f)
                T("لا توجد باقات متاحة حالياً", 18f, 700, Color(0xFFDB2777))
                T("تابعنا لإضافة باقات قريباً", 12f, 400, Color(0xB3DB2777))
            } else {
                fun off(p: Product) = p.oldPrice?.takeIf { it > p.price }?.let { (it - p.price) / it } ?: 0.0
                val best = list.maxOf { off(it) }
                for (p in list) {
                    val d = Math.round(off(p) * 100)
                    val isBest = d > 0 && off(p) >= best
                    val shape = RoundedCornerShape(16.dp)
                    Column(Modifier.fillMaxWidth().pressable(0.985f) { onNavigate("/product/${p.id}") }
                        .then(if (isBest) Modifier.cssShadow(4f, 20f, 0f, Color(0x38EC4899), 16f) else Modifier)
                        .background(Color.White, shape).border(2.dp, if (isBest) Color(0xFFF472B6) else Color(0xFFFCE7F3), shape).clip(shape)) {
                        if (d > 0 && !isBest) T("🔥 وفّر $d%", 9f, 900, Color.White, Modifier.fillMaxWidth().background(cssGrad(GDir.R, PINK_TEXT, Color(0xFFDB2777))).padding(vertical = 4.dp), align = TextAlign.Center)
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                T(p.name, 15f, 800, PINK900, lh = 1.25f)
                                if (p.quantity.isNotEmpty()) T(p.quantity, 11f, 600, Color(0xFFDB2777))
                                if (p.description.isNotEmpty()) T(p.description, 11f, 400, Th.OnSurfaceMuted, maxLines = 1)
                                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SubChip("⚡ تسليم فوري", Color(0xFFBE185D), Color(0xFFFBCFE8))
                                    SubChip("🔒 ضمان كامل", Color(0xFFBE123C), Color(0xFFFECDD3))
                                }
                            }
                            Box(Modifier.width(1.dp).height(56.dp).background(Color(0xFFFCE7F3)))
                            Column(Modifier.widthIn(min = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (p.oldPrice != null && p.oldPrice > p.price) Text10Strike("$" + whole(p.oldPrice))
                                T("$" + whole(p.price), 24f, 900, Color(0xFFBE185D), lh = 1f)
                                T("USD", 9f, 700, PINK_TEXT, Modifier.padding(bottom = 8.dp))
                                T("اشتراك", 11f, 700, Color.White, Modifier.background(cssGrad(GDir.BR, PINK_TEXT, Color(0xFFE11D48)), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().fancyCard(16f).padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)) {
                    for ((i, l) in listOf("shield-check" to "اشتراك آمن", "zap" to "تسليم فوري", "crown" to "أسعار حصرية"))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Lucide(i, 14.dp, PINK_TEXT); T(l, 11f, 400, Th.OnSurfaceMuted) }
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SubChip(text: String, color: Color, line: Color) {
    T(text, 10f, 700, color, Modifier.background(Color.White, CircleShape).border(1.dp, line, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp), maxLines = 1)
}

@Composable
private fun Text10Strike(text: String) {
    androidx.compose.foundation.text.BasicText(text, style = tstyle(10f, 400, Color(0xFFA1A1AA), 1f, TextAlign.Center, 0f, false, null, null)
        .copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
}

/** components/SubscriptionProductDetail.tsx, signed-out state */
@Composable
fun SubDetailScreen(id: Int, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val p = cache[id] ?: run { LaunchedEffect(id) { onBack() }; return }
    val key = p.platform.lowercase().let { ALIASES[it] ?: it }
    val brand = BRANDS[key] ?: BRANDS.entries.firstOrNull { p.name.lowercase().contains(it.key) }?.value ?: ALIASES.entries.firstOrNull { p.name.lowercase().contains(it.key) }?.let { BRANDS[it.value] } ?: GENERIC
    val grad = cssGrad(GDir.BR, brand.color, brand.dark)
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var wished by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Th.Surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 112.dp)) {
            Box(Modifier.fillMaxWidth().clipToBounds().background(grad).drawBehind {
                fun blob(c: Color, x: Float, y: Float, r: Float) = drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), Offset(x, y), r), r, Offset(x, y))
                blob(Color(0x26EF4444), size.width - 40.dp.toPx(), 40.dp.toPx(), 104.dp.toPx())
                blob(Color(0x33000000), 32.dp.toPx(), size.height - 32.dp.toPx(), 88.dp.toPx())
            }) {
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 42.dp, bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val pic = RoundedCornerShape(32.dp)
                    Box(Modifier.border(6.dp, Color(0x26FFFFFF), RoundedCornerShape(38.dp)).padding(6.dp).size(176.dp).cssShadow(0f, 60f, 10f, brand.color.copy(alpha = 0.33f), 32f).cssShadow(28f, 80f, -8f, Color(0xA6000000), 32f).clip(pic).background(brand.color.copy(alpha = 0.27f)).border(3.dp, Color(0x99FFFFFF), pic), contentAlignment = Alignment.Center) {
                        if (p.image.isNotEmpty()) AsyncImage(p.image, p.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else T(brand.logo, 96f, lh = 1f)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        T("بطاقات الاشتراكات", 10f, 700, Color.White, Modifier.background(Color(0x33FFFFFF), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp))
                        if (p.badge.isNotEmpty()) T(p.badge, 10f, 700, Color(0xFF713F12), Modifier.background(Color(0xFFFACC15), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp))
                    }
                    T(p.name, 30f, 900, Color.White, Modifier.padding(top = 8.dp), lh = 1.25f, align = TextAlign.Center)
                    if (p.ratings > 0) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row { for (i in 1..5) { val c = if (i <= Math.round(p.rating)) Color(0xFFFACC15) else Color(0xFFD1D5DB); Lucide("star", 14.dp, c, fill = c) } }
                        T(String.format(java.util.Locale.US, "%.1f", p.rating), 12f, 500, Color(0xCCFFFFFF))
                        T("(${p.ratings} تقييم)", 12f, 400, Color(0x99FFFFFF))
                    }
                    Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        T("$" + sdg(p.price), 48f, 900, Color.White, lh = 1f)
                        T("USD", 20f, 700, Color(0xCCFFFFFF))
                        p.oldPrice?.let {
                            androidx.compose.foundation.text.BasicText("$" + sdg(it), style = tstyle(16f, 400, Color(0x8CFFFFFF), 1.4f, TextAlign.Center, 0f, false, null, null)
                                .copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                        }
                    }
                    val save = p.oldPrice?.let { Math.round((it - p.price) / it * 100) } ?: 0L
                    if (save != 0L) Row(Modifier.padding(top = 6.dp).background(Color(0x33FFFFFF), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Lucide("sparkles", 12.dp, Color(0xFFFDE047)); T("وفّر $save%", 11f, 700, Color.White)
                    }
                    if (p.sales > 0) T("${p.sales}+ طلب مكتمل", 10f, 400, Color(0xB3FFFFFF), Modifier.padding(top = 10.dp))
                }
                Round("chevron-right", Modifier.align(AbsoluteAlignment.TopRight), onBack)
                Round("heart", Modifier.align(AbsoluteAlignment.TopLeft), { wished = !wished }, if (wished) Color.White else null)
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.offset(y = (-12).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((icon, label, v) in listOf(Triple("clock", "التسليم", p.delivery.ifEmpty { "فوري" }), Triple("zap", "المدة", p.quantity.ifEmpty { "شهر" }), Triple("shield-check", "ضمان", "100%")))
                        Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFCE7F3), RoundedCornerShape(16.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Lucide(icon, 20.dp, if (icon == "zap") Color(0xFFF43F5E) else PINK_TEXT); T(label, 10f, 400, Color(0xFF6B7280)); T(v, 12f, 700, PINK900)
                        }
                }
                if (p.description.isNotEmpty()) T(p.description, 14f, 400, PINK900, Modifier.fillMaxWidth().background(Color(0x99FFFFFF), RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFCE7F3), RoundedCornerShape(16.dp)).padding(16.dp), lh = 1.625f)
                Card {
                    Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Lucide("sparkles", 16.dp, PINK_TEXT); T("يشمل الاشتراك", 14f, 700, PINK900)
                    }
                    for (f in brand.features.split("|")) Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Lucide("check-circle-2", 16.dp, PINK_TEXT); T(f, 14f, 400, Color(0xFF374151))
                    }
                }
                Card {
                    T("بيانات التفعيل", 16f, 700, PINK900)
                    T("أدخل بريدك الإلكتروني أو رابط حسابك لتفعيل الاشتراك", 12f, 400, Color(0xFF6B7280), Modifier.padding(bottom = 12.dp))
                    T("البريد الإلكتروني / رابط الحساب", 12f, 600, Color(0xFF9D174D))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Entry(email, "example@gmail.com", 1, true) { email = it } }
                    T("ملاحظات (اختياري)", 12f, 600, Color(0xFF9D174D), Modifier.padding(top = 12.dp))
                    Entry(notes, "أي تفاصيل إضافية...", 2) { notes = it }
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth().background(Color(0xFFF0FDF4), RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Lucide("shield-check", 16.dp, Color(0xFF16A34A)); T("مضمون 100% — استرداد كامل في حال أي مشكلة", 11f, 500, Color(0xFF15803D))
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xE6FFFFFF)).drawBehind { drawRect(Color(0xFFFCE7F3), size = size.copy(height = 1.dp.toPx())) }.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)) {
            T("سجّل الدخول للطلب", 16f, 700, Color.White, Modifier.fillMaxWidth().pressable(0.95f) { onNavigate("/login") }.background(cssGrad(GDir.R, brand.color, brand.dark), RoundedCornerShape(16.dp)).padding(vertical = 16.dp), align = TextAlign.Center)
        }
    }
}

@Composable
private fun Round(icon: String, modifier: Modifier, onClick: () -> Unit, fill: Color? = null) {
    Box(modifier.padding(16.dp).pressable(0.9f, onClick).background(Color(0x33FFFFFF), CircleShape).padding(8.dp)) { Lucide(icon, 20.dp, Color.White, fill = fill) }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).border(1.dp, Color(0xFFFCE7F3), RoundedCornerShape(24.dp)).padding(16.dp), content = content)
}

@Composable
private fun Entry(value: String, hint: String, lines: Int, ltr: Boolean = false, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, Modifier.padding(top = 6.dp).fillMaxWidth(), minLines = lines, singleLine = lines == 1,
        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null).copy(textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content),
        decorationBox = { inner ->
            Box(Modifier.background(Color(0x66FFFFFF), RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF))
                inner()
            }
        })
}
