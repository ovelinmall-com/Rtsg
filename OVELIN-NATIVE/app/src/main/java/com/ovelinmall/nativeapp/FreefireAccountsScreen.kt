package com.ovelinmall.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

class FFAccount(val name: String, val price: Double, val status: String, val cover: String, val tags: List<Pair<String, String>>,
    val images: List<String>, val stats: Map<String, String>, val description: String, val features: List<String>,
    val id: String = "", val slot: Int = 0, val ownerId: Int = 0)

private val PINK500 = Color(0xFFEC4899)

/** pages/freefire-accounts.tsx: list and detail sheet */
@Composable
fun GameAccountsScreen(game: String, onNavigate: (String) -> Unit) {
    val gameName = FFMarket.gameName(game)
    val backRoute = if (game == "free-fire") "/freefire" else HUBS.entries.firstOrNull { it.value.href == "/game/$game" }?.key ?: "/"
    val serverAccounts by produceState<List<FFAccount>?>(null) {
        // the existing server list belongs to Free Fire only; other games start with the local market
        value = if (game == "free-fire") runCatching { Api.ffAccounts() }.getOrDefault(emptyList()) else emptyList()
    }
    // accounts uploaded by customers/admin (local store, see FFMarket) are listed with the server ones
    val market = FFMarket.listed(game).map { it.toFF() }
    val accounts = serverAccounts?.let { market + it }
    val featured = market.filter { it.slot == 1 }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var selected by remember { mutableStateOf<FFAccount?>(null) }
    Box(Modifier.fillMaxSize().background(cssGrad(GDir.B, Color(0xFFFEF7FA), Color.White, Color(0xFFFEF9FB)))) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item {
                Box(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, Th.Pink, PINK500, Color(0xFFFB7185)))) {
                    BoxWithConstraints(Modifier.matchParentSize().alpha(0.2f)) {
                        for (i in 0 until 12) Lucide("star", 12.dp, Color.White,
                            Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(maxWidth * ((i * 53) % 95 / 100f), maxHeight * ((i * 37) % 90 / 100f)), fill = Color.White)
                    }
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 40.dp)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            T("حسابات $gameName", 30f, 800, Color.White, lh = 1.2f)
                            T("حسابات Premium أصلية بأفضل الأسعار وتسليم فوري", 14f, 500, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 4.dp), align = TextAlign.Center)
                        }
                        Row(Modifier.clickable { onNavigate(backRoute) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.8f))
                            T("رجوع", 14f, 500, Color.White.copy(alpha = 0.8f))
                        }
                        Row(
                            Modifier.align(Alignment.TopEnd).pressable(0.95f) { onNavigate("/chats") }.background(Color.White.copy(alpha = 0.22f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Lucide("message-square", 14.dp, Color.White)
                            T("محادثاتي", 13f, 700, Color.White)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                    Lucide("star", 20.dp, Th.Pink, fill = Th.Pink)
                    Box(Modifier.background(cssGrad(GDir.R, Th.Pink, Color(0xFFF472B6)), CircleShape).padding(horizontal = 32.dp, vertical = 10.dp)) { T("تصفح الحسابات المتاحة", 14f, 700, Color.White) }
                    Lucide("star", 20.dp, Th.Pink, fill = Th.Pink)
                }
            }
            if (featured.isNotEmpty()) item { FeaturedSlot(featured) { selected = it } }
            val list = accounts
            if (list == null) items(8) { Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(380.dp).background(Color(0xFFE5E7EB), RoundedCornerShape(32.dp))) }
            else if (list.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).background(Color(0xFFFDF2F8), CircleShape), contentAlignment = Alignment.Center) { Lucide("star", 28.dp, Th.Pink) }
                    T("لا توجد حسابات متاحة حالياً", 16f, 400, Color(0xFF9CA3AF), Modifier.padding(top = 16.dp))
                }
            }
            else items(list) { AccountCard(it) { selected = it } }
        }
        Row(
            Modifier.align(AbsoluteAlignment.BottomLeft).padding(16.dp).pressable(0.95f) { onNavigate("/accounts/$game/upload") }
                .cssShadow(8f, 24f, -4f, Th.Pink.copy(alpha = 0.1f), 100f).background(Color.White, CircleShape).border(1.dp, Color(0xFFFCE7F3), CircleShape).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(32.dp).background(cssGrad(GDir.BR, Th.Pink, PINK500), CircleShape), contentAlignment = Alignment.Center) { Lucide("upload", 16.dp, Color.White) }
            T("رفع حساب", 14f, 700, Color(0xFF374151))
        }
        selected?.let { a ->
            DetailSheet(a, gameName, onBuy = {
                scope.launch {
                    val (err, tid) = FFMarket.buy(a.id)
                    if (err != null) Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
                    else if (tid != null) { selected = null; onNavigate("/chat/$tid") }
                }
            }) { selected = null }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountCard(a: FFAccount, onClick: () -> Unit) {
    val sold = a.status == "sold"
    val reserved = a.status == "reserved"
    val shape = RoundedCornerShape(32.dp)
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().alpha(if (sold) 0.5f else 1f)
            .then(if (sold) Modifier else Modifier.pressable(0.98f, onClick))
            .cssShadow(10f, 15f, -3f, Color(0x1A000000), 32f).background(Color.White, shape).border(1.dp, Color(0x80FCE7F3), shape)
    ) {
        Box(Modifier.padding(8.dp).background(cssGrad(GDir.BR, Th.Pink, PINK500, Color(0xFFFB7185)), RoundedCornerShape(24.dp)).padding(2.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(22.dp))) {
                AsyncImage(a.cover, a.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, Color(0x80000000), Color.Transparent, Color.Transparent)))
                val (label, color) = when (a.status) { "reserved" -> "محجوز" to Color(0xE6F59E0B); "sold" -> "مباع" to Color(0xE6374151); else -> "متوفر" to Color(0xE622C55E) }
                Box(Modifier.align(AbsoluteAlignment.TopRight).padding(12.dp).background(color, CircleShape).border(1.dp, Color(0x66FFFFFF), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) { T(label, 12f, 700, Color.White) }
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)) {
            T(a.name, 16f, 700, Color(0xFF111827), maxLines = 1)
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                T("$" + String.format(java.util.Locale.US, "%.2f", a.price), 24f, 800, Th.Pink)
                T("USD", 14f, 500, Color(0xFF9CA3AF))
            }
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((icon, label) in a.tags) Row(Modifier.background(Color(0xFFFDF2F8), CircleShape).border(1.dp, Color(0xFFFCE7F3), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Lucide(icon, 12.dp, Th.Pink); T(label, 11f, 600, Th.Pink)
                }
            }
            val bg = when { sold -> Modifier.background(Color(0xFFE5E7EB), CircleShape); reserved -> Modifier.background(Color(0xFFFEF3C7), CircleShape).border(1.dp, Color(0xFFFDE68A), CircleShape); else -> Modifier.background(cssGrad(GDir.R, Th.Pink, PINK500), CircleShape) }
            Box(Modifier.padding(top = 16.dp).fillMaxWidth().then(bg).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                T(if (sold) "غير متاح" else if (reserved) "محجوز" else "شراء الآن", 14f, 700, if (sold) Color(0xFF9CA3AF) else if (reserved) Color(0xFFB45309) else Color.White)
            }
        }
    }
}

