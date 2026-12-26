package com.ovelinmall.nativeapp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import java.util.Locale

/** pages/game.tsx, game branch: hero, features, packages, selection row */
class GamePage(val platform: String, val image: String, val heading: String, val tagline: String, val emoji: String, val currency: String, val amounts: List<Int>)

val GAMES: Map<String, GamePage> = mapOf(
    "pubg" to GamePage("PUBG Mobile", "games/pubg.jpg", "PUBG MOBILE", "اشحن UC الآن", "⚡", "UC", listOf(60, 325, 660, 1800, 3850, 8100)),
    "free-fire" to GamePage("Free Fire", "games/free-fire.webp", "FREE FIRE", "اشحن جواهرك الآن", "💎", "جوهرة", listOf(110, 210, 530, 1080, 2200)),
    "cod" to GamePage("Call of Duty", "games/cod.webp", "CALL OF DUTY", "اشحن CP الآن", "🎖️", "CP", listOf(80, 420, 880, 2400, 5000, 10800)),
    "clash-of-clans" to GamePage("Clash of Clans", "games/clash-of-clans.jpg", "CLASH OF CLANS", "اشحن جواهرك الآن", "💎", "Gems", listOf(500, 1200, 2500, 6500, 14000)),
    "clash-royale" to GamePage("Clash Royale", "games/clash-royale.jpg", "CLASH ROYALE", "اشحن جواهرك الآن", "💎", "Gems", listOf(80, 500, 1200, 2500, 6500, 14000)),
    "mobile-legends" to GamePage("Mobile Legends", "games/mobile-legends.webp", "MOBILE LEGENDS", "اشحن الدايموندز الآن", "💎", "Diamonds", listOf(11, 22, 56, 86, 112, 172, 257, 343, 429, 514, 706, 878, 963, 1412, 2196, 3688, 5532, 9288)),
    "genshin-impact" to GamePage("Genshin Impact", "games/genshin-impact.jpg", "GENSHIN IMPACT", "اشحن الـ GC الآن", "💎", "GC", listOf(60, 330, 1090, 2240, 3880, 8080)),
    "fc-mobile" to GamePage("EA FC Mobile", "games/fc-mobile.jpg", "EA FC MOBILE", "اشحن الـ FC الآن", "⚽", "FC", listOf(40, 100, 520, 1070, 2200, 5750, 12000)),
    "fortnite" to GamePage("Fortnite", "games/fortnite.webp", "FORTNITE", "اشترِ V-Bucks الآن", "💎", "V-Bucks", listOf(1000, 2800, 5000, 13500)),
    "valorant" to GamePage("Valorant", "games/valorant.webp", "VALORANT", "اشترِ VP الآن", "💎", "VP", listOf(475, 1000, 2050, 3650, 5350, 11000)),
    "brawl-stars" to GamePage("Brawl Stars", "games/brawl-stars.jpg", "BRAWL STARS", "اشحن جواهرك الآن", "💎", "Gems", listOf(30, 80, 170, 360, 950, 2000)),
    "honor-of-kings" to GamePage("Honor of Kings", "games/honor-of-kings.jpg", "HONOR OF KINGS", "اشحن الـ Tokens الآن", "💎", "TK", listOf(16, 80, 240, 400, 560, 800, 1200, 2400, 4000, 8000)),
    "stumble-guys" to GamePage("Stumble Guys", "games/stumble-guys.jpg", "STUMBLE GUYS", "اشحن جواهرك الآن", "💎", "Gems", listOf(250, 800, 1600, 5000, 12000)),
    "roblox" to GamePage("Roblox", "games/roblox.jpg", "ROBLOX", "اشحن الـ Robux الآن", "🪙", "Robux", listOf(80, 400, 800, 1700, 4500, 10000))
)

class CodePackage(val id: Int, val amount: Int, val price: Double, val available: Int = 0)

private fun num(v: Double) = java.text.NumberFormat.getNumberInstance(Locale.US).format(v)

