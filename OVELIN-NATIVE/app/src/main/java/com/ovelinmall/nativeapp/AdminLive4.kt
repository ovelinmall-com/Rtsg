package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
private fun Entry(value: String, hint: String, lines: Int = 1, onChange: (String) -> Unit) =
    BasicTextField(value, onChange, Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, Color(0xFFFBCFE8), R12).padding(10.dp), singleLine = lines == 1, minLines = lines,
        decorationBox = { f -> Box { if (value.isEmpty()) T(hint, 12f, 400, Muted); f() } })

@Composable
private fun Press(label: String, color: Color = Pink, enabled: Boolean = true, onClick: () -> Unit) =
    T(label, 12f, 700, if (enabled) color else Muted, Modifier.clickable(enabled = enabled, onClick = onClick).border(1.dp, color.copy(alpha = 0.4f), R12).padding(horizontal = 10.dp, vertical = 7.dp))

val SERVICE_SLUGS = listOf(
    "pubg" to "PUBG Mobile",
    "free-fire" to "Free Fire",
    "cod" to "Call of Duty",
    "clash-of-clans" to "Clash of Clans",
    "clash-royale" to "Clash Royale",
    "mobile-legends" to "Mobile Legends",
    "genshin-impact" to "Genshin Impact",
    "fc-mobile" to "EA FC Mobile",
    "roblox" to "Roblox",
    "fortnite" to "Fortnite",
    "valorant" to "Valorant",
    "brawl-stars" to "Brawl Stars",
    "honor-of-kings" to "Honor of Kings",
    "stumble-guys" to "Stumble Guys",
    "facebook" to "فيسبوك",
    "instagram" to "انستغرام",
    "snapchat" to "سناب شات",
    "twitter" to "تويتر / X",
    "tiktok" to "تيك توك",
    "netflix" to "Netflix",
    "shahid-vip" to "Shahid VIP",
    "spotify" to "Spotify",
    "youtube-premium" to "YouTube Premium",
    "chatgpt-plus" to "ChatGPT Plus",
    "disney-plus" to "Disney+",
    "apple-music" to "Apple Music",
    "telegram-premium" to "Telegram Premium",
    "canva-pro" to "Canva Pro",
    "amazon-prime" to "Amazon Prime",
    "microsoft-365" to "Microsoft 365",
    "anghami" to "Anghami",
    "osn-plus" to "OSN+",
    "playstation-plus" to "PlayStation Plus",
    "xbox-game-pass" to "Xbox Game Pass",
    "discord-nitro" to "Discord Nitro",
    "duolingo" to "Duolingo",
    "crunchyroll" to "Crunchyroll",
    "apple-tv" to "Apple TV",
    "google-ai" to "Gemini",
    "starzplay" to "STARZPLAY",
    "claude" to "Claude",
    "adobe-cc" to "Adobe Creative Cloud",
    "nordvpn" to "NordVPN",
    "tarteel-premium" to "Tarteel Premium",
    "itqan-pos" to "إتقان POS",
    "scientific-papers" to "الأوراق العلمية",
    "telegram-stars" to "نجوم Telegram",
    "freepik" to "Freepik",
    "capcut-pro" to "CapCut Pro",
    "perplexity-pro" to "Perplexity",
    "manus-pro" to "Manus",
    "envato-elements" to "Envato",
    "zoom-pro" to "Zoom",
    "linkedin-premium" to "LinkedIn Premium",
    "autodesk" to "Autodesk",
    "notion" to "Notion",
    "camscanner" to "CamScanner",
    "ilovepdf" to "iLovePDF",
    "starlink-bills" to "سداد Starlink",
    "visa-payments" to "الدفع عبر Visa",
    "telegram-fee" to "رسوم Telegram",
    "canva-edu" to "Canva Edu Pro"
)

@Composable
fun AdminMaintenanceLive() {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var reload by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reload) { runCatching { JSONObject(Session.get("/api/admin/service-maintenance")) }.onSuccess { state = it }.onFailure { message = "تعذر التحميل" } }
    T("صيانة الخدمات", 16f, 900, Ink)
    message?.let { T(it, 12f, 700, Red) }
    val s = state ?: return
    for ((slug, name) in SERVICE_SLUGS) {
        val off = s.optBoolean(slug)
        Row(Modifier.fillMaxWidth().background(if (off) Color(0xFFFEF2F2) else Color.White, R12).padding(10.dp)) {
            Column(Modifier.weight(1f)) {
                T(name, 13f, 700, Ink)
                T(if (off) "🔴 تحت الصيانة" else "🟢 تعمل", 10f, 400, Muted)
            }
            Press(if (confirm == slug) "تأكيد" else if (off) "تشغيل" else "إيقاف", if (off) Pink else Red, !busy) {
                if (confirm != slug) confirm = slug
                else {
                    busy = true; confirm = null
                    scope.launch { message = Session.send("/api/admin/service-maintenance/$slug", JSONObject().put("maintenance", !off)); busy = false; reload++ }
                }
            }
        }
    }
}

/** Delete with confirmation; returns null on success. */
private suspend fun remove(path: String): String? = runCatching { Session.delete(path) }.fold({ null }, { "تعذر الحذف" })