@Composable
private fun DetailSheet(a: FFAccount, gameName: String, onBuy: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val uri = LocalUriHandler.current
    var index by remember { mutableStateOf(0) }
    val round = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onClose))
        Box(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.92f).clip(round).background(cssGrad(GDir.B, Color.White, Color(0xFFFEF9FB))).clickable(remember { MutableInteractionSource() }, null) {}) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.padding(12.dp).background(cssGrad(GDir.BR, Th.Pink, Color(0xFFEC4899), Color(0xFFFB7185)), RoundedCornerShape(29.dp)).padding(3.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(26.dp))) {
                        AsyncImage(a.images.getOrElse(index) { a.cover }, a.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, Color(0x99000000), Color.Transparent, Color.Transparent)))
                        val (label, color, dot) = when (a.status) {
                            "reserved" -> Triple("محجوز", Color(0xFFF59E0B), Color(0xFFFBBF24))
                            "sold" -> Triple("مباع", Color(0xFF374151), Color(0xFF6B7280))
                            else -> Triple("متوفر", Color(0xFF22C55E), Color(0xFF4ADE80))
                        }
                        Row(Modifier.align(AbsoluteAlignment.TopRight).padding(16.dp).background(color, CircleShape).border(1.dp, Color(0x4DFFFFFF), CircleShape).padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(8.dp).background(dot, CircleShape).border(2.dp, Color(0x99FFFFFF), CircleShape))
                            T(label, 12f, 700, Color.White)
                        }
                        val n = a.images.size
                        if (n > 1) {
                            Arrow("chevron-right", Modifier.align(AbsoluteAlignment.CenterRight)) { index = (index - 1 + n) % n }
                            Arrow("chevron-left", Modifier.align(AbsoluteAlignment.CenterLeft)) { index = (index + 1) % n }
                            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in 0 until n) Box(Modifier.size(if (i == index) 28.dp else 8.dp, 8.dp).background(if (i == index) Th.Pink else Color(0x99FFFFFF), CircleShape))
                            }
                        }
                    }
                }
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            T(a.name, 24f, 800, Color(0xFF111827), maxLines = 1)
                            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Lucide("sparkles", 14.dp, Th.Pink); T("حساب Premium موثّق", 12f, 600, Th.Pink)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            T("السعر", 11f, 500, Color(0xFF9CA3AF))
                            T(java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(a.price), 30f, 800, Th.Pink, lh = 1.25f)
                            T("USD", 12f, 700, Color(0xFF9CA3AF))
                        }
                    }
                    val stats = listOf(
                        StatDef("level", "trophy", "المستوى", Color(0xFFFBBF24), Color(0xFFF97316)),
                        StatDef("evo_weapons_count", "zap", "أسلحة Evo", Color(0xFF8B5CF6), Color(0xFF9333EA)),
                        StatDef("skins_count", "shirt", "السكنات", Color(0xFFEC4899), Color(0xFFF43F5E)),
                        StatDef("characters_count", "users", "الشخصيات", Color(0xFF06B6D4), Color(0xFF2563EB))
                    ).filter { it.key in a.stats }
                    if (stats.isNotEmpty()) {
                        Title("إحصائيات الحساب")
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (row in stats.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (s in row) Column(Modifier.weight(1f).cssShadow(4f, 6f, -1f, Color(0x1A000000), 16f).background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0x99FCE7F3), RoundedCornerShape(16.dp)).padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(44.dp).background(cssGrad(GDir.BR, s.from, s.to), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Lucide(s.icon, 20.dp, Color.White) }
                                    T(a.stats.getValue(s.key), 24f, 800, Color(0xFF111827), Modifier.padding(top = 8.dp))
                                    T(s.label, 11f, 600, Color(0xFF9CA3AF))
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    val meta = listOf(Triple("rank", "medal", "الرتبة"), Triple("server", "globe", "السيرفر")).filter { it.first in a.stats }
                    if (meta.isNotEmpty()) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for ((key, icon, label) in meta) Row(Modifier.weight(1f).border(1.dp, Color(0xFFFCE7F3), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(40.dp).background(Color(0xFFFDF2F8), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Lucide(icon, 20.dp, Th.Pink) }
                            Column { T(label, 10f, 500, Color(0xFF9CA3AF)); T(a.stats.getValue(key), 14f, 700, Color(0xFF1F2937), maxLines = 1) }
                        }
                        if (meta.size == 1) Spacer(Modifier.weight(1f))
                    }
                    if (a.description.isNotEmpty()) {
                        Title("وصف الحساب")
                        T(a.description, 14f, 400, Color(0xFF4B5563), Modifier.fillMaxWidth().border(1.dp, Color(0x99FCE7F3), RoundedCornerShape(16.dp)).padding(16.dp), lh = 1.625f)
                    }
                    if (a.features.isNotEmpty()) {
                        Title("المميزات")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (f in a.features) Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, Color(0xFFFDF2F8), Color.White), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(24.dp).background(cssGrad(GDir.BR, Th.Pink, Color(0xFFEC4899)), CircleShape), contentAlignment = Alignment.Center) { Lucide("check", 14.dp, Color.White) }
                                T(f, 14f, 500, Color(0xFF374151))
                            }
                        }
                    }
                    Row(Modifier.padding(top = 24.dp).fillMaxWidth().background(cssGrad(GDir.R, Color(0xFFFDF2F8), Color.White, Color(0xFFFDF2F8)), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
                        listOf("shield" to "تسليم آمن", "crown" to "ضمان الجودة", "sparkles" to "موثّق").forEachIndexed { i, (icon, label) ->
                            if (i > 0) Box(Modifier.size(1.dp, 16.dp).background(Color(0xFFE5E7EB)))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Lucide(icon, 16.dp, Th.Pink); T(label, 12f, 600, Color(0xFF6B7280)) }
                        }
                    }
                    val market = a.id.isNotEmpty()
                    if (market && a.status == "available") Row(Modifier.padding(top = 24.dp).fillMaxWidth().pressable(0.95f, onBuy)
                        .background(cssGrad(GDir.R, Th.Pink, Color(0xFFEC4899)), CircleShape).padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        Lucide("message-circle", 20.dp, Color.White); T("شراء الآن", 16f, 700, Color.White)
                    }
                    else if (!market) Row(Modifier.padding(top = 24.dp).fillMaxWidth().pressable(0.95f) {
                        val msg = "مرحباً، أريد شراء حساب $gameName: ${a.name} بسعر $" + String.format(java.util.Locale.US, "%.2f", a.price) + " USD"
                        uri.openUri("https://wa.me/1234567890?text=" + java.net.URLEncoder.encode(msg, "UTF-8").replace("+", "%20"))
                    }.background(cssGrad(GDir.R, Th.Pink, Color(0xFFEC4899)), CircleShape).padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        Lucide("message-circle", 20.dp, Color.White); T("التواصل مع الدعم لشراء الحساب", 16f, 700, Color.White)
                    }
                }
            }
            Box(Modifier.align(AbsoluteAlignment.TopLeft).padding(16.dp).pressable(0.9f, onClose).background(Color(0xE6FFFFFF), CircleShape).padding(10.dp)) { Lucide("x", 20.dp, Color(0xFF374151)) }
        }
    }
}