@Composable
fun GameScreen(g: GamePage, onNavigate: (String) -> Unit) {
    // null = loading; refetched every 15s like the site
    val packages by produceState<List<CodePackage>?>(null, g.platform) {
        while (true) {
            runCatching { Api.codeProducts(g.platform) }.onSuccess { value = it }.onFailure { if (value == null) value = emptyList() }
            kotlinx.coroutines.delay(15_000)
        }
    }
    val codes by produceState(emptyList<CodePackage>(), g.platform) {
        while (true) {
            runCatching { Api.codeProducts(g.platform, "/api/code-products") }.onSuccess { value = it }
            kotlinx.coroutines.delay(15_000)
        }
    }
    var checkout by remember { mutableStateOf(false) }
    var codeOpen by remember { mutableStateOf(false) }
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp)) {
            Hero(g)
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 40.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((icon, label) in listOf("zap" to "تسليم فوري", "shield-check" to "ضمان كامل", "crown" to "أرخص الأسعار", "headphones" to "دعم 24/7")) {
                        Box(Modifier.background(cssGradDeg(135f, listOf(0f to Color(0x14DC2626), 1f to Color(0x0FBE185D))), CircleShape).border(1.5.dp, Color(0x59DC2626), CircleShape)) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Lucide(icon, 14.dp, Color(0xFFDC2626))
                                T(label, 12f, 700, Color(0xFF1F2937), maxLines = 1)
                            }
                            T("⌒", 8f, 900, Color(0xFFFCA5A5), Modifier.align(AbsoluteAlignment.CenterRight).absolutePadding(right = 10.dp))
                            T("⌒", 8f, 900, Color(0xFFFCA5A5), Modifier.align(AbsoluteAlignment.CenterLeft).absolutePadding(left = 10.dp))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f).height(1.dp).background(cssGrad(GDir.L, Color(0xFFFCA5A5), Color.Transparent)))
                    T("اختر باقتك", 14f, 700, Color(0xFF1F2937), Modifier.padding(horizontal = 8.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(cssGrad(GDir.R, Color(0xFFF9A8D4), Color.Transparent)))
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in g.amounts.chunked(5)) Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (amount in row) {
                            val p = packages?.find { it.amount == amount }
                            val cell = Modifier.weight(1f)
                            if (packages == null) Box(cell.aspectRatio(1f).background(Color(0xFFFEF2F2), RoundedCornerShape(16.dp)))
                            else PackageCell(g.emoji, amount, p, p != null && p.id == selected, cell.fillMaxHeight()) {
                                selected = if (selected == p?.id) null else p?.id
                            }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                val pick = packages?.find { it.id == selected }
                val code = pick?.let { s -> codes.find { it.amount == s.amount && it.available > 0 } }
                AnimatedVisibility(pick != null) {
                    if (pick != null) Row(
                        Modifier.padding(top = 16.dp).fillMaxWidth().border(1.dp, Color(0xFFFECACA), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        T("${g.emoji} ${pick.amount} ${g.currency}", 14f, 700, Color(0xFF1F2937))
                        T("$" + String.format(Locale.US, "%,.2f", pick.price) + " USD", 18f, 900, Color(0xFFDC2626))
                    }
                }
                HowTo(g)
                Checkout(g, pick, code, { if (it == "recharge") checkout = true else codeOpen = true }) { selected = null }
                if (checkout && pick != null) RechargeDialog(g, pick) { checkout = false }
                if (codeOpen && code != null) CodeDialog(g, code) { codeOpen = false }
            }
            Related(g, onNavigate)
        }
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun PackageCell(emoji: String, amount: Int, p: CodePackage?, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.alpha(if (p == null) 0.25f else 1f)
            .then(if (p != null) Modifier.pressable(0.92f, onClick) else Modifier)
            .then(if (on) Modifier.cssShadow(0f, 16f, 4f, Color(0x73DC2626), 16f) else Modifier)
            .background(if (on || p == null) Color(0xFFFEF2F2) else Color.White, shape)
            .border(2.dp, Color(0xFFDB2777), shape)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        T(emoji, 16f, lh = 1f)
        Spacer(Modifier.height(4.dp))
        T(num(amount.toDouble()), 12f, 900, if (on) Color(0xFFDC2626) else Color(0xFF1F2937), lh = 1f)
        if (p != null && p.price > 0) {
            Spacer(Modifier.height(4.dp))
            BasicText("$" + num(p.price + 100), style = tstyle(8f, 600, Color(0xFF9CA3AF), 1f, TextAlign.Center, 0f, false, null, null).copy(textDecoration = TextDecoration.LineThrough))
            T("$" + num(p.price), 9f, 700, Color(0xFFEF4444), lh = 1f)
        }
    }
}