@Composable
fun Creator(title: String, fields: List<Pair<String, String>>, path: String, numbers: Set<String>, required: Set<String>, extra: (JSONObject) -> Unit = {}, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val values = remember { mutableStateMapOf<String, String>() }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    T(title, 14f, 800, Ink)
    for ((key, hint) in fields) Entry(values[key] ?: "", hint) { values[key] = it }
    val ok = required.all { !values[it].isNullOrBlank() } && numbers.all { values[it].isNullOrBlank() || values[it]!!.trim().toDoubleOrNull() != null }
    Press("إضافة", enabled = !busy && ok) {
        busy = true
        val body = JSONObject()
        for ((k, v) in values) if (v.isNotBlank()) body.put(k, if (k in numbers) v.trim().toDouble().let { if (k in Sdg.MONEY_KEYS) Sdg.toUsd(it) else it }.let { if (it % 1 == 0.0) it.toLong() else it } else v.trim())
        extra(body)
        scope.launch {
            message = Session.send(path, body)
            busy = false
            if (message == null) { values.clear(); message = "تمت الإضافة"; onDone() }
        }
    }
    message?.let { T(it, 12f, 700, Ink) }
}

@Composable
fun AdminFaqLive() {
    var version by remember { mutableStateOf(0) }
    Creator("سؤال جديد", listOf("question" to "السؤال", "answer" to "الجواب", "category" to "الفئة", "sortOrder" to "ترتيب"),
        "/api/admin/faq", setOf("sortOrder"), setOf("question", "answer")) { version++ }
    key(version) {
        LiveList("الأسئلة الشائعة", "/api/admin/faq", listOf("question", "answer")) { q, act, busy ->
            var confirm by remember { mutableStateOf(false) }
            T(q.optString("question"), 13f, 800, Ink)
            T(q.optString("answer"), 11f, 400, Muted)
            EditFields(q, "/api/admin/faq/" + q.getInt("id"), listOf("question" to "السؤال", "answer" to "الجواب", "category" to "الفئة", "sortOrder" to "ترتيب"))
            Press(if (confirm) "تأكيد الحذف" else "حذف", Red, !busy) { if (!confirm) confirm = true else act { remove("/api/admin/faq/" + q.getInt("id")) } }
        }
    }
}

@Composable
fun AdminFlashLive() {
    var version by remember { mutableStateOf(0) }
    Creator("⚡ عرض سريع جديد", listOf("productId" to "رقم المنتج", "discountPct" to "الخصم %", "durationMinutes" to "المدة (د)"),
        "/api/admin/flash-sales", setOf("productId", "discountPct", "durationMinutes"), setOf("productId", "discountPct", "durationMinutes")) { version++ }
    key(version) {
        LiveList("العروض", "/api/admin/flash-sales", listOf("productName", "productId")) { f, act, busy ->
            T(f.optString("productName", "#" + f.optString("productId")), 13f, 800, Ink)
            T("خصم " + f.optString("discountPct") + "% • ينتهي " + f.optString("endsAt").take(16).replace('T', ' ') + " (UTC)", 11f, 400, Muted)
            if (f.optBoolean("active", true)) Press("إيقاف", Red, !busy) { act { remove("/api/admin/flash-sales/" + f.getInt("id")) } }
        }
    }
    T("أرقام المنتجات ظاهرة أدناه:", 12f, 700, Ink)
    LiveList("المنتجات", "/api/admin/products", listOf("name", "platform")) { p, _, _ -> T("#" + p.getInt("id") + " • " + p.optString("name"), 12f, 400, Ink) }
}

@Composable
fun AdminSpinLive() {
    var version by remember { mutableStateOf(0) }
    Creator("🎡 جائزة جديدة", listOf("label" to "اسم الجائزة", "type" to "النوع: balance / cashback / points / coupon / empty", "value" to "القيمة", "weight" to "الوزن", "couponCode" to "كود الكوبون"),
        "/api/admin/spin/prizes", setOf("weight"), setOf("label", "type")) { version++ }
    key(version) {
        LiveList("الجوائز", "/api/admin/spin/prizes", listOf("label", "type")) { p, act, busy ->
            var confirm by remember { mutableStateOf(false) }
            T(p.optString("label"), 13f, 800, Ink)
            T(p.optString("type") + " • قيمة " + p.optString("value") + " • وزن " + p.optString("weight"), 11f, 400, Muted)
            EditFields(p, "/api/admin/spin/prizes/" + p.getInt("id"), listOf("label" to "اسم الجائزة", "value" to "القيمة", "weight" to "الوزن"), put = true)
            Press(if (confirm) "تأكيد الحذف" else "حذف", Red, !busy) { if (!confirm) confirm = true else act { remove("/api/admin/spin/prizes/" + p.getInt("id")) } }
        }
    }
}

/** White scrolling page with a back link, for the standalone admin pages. */
@Composable
fun AdminPage(onNavigate: (String) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("‹ لوحة الأدمن", 13f, 700, Pink, Modifier.clickable { onNavigate("/admin") })
        content()
    }
}

@Composable
fun AdminAddProduct() {
    var version by remember { mutableStateOf(0) }
    Creator("➕ إضافة منتج جديد", listOf("category" to "الفئة: social_followers / game_cards / app_subscriptions ...", "platform" to "مثال: instagram أو pubg",
        "name" to "اسم المنتج", "description" to "الوصف", "price" to "السعر (ج.س)", "oldPrice" to "السعر القديم", "quantity" to "الكمية", "deliveryTime" to "مدة التسليم", "badge" to "شارة تظهر على الكرت"),
        "/api/admin/products", emptySet(), setOf("category", "platform", "name", "description", "price")) { version++ }
    if (version > 0) T("أضيف المنتج — اضغط تحديث في القائمة", 12f, 700, Ink)
}