private class StatDef(val key: String, val icon: String, val label: String, val from: Color, val to: Color)

@Composable
private fun Title(text: String) {
    Row(Modifier.padding(top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(4.dp, 20.dp).background(cssGrad(GDir.B, Th.Pink, Color(0xFFF472B6)), CircleShape))
        T(text, 14f, 700, Color(0xFF1F2937))
    }
}

@Composable
private fun Arrow(icon: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.padding(horizontal = 12.dp).pressable(0.9f, onClick).background(Color(0xE6FFFFFF), CircleShape).padding(10.dp)) { Lucide(icon, 20.dp, Color(0xFF374151)) }
}


/** offer square #1: rotates its accounts every 2 seconds, sliding left to right */
@Composable
private fun FeaturedSlot(items: List<FFAccount>, onClick: (FFAccount) -> Unit) {
    var i by remember { mutableStateOf(0) }
    LaunchedEffect(items.size) {
        while (items.size > 1) { delay(2000); i = (i + 1) % items.size }
    }
    val cur = items[i.coerceIn(0, items.size - 1)]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Lucide("sparkles", 14.dp, Th.Pink); T("عروض مميزة", 14f, 800, Color(0xFF1F2937))
        }
        AnimatedContent(
            targetState = cur,
            transitionSpec = { slideInHorizontally(tween(450)) { -it } togetherWith slideOutHorizontally(tween(450)) { it } },
            label = "ffslot1"
        ) { a -> AccountCard(a) { onClick(a) } }
    }
}