private class Spark(val left: Float, val bottom: Float, val delay: Float, val dur: Float, val dx: Float, val size: Float)

private val SPARKS = listOf(Spark(0.06f, 0.08f, 0f, 4.2f, 5f, 3f), Spark(0.15f, 0.2f, 1.1f, 5.0f, -7f, 2f), Spark(0.26f, 0.05f, 0.5f, 3.8f, 9f, 4f), Spark(0.38f, 0.3f, 2.0f, 5.5f, -4f, 2f), Spark(0.5f, 0.12f, 0.3f, 4.6f, 6f, 3f), Spark(0.62f, 0.4f, 1.5f, 5.2f, -8f, 2f), Spark(0.73f, 0.07f, 0.8f, 4.0f, 5f, 4f), Spark(0.84f, 0.25f, 2.3f, 5.8f, -6f, 2f), Spark(0.91f, 0.1f, 0.6f, 4.4f, 7f, 3f), Spark(0.2f, 0.55f, 1.8f, 6.0f, -5f, 2f), Spark(0.44f, 0.6f, 0.9f, 5.4f, 4f, 2f), Spark(0.68f, 0.5f, 2.6f, 4.8f, -9f, 3f))

@Composable
private fun Hero(g: GamePage) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(0.dp))) {
        val w = maxWidth
        AsyncImage(assetUrl(g.image), g.platform, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        Box(Modifier.fillMaxSize().background(cssGradDeg(160f, listOf(0f to Color(0xD1BE185D), 0.4f to Color(0xBFE11D48), 1f to Color(0xE064001E)))))
        val time by produceState(0f) { while (true) withFrameMillis { value = it / 1000f } }
        SPARKS.forEachIndexed { i, s ->
            val t = (((time - s.delay) % s.dur) + s.dur) % s.dur / s.dur
            // ff-spark (even) rises 120px, ff-spark2 (odd) rises 90px
            val rise = if (i % 2 == 0) 120f else 90f
            val a = if (i % 2 == 0) (if (t < 0.18f) t / 0.18f else if (t < 0.7f) 1f - (t - 0.18f) / 0.52f * 0.5f else (1f - t) / 0.3f * 0.5f)
                    else (if (t < 0.25f) t / 0.25f * 0.9f else if (t < 0.75f) 0.9f - (t - 0.25f) / 0.5f * 0.7f else (1f - t) / 0.25f * 0.2f)
            val glow = if (i % 2 == 0) Color(0xCCFFDC78) else Color(0xB3FFB4B4)
            Box(
                Modifier.align(AbsoluteAlignment.BottomLeft)
                    .absoluteOffset(x = w * s.left + (s.dx * t).dp, y = -(300.dp * s.bottom) - (rise * t).dp)
                    .size(s.size.dp).alpha(a.coerceIn(0f, 1f))
                    .cssShadow(0f, s.size * 2, s.size, glow, s.size)
                    .background(listOf(Color(0xFFFFF9C4), Color(0xFFFFD6D6), Color.White)[i % 3], CircleShape)
            )
        }
        val card = RoundedCornerShape(16.dp)
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 32.dp).width(IntrinsicSize.Max)
                .background(Color.White.copy(alpha = 0.10f), card).border(1.dp, Color.White.copy(alpha = 0.22f), card)
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            T(g.heading, 36f, 900, Color.White, lh = 1f, align = TextAlign.Center, spacing = 0.1f,
                shadow = Shadow(Color(0xB3FF7800), Offset.Zero, 24f * LocalDensity.current.density))
            Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp).fillMaxWidth().height(1.dp).background(cssGrad(GDir.R, Color.Transparent, Color(0xCCFFA500), Color.Transparent)))
            T(g.tagline, 14f, 600, Color.White.copy(alpha = 0.85f), Modifier.padding(top = 8.dp), lh = 1.4286f, spacing = 0.025f)
        }
    }
}

@Composable
private fun HowTo(g: GamePage) {
    val shape = RoundedCornerShape(16.dp)
    val dot = cssGradDeg(135f, listOf(0f to Color(0xFFDB2777), 1f to Color(0xFFE11D48)))
    val name = if (g.platform == "Free Fire") "فري فاير" else g.platform
    val item = when (g.currency) { "UC" -> "الـ UC"; "CP" -> "الـ CP"; else -> "الجواهر" }
    val steps = listOf("اختر الباقة المناسبة", "أدخل اسمك وID حسابك في $name", "أكّد الطلب من محفظتك", "ستصلك $item خلال دقائق ✅")
    Column(Modifier.padding(top = 16.dp).fillMaxWidth().cssShadow(2f, 16f, 0f, Color(0x14DC2626), 16f).background(Color.White, shape).border(1.dp, Color(0xFFFEE2E2), shape).clip(shape)) {
        Row(Modifier.fillMaxWidth().background(cssGrad(GDir.R, Color(0xFFFEF2F2), Color(0xFFFFF5F5))).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(24.dp).background(dot, CircleShape), contentAlignment = Alignment.Center) { T("؟", 10f, 900, Color.White) }
            T("كيف تشحن؟", 14f, 700, Color(0xFF1F2937))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFFEE2E2)))
        steps.forEachIndexed { i, step ->
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(24.dp).background(dot, CircleShape), contentAlignment = Alignment.Center) { T("${i + 1}", 11f, 900, Color.White) }
                T(step, 12f, 400, Color(0xFF4B5563), Modifier.weight(1f), lh = 1.625f)
            }
            if (i < 3) Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(cssGrad(GDir.R, Color.Transparent, Color(0x1FDC2626), Color.Transparent)))
        }
    }
}

@Composable
private fun Checkout(g: GamePage, pick: CodePackage?, code: CodePackage?, onNavigate: (String) -> Unit, onCancel: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    fun money(v: Double) = "$" + String.format(Locale.US, "%,.2f", v)
    Column(Modifier.padding(top = 32.dp).fillMaxWidth().cssShadow(4f, 24f, 0f, Color(0x26DC2626), 16f).background(Color.White, shape).border(1.dp, Color(0xFFFECACA), shape).clip(shape)) {
        Row(
            Modifier.fillMaxWidth().background(cssGradDeg(135f, listOf(0f to Color(0xFFBE185D), 0.33f to Color(0xFFDB2777), 0.66f to Color(0xFFE11D48), 1f to Color(0xFF9F1239)))).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                T("الإجمالي", 10f, 600, Color.White.copy(alpha = 0.7f), spacing = 0.025f)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    T(money(pick?.price ?: 0.0), 24f, 900, Color.White, lh = 1f)
                    T("USD", 14f, 700, Color.White)
                }
            }
            Box(Modifier.width(1.dp).height(40.dp).alpha(0.3f).background(Color.White.copy(alpha = 0.5f)))
            Column(horizontalAlignment = Alignment.End) {
                T("رصيد محفظتك", 10f, 600, Color.White.copy(alpha = 0.7f), spacing = 0.025f)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Lucide("wallet", 16.dp, Color.White.copy(alpha = 0.9f))
                    T(money(0.0) + " USD", 16f, 900, Color.White)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val codeOnly = g.currency == "V-Bucks" || g.currency == "VP"
            val off = listOf(Color(0xFFF9A8C9), Color(0xFFFCA5A5))
            val dark = listOf(Color(0xFFBE185D), Color(0xFF9D174D))
            if (!codeOnly) ActionButton("send", "اشحن الآن", if (pick != null) listOf(Color(0xFFDB2777), Color(0xFFE11D48), Color(0xFFBE185D)) else off, Modifier.weight(1f), pick != null) { onNavigate("recharge") }
            if (codeOnly || code != null) ActionButton(
                "key-round", if (!codeOnly) "شراء كود مباشر" else if (code != null) "شراء الآن" else if (pick != null) "لا يوجد مخزون حاليًا" else "اختر فئة أولاً",
                if (code != null) dark else off, Modifier.weight(1f), code != null
            ) { onNavigate("code") }
            Box(
                Modifier.alpha(if (pick != null) 1f else 0.3f).then(if (pick != null) Modifier.pressable(1f, onCancel) else Modifier)
                    .border(2.dp, Color(0xFFDB2777), RoundedCornerShape(12.dp)).padding(horizontal = 20.dp, vertical = 14.dp)
            ) { T("إلغاء", 14f, 700, Color(0xFFDB2777)) }
        }
    }
}

@Composable
private fun ActionButton(icon: String, label: String, colors: List<Color>, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier.then(if (enabled) Modifier.pressable(0.98f, onClick) else Modifier)
            .background(cssGradDeg(135f, colors.mapIndexed { i, c -> i / (colors.size - 1f) to c }), RoundedCornerShape(12.dp))
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Lucide(icon, 16.dp, Color.White)
        T(label, 14f, 900, Color.White)
    }
}

private class Field(val key: Int, val label: String, val hint: String, val ltr: Boolean = true)

@Composable
private fun RechargeDialog(g: GamePage, pick: CodePackage, onClose: () -> Unit) {
    val density = LocalDensity.current
    // 0 = player name, 1 = player id, 2 = server
    val values = remember { mutableStateListOf("", "", "") }
    var error by remember { mutableStateOf<String?>(null) }
    val p = g.platform
    val name = if (p == "Free Fire") "فري فاير" else p
    val fields = when (p) {
        "Mobile Legends" -> listOf(Field(1, "Game ID *", "مثال: 123456789"), Field(2, "Server ID *", "مثال: 1234"), Field(0, "اسم اللاعب (اختياري للتأكيد)", "أدخل اسمك في اللعبة (اختياري)", false))
        "Genshin Impact" -> listOf(Field(1, "UID *", "رقم الحساب داخل اللعبة"), Field(2, "Server *", "اختر السيرفر"), Field(0, "Nickname (اختياري)", "اسم اللاعب (اختياري)", false))
        "Honor of Kings" -> listOf(Field(1, "Player UID أو Player ID *", "مثال: 123456789"), Field(2, "Server / Region (اختياري)", "مثال: Asia / MENA"), Field(0, "اسم اللاعب (اختياري)", "أدخل اسمك في اللعبة (اختياري)", false))
        "Roblox" -> listOf(Field(1, "Roblox Username *", "مثال: ovelin_player"))
        "Clash of Clans" -> listOf(Field(0, "اسم القرية (للتأكيد)", "أدخل اسم قريتك", false), Field(1, "Player Tag (#XXXX) *", "#XXXXXXXXX"))
        "Clash Royale" -> listOf(Field(0, "اسم اللاعب (للتأكيد)", "أدخل اسمك في اللعبة", false), Field(1, "Player Tag (#XXXX) *", "#XXXXXXXXX"))
        "EA FC Mobile" -> listOf(Field(0, "اسم اللاعب (اختياري للتأكيد)", "أدخل اسمك في اللعبة (اختياري)", false), Field(1, "User ID (UID) أو Player ID *", "مثال: 123456789"))
        "Brawl Stars" -> listOf(Field(0, "اسم اللاعب (اختياري)", "أدخل اسمك في اللعبة (اختياري)", false), Field(1, "Player Tag *", "مثال: #2ABCXYZ"))
        "Stumble Guys" -> listOf(Field(0, "اسم اللاعب (اختياري)", "أدخل اسمك في اللعبة (اختياري)", false), Field(1, "Stumble Guys ID *", "مثال: 123456789"))
        else -> listOf(Field(0, "اسم اللاعب", "أدخل اسمك في $name", false), Field(1, "الايدي (Player ID)", "مثال: 123456789"))
    }
    fun validate(): String? {
        val (n, id, server) = values.map { it.trim() }
        return when (p) {
            "Mobile Legends" -> if (id.isEmpty() || server.isEmpty()) "أدخل Game ID و Server ID أولاً" else null
            "Genshin Impact" -> if (id.isEmpty() || server.isEmpty()) "أدخل UID واختر السيرفر أولاً" else null
            "EA FC Mobile" -> if (id.isEmpty()) "أدخل User ID (UID) أو Player ID أولاً" else null
            "Brawl Stars" -> if (id.isEmpty()) "أدخل Player Tag أولاً" else null
            "Honor of Kings" -> if (id.isEmpty()) "أدخل Player UID أو Player ID أولاً" else null
            "Stumble Guys" -> if (id.isEmpty()) "أدخل Stumble Guys ID أولاً" else null
            "Roblox" -> if (id.isEmpty()) "أدخل Roblox Username أولاً" else null
            else -> if (n.isEmpty() || id.isEmpty()) when (p) {
                "Clash of Clans" -> "أدخل اسم القرية و Player Tag الخاص بحسابك أولاً"
                "Clash Royale" -> "أدخل اسم اللاعب و Player Tag الخاص بحسابك أولاً"
                else -> "أدخل اسم اللاعب وID حساب $name أولاً"
            } else null
        }
    }
    val price = "$" + String.format(Locale.US, "%.2f", pick.price) + " USD"
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.padding(16.dp).widthIn(max = 384.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                    T("${g.emoji} أدخل بيانات حسابك", 18f, 900, Color(0xFF1F2937))
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth().background(Color(0xFFFEF2F2), RoundedCornerShape(16.dp)).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        T("${pick.amount} ${g.currency}", 14f, 700, Color(0xFF374151))
                        T(price, 16f, 900, Color(0xFFDC2626))
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (f in fields) Column {
                            T(f.label, 12f, 700, Color(0xFF374151))
                            Spacer(Modifier.height(4.dp))
                            if (p == "Genshin Impact" && f.key == 2) ServerSelect(values[2]) { values[2] = it }
                            else Input(values[f.key], f.hint, f.ltr) { values[f.key] = it }
                        }
                    }
                    error?.let {
                        Box(Modifier.padding(top = 12.dp).fillMaxWidth().background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp)).padding(12.dp)) {
                            T(it, 12f, 700, Color(0xFFB91C1C))
                        }
                    }
                    Box(
                        Modifier.padding(top = 16.dp).fillMaxWidth()
                            // ordering needs the signed-in POST, which is not wired yet
                            .pressable(1f) { error = validate() ?: "الشراء لسه ما مربوط في التطبيق" }
                            .background(cssGradDeg(135f, listOf(0f to Color(0xFFDB2777), 0.5f to Color(0xFFE11D48), 1f to Color(0xFFBE185D))), RoundedCornerShape(12.dp))
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { T("شراء — $price", 14f, 900, Color.White) }
                }
                Box(Modifier.align(AbsoluteAlignment.TopRight).pressable(0.9f, onClose).padding(16.dp).alpha(0.7f)) { Lucide("x", 16.dp, Color(0xFF1F2937)) }
            }
        }
    }
}

@Composable
private fun Input(value: String, hint: String, ltr: Boolean, onChange: (String) -> Unit) {
    var focus by remember { mutableStateOf(false) }
    val style = tstyle(14f, 400, Color(0xFF1F2937), 1.4286f, TextAlign.Start, 0f, false, null, null)
    CompositionLocalProvider(LocalLayoutDirection provides if (ltr) LayoutDirection.Ltr else LayoutDirection.Rtl) {
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().onFocusChanged { focus = it.isFocused }, singleLine = true, textStyle = style,
            decorationBox = { inner ->
                Box(Modifier.border(1.dp, if (focus) Color(0xFFF472B6) else Color(0xFFE5E7EB), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (value.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF), lh = 1.4286f, maxLines = 1)
                    inner()
                }
            }
        )
    }
}

@Composable
private fun ServerSelect(value: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))) {
        Box(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 12.dp)) {
            T(value.ifEmpty { "اختر السيرفر" }, 14f, 400, Color(0xFF1F2937))
        }
        if (open) for (s in listOf("Asia", "Europe", "America", "TW / HK / MO")) {
            Box(Modifier.fillMaxWidth().clickable { onChange(s); open = false }.padding(horizontal = 16.dp, vertical = 8.dp)) { T(s, 14f, 400, Color(0xFF374151)) }
        }
    }
}

@Composable
private fun CodeDialog(g: GamePage, code: CodePackage, onClose: () -> Unit) {
    val density = LocalDensity.current
    var error by remember { mutableStateOf<String?>(null) }
    val name = if (g.platform == "Free Fire") "فري فاير" else g.platform
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.padding(16.dp).widthIn(max = 384.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))) {
                Column(Modifier.padding(24.dp)) {
                    T("شراء كود $name مباشر", 18f, 900, Color(0xFF1F2937))
                    Spacer(Modifier.height(20.dp))
                    error?.let { T(it, 12f, 700, Color(0xFFB91C1C), Modifier.padding(bottom = 12.dp)) }
                    Box(
                        Modifier.fillMaxWidth().pressable(1f) { error = "الشراء لسه ما مربوط في التطبيق" }
                            .background(cssGradDeg(135f, listOf(0f to Color(0xFFBE185D), 1f to Color(0xFF9D174D))), RoundedCornerShape(12.dp)).padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { T("شراء — $" + String.format(Locale.US, "%.2f", code.price) + " USD", 14f, 900, Color.White) }
                }
                Box(Modifier.align(AbsoluteAlignment.TopRight).pressable(0.9f, onClose).padding(16.dp).alpha(0.7f)) { Lucide("x", 16.dp, Color(0xFF1F2937)) }
            }
        }
    }
}

// slug, name, hint, image, href
private val RELATED = listOf(
    listOf("pubg", "PUBG Mobile", "شدات UC", "games/pubg.jpg", "/pubg"),
    listOf("free-fire", "Free Fire", "جواهر", "games/free-fire.webp", "/freefire"),
    listOf("cod", "Call of Duty", "CP Points", "games/cod.webp", "/cod"),
    listOf("clash-of-clans", "Clash of Clans", "جواهر", "games/clash-of-clans.jpg", "/coc"),
    listOf("clash-royale", "Clash Royale", "جواهر", "games/clash-royale.jpg", "/cr"),
    listOf("mobile-legends", "Mobile Legends", "Diamonds", "games/mobile-legends.webp", "/ml"),
    listOf("genshin-impact", "Genshin Impact", "Genesis Crystals", "games/genshin-impact.jpg", "/gi"),
    listOf("fc-mobile", "EA FC Mobile", "FC Points", "games/fc-mobile.jpg", "/fc"),
    listOf("fortnite", "Fortnite", "V-Bucks", "games/fortnite.webp", "/fn"),
    listOf("valorant", "Valorant", "VP", "games/valorant.webp", "/vl"),
    listOf("brawl-stars", "Brawl Stars", "Gems", "games/brawl-stars.jpg", "/bs"),
    listOf("honor-of-kings", "Honor of Kings", "Tokens", "games/honor-of-kings.jpg", "/hok"),
    listOf("stumble-guys", "Stumble Guys", "Gems", "games/stumble-guys.jpg", "/sg"),
    listOf("roblox", "Roblox", "Robux", "games/roblox.jpg", "/rb")
)

@Composable
private fun Related(g: GamePage, onNavigate: (String) -> Unit) {
    val items = RELATED.filter { GAMES[it[0]] !== g }
    val scroll = rememberScrollState()
    // marquee: advances continuously, wraps after one full group (list is drawn twice)
    LaunchedEffect(g.platform) {
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val half = (scroll.maxValue + 1) / 2
            if (half > 1 && !scroll.isScrollInProgress) scroll.scrollTo((scroll.value + ((now - last) / 30f).toInt().coerceAtLeast(1)) % half)
            last = now
        }
    }
    Column(Modifier.padding(top = 4.dp, bottom = 24.dp)) {
        Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            T("منتجات ذات صلة", 16f, 900, Color(0xFF1F2937))
            T("${items.size}", 11f, 700, Color(0xFFEC4899), Modifier.background(Color(0xFFFDF2F8), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (it in items + items) RelatedCard(it) { onNavigate(it[4]) }
            }
        }
    }
}

@Composable
private fun RelatedCard(r: List<String>, onClick: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val shape = RoundedCornerShape(20.dp)
        Column(Modifier.width(144.dp).pressable(0.95f, onClick).cssShadow(6f, 20f, -6f, Color(0x59BE185D), 20f).border(1.dp, Color(0x99FBCFE8), shape).clip(shape)) {
            Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
                AsyncImage(assetUrl(r[3]), r[1], Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, listOf(Color(0xCC000000), Color(0x0D000000), Color.Transparent))))
                T("OVELIN MALL", 7.5f, 900, Color.White.copy(alpha = 0.6f), Modifier.align(Alignment.TopEnd).padding(8.dp), spacing = 0.18f)
                Row(Modifier.align(Alignment.TopStart).padding(8.dp).background(Color(0x40FFFFFF), CircleShape).border(1.dp, Color(0x4DFFFFFF), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Lucide("zap", 10.dp, Color.White); T("تسليم فوري", 8.5f, 700, Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    T(r[1], 12.5f, 800, Color.White, lh = 1.25f, maxLines = 1)
                    T(r[2], 9.5f, 600, Color(0xD9FFFFFF), maxLines = 1)
                }
            }
            Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(5) { Lucide("star", 10.dp, Color(0xFFFBBF24), fill = Color(0xFFFBBF24)) } }
                    T("4.5 من 5", 8f, 500, Color(0xFF9CA3AF))
                }
                Box(Modifier.background(cssGrad(GDir.R, Th.Pink, Color(0xFFEC4899)), CircleShape).padding(6.dp)) { Lucide("chevron-left", 12.dp, Color.White) }
            }
        }
    }
}
