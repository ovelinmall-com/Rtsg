package com.ovelinmall.nativeapp

import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private val CX_BG = Color(0xFFFFF8FB)
private val CX_WHITE = Color.White
private val CX_PINK = Color(0xFFEC4899)
private val CX_PINK_DARK = Color(0xFFBE185D)
private val CX_ROSE = Color(0xFFE11D48)
private val CX_INK = Color(0xFF3D1830)
private val CX_MUTED = Color(0xFF8D7887)
private val CX_LINE = Color(0xFFF5CFE0)
private val CX_GREEN = Color(0xFF059669)

private fun JSONArray.cxObjects(): List<JSONObject> = buildList {
    for (i in 0 until length()) optJSONObject(i)?.let(::add)
}
private fun JSONObject.cxString(key: String, fallback: String = ""): String = optString(key).takeIf { it != "null" && it.isNotBlank() } ?: fallback
private fun JSONObject.cxNum(key: String, fallback: Double = 0.0): Double = when (val v = opt(key)) {
    is Number -> v.toDouble()
    else -> v?.toString()?.toDoubleOrNull() ?: fallback
}
private fun JSONArray?.cxStrings(): List<String> = if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

@Composable
private fun CxText(value: String, size: Float = 13f, weight: Int = 500, color: Color = CX_INK, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Unspecified, maxLines: Int = Int.MAX_VALUE) {
    T(value, size, weight, color, modifier, align = align, maxLines = maxLines)
}

@Composable
private fun CxButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(15.dp)).background(if (enabled) Brush.horizontalGradient(listOf(CX_PINK, CX_ROSE)) else Brush.horizontalGradient(listOf(Color.LightGray, Color.Gray))).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 15.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        CxText(label, 12f, 900, Color.White)
    }
}

@Composable
private fun CxCard(modifier: Modifier = Modifier, background: Brush = SolidColor(CX_WHITE), content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(background).border(1.dp, CX_LINE, RoundedCornerShape(23.dp)).padding(15.dp), content = content)
}

@Composable
private fun CxInput(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, singleLine: Boolean = true) {
    BasicTextField(value, onValueChange, modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF5F9)).border(1.dp, CX_LINE, RoundedCornerShape(14.dp)).padding(horizontal = 13.dp, vertical = 12.dp), singleLine = singleLine, textStyle = androidx.compose.ui.text.TextStyle(color = CX_INK, fontSize = 13.sp), decorationBox = { inner -> Box { if (value.isBlank()) CxText(hint, 11f, 400, CX_MUTED); inner() } })
}

@Composable
private fun CxFrame(route: String, title: String, subtitle: String = "", onNavigate: (String) -> Unit, back: String = "/", content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(CX_BG)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 90.dp)) {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(CX_PINK_DARK, CX_PINK, CX_ROSE))).padding(horizontal = 18.dp, vertical = 22.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    CxText("‹ رجوع", 12f, 800, Color.White, Modifier.clip(RoundedCornerShape(12.dp)).clickable { onNavigate(back) }.padding(8.dp))
                    CxText("OVELIN MALL", 10f, 900, Color.White.copy(alpha = .8f))
                }
                Spacer(Modifier.height(10.dp))
                CxText(title, 22f, 900, Color.White)
                if (subtitle.isNotBlank()) CxText(subtitle, 11f, 500, Color.White.copy(alpha = .88f))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
        BottomNav(route, onNavigate, Modifier.align(Alignment.BottomCenter))
    }
}

private data class HubTile(val href: String, val badge: String, val title: String, val subtitle: String)
private data class HubSpec(val route: String, val title: String, val image: String, val hero: String, val cardTint: Color, val tiles: List<HubTile>)

private val gameHubSpecs = listOf(
    HubSpec("/freefire", "FREE FIRE", "games/free-fire.webp", "اختر ما تريد", Color(0xFF7C2D12), listOf(HubTile("/game/free-fire", "شحن فوري", "جواهر Free Fire", "شحن مباشر على حسابك"), HubTile("/freefire-accounts", "حسابات", "حسابات Free Fire", "Premium أصلية"))),
    HubSpec("/pubg", "PUBG MOBILE", "games/pubg.jpg", "اختر ما تريد", Color(0xFF7C2D12), listOf(HubTile("/game/pubg", "شحن UC", "شحن PUBG Mobile", "شحن مباشر على حسابك"))),
    HubSpec("/cod", "CALL OF DUTY", "games/cod.webp", "اختر ما تريد", Color(0xFF27272A), listOf(HubTile("/game/cod", "CP Points", "CP Call of Duty", "شحن مباشر على حسابك"))),
    HubSpec("/coc", "CLASH OF CLANS", "games/clash-of-clans.jpg", "اختر ما تريد", Color(0xFF92400E), listOf(HubTile("/game/clash-of-clans", "جواهر", "جواهر Clash of Clans", "شحن مباشر على حسابك"))),
    HubSpec("/cr", "CLASH ROYALE", "games/clash-royale.jpg", "اختر ما تريد", Color(0xFF1D4ED8), listOf(HubTile("/game/clash-royale", "جواهر", "جواهر Clash Royale", "شحن مباشر على حسابك"))),
    HubSpec("/ml", "MOBILE LEGENDS", "games/mobile-legends.webp", "اختر ما تريد", Color(0xFF1E40AF), listOf(HubTile("/game/mobile-legends", "Diamonds", "Diamonds Mobile Legends", "شحن مباشر على حسابك"))),
    HubSpec("/fc", "EA FC MOBILE", "games/fc-mobile.jpg", "اختر ما تريد", Color(0xFF166534), listOf(HubTile("/game/fc-mobile", "FC Points", "FC Points EA FC Mobile", "شحن مباشر على حسابك"))),
    HubSpec("/fn", "FORTNITE", "games/fortnite.webp", "اختر ما تريد", Color(0xFF4338CA), listOf(HubTile("/game/fortnite", "أكواد", "V-Bucks Fortnite", "كود مباشر فوري"))),
    HubSpec("/vl", "VALORANT", "games/valorant.webp", "اختر ما تريد", Color(0xFF991B1B), listOf(HubTile("/game/valorant", "أكواد", "VP Valorant", "كود مباشر فوري"))),
    HubSpec("/bs", "BRAWL STARS", "games/brawl-stars.jpg", "اختر ما تريد", Color(0xFF9D174D), listOf(HubTile("/game/brawl-stars", "جواهر", "جواهر Brawl Stars", "شحن مباشر على حسابك"))),
    HubSpec("/hok", "HONOR OF KINGS", "games/honor-of-kings.jpg", "اختر ما تريد", Color(0xFF0369A1), listOf(HubTile("/game/honor-of-kings", "Tokens", "Tokens Honor of Kings", "شحن مباشر على حسابك"))),
    HubSpec("/sg", "STUMBLE GUYS", "games/stumble-guys.jpg", "اختر ما تريد", Color(0xFF6D28D9), listOf(HubTile("/game/stumble-guys", "جواهر", "جواهر Stumble Guys", "شحن مباشر على حسابك"))),
    HubSpec("/rb", "ROBLOX", "games/roblox.jpg", "اختر ما تريد", Color(0xFFBE123C), listOf(HubTile("/game/roblox", "Robux", "Robux Roblox", "شحن مباشر على حسابك"))),
    HubSpec("/gi", "GENSHIN IMPACT", "games/genshin-impact.jpg", "اختر ما تريد", Color(0xFF0369A1), listOf(HubTile("/game/genshin-impact", "GC", "Genesis Crystals", "شحن مباشر على حسابك")))
)

@Composable
fun NativeGameHubScreen(route: String, onNavigate: (String) -> Unit) {
    val spec = gameHubSpecs.firstOrNull { it.route == route } ?: gameHubSpecs.first()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF4A0824), Color(0xFF210719), Color.Black)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
            Box(Modifier.fillMaxWidth().height(278.dp)) {
                AsyncImage(
                    model = "file:///android_asset/${spec.image}",
                    contentDescription = spec.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC4A0824), Color(0xCC4A0824), Color(0xFF4A0824)))))
                Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 27.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        CxText("➜ رجوع", 12f, 700, Color.White.copy(alpha = .8f), Modifier.clickable { onNavigate("/") }.padding(5.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    AsyncImage(
                        model = "file:///android_asset/${spec.image}",
                        contentDescription = spec.title,
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(18.dp)).border(2.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(12.dp))
                    CxText(spec.title, 29f, 900, Color.White, align = TextAlign.Center)
                    CxText("اختر ما تريد", 12f, 700, Color.White.copy(alpha = .72f))
                    Spacer(Modifier.weight(1f))
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).offset(y = (-7).dp)) {
                spec.tiles.chunked(2).forEach { rowTiles ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowTiles.forEach { tile ->
                            Column(
                                Modifier.weight(1f).padding(bottom = 12.dp).clip(RoundedCornerShape(25.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0x66F9A8D4), RoundedCornerShape(25.dp))
                                    .clickable { onNavigate(tile.href) }
                            ) {
                                Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
                                    AsyncImage(
                                        model = "file:///android_asset/${spec.image}",
                                        contentDescription = tile.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter
                                    )
                                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = .82f)))))
                                    CxText("OVELIN MALL", 7.5f, 900, Color.White.copy(alpha = .7f), Modifier.align(Alignment.TopStart).padding(8.dp))
                                    CxText("✦ ${tile.badge}", 8f, 850, Color.White, Modifier.align(Alignment.TopEnd).padding(7.dp).clip(CircleShape).background(Color.White.copy(alpha = .24f)).border(1.dp, Color.White.copy(alpha = .25f), CircleShape).padding(horizontal = 8.dp, vertical = 5.dp), maxLines = 1)
                                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 9.dp, vertical = 10.dp)) {
                                        CxText(tile.title, 13f, 900, Color.White, maxLines = 2)
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            CxText(tile.subtitle, 8.5f, 650, Color.White.copy(alpha = .88f), Modifier.weight(1f), maxLines = 2)
                                            CxText("‹", 17f, 900, Color.White, Modifier.padding(start = 3.dp))
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        CxText("★★★★★", 10f, 900, Color(0xFFF59E0B))
                                        CxText("4.9 من 5", 8f, 500, Color.Gray)
                                    }
                                    Box(Modifier.size(24.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(CX_PINK, CX_ROSE))), contentAlignment = Alignment.Center) {
                                        CxText("‹", 16f, 900, Color.White)
                                    }
                                }
                            }
                        }
                        repeat(2 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun NativePostsScreen(onNavigate: (String) -> Unit) {
    var posts by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    var selected by remember { mutableStateOf<JSONObject?>(null) }
    var comments by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var reactions by remember { mutableStateOf(JSONObject()) }
    var commentText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun loadPosts() {
        loading = true
        try { posts = Api.getArray("/api/posts").cxObjects(); error = "" }
        catch (e: Throwable) { error = e.message ?: "تعذر تحميل المنشورات" }
        finally { loading = false }
    }
    LaunchedEffect(Unit) { loadPosts() }
    LaunchedEffect(selected?.optInt("id")) {
        val p = selected ?: return@LaunchedEffect
        val id = p.optInt("id")
        try { reactions = Api.getJson("/api/posts/$id/reactions") } catch (_: Throwable) { reactions = JSONObject() }
        try { comments = Api.getArray("/api/posts/$id/comments").cxObjects() } catch (_: Throwable) { comments = emptyList() }
    }
    CxFrame("/posts", "المنشورات", "أخبار وتحديثات OVELIN MALL", onNavigate) {
        if (selected == null) {
            CxInput(search, { search = it }, "ابحث في المنشورات...")
            val categories = listOf("الكل") + posts.map { it.cxString("category", "عام") }.distinct()
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { c -> CxText(c, 10f, 800, if (category == c) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (category == c) CX_PINK else Color.White).clickable { category = c }.padding(horizontal = 13.dp, vertical = 8.dp)) }
            }
            if (loading) CxText("جاري تحميل المنشورات…", 12f, 700, CX_MUTED)
            if (error.isNotBlank()) CxText(error, 11f, 600, CX_ROSE)
            val filtered = posts.filter { p -> (category == "الكل" || p.cxString("category") == category) && (search.isBlank() || listOf("title", "summary").any { p.cxString(it).contains(search, true) } || p.optJSONArray("tags").cxStrings().any { it.contains(search, true) }) }
            if (!loading && filtered.isEmpty()) CxCard { CxText("لا توجد منشورات", 14f, 900); CxText(if (search.isBlank()) "لم يُنشر أي منشور بعد" else "لا نتائج لبحثك، جرّب كلمة أخرى", 11f, 500, CX_MUTED) }
            filtered.forEach { p ->
                CxCard(Modifier.clickable { selected = p }) {
                    if (p.optBoolean("pinned")) CxText("📌 مثبّت", 9f, 900, CX_PINK_DARK)
                    CxText(p.cxString("title"), 15f, 900)
                    CxText(p.cxString("summary"), 11f, 500, CX_MUTED, maxLines = 3)
                    val img = p.cxString("imageUrl")
                    if (img.isNotBlank()) AsyncImage(model = img, contentDescription = null, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        CxText("#${p.cxString("category", "عام")}", 9f, 800, CX_PINK_DARK)
                        CxText("${p.optInt("views")} مشاهدة", 9f, 500, CX_MUTED)
                    }
                }
            }
        } else {
            val p = selected!!
            CxText("‹ العودة للمنشورات", 12f, 900, CX_PINK_DARK, Modifier.clickable { selected = null })
            CxCard {
                CxText(p.cxString("title"), 18f, 900)
                CxText("${p.cxString("category")} • ${p.optInt("views")} مشاهدة", 10f, 600, CX_MUTED)
                val image = p.cxString("imageUrl")
                if (image.isNotBlank()) AsyncImage(model = image, contentDescription = null, modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(17.dp)))
                CxText(p.cxString("body", p.cxString("summary")), 12f, 500, CX_INK)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CxButton("♥ ${reactions.optInt("likesCount")}", onClick = { scope.launch { runCatching { Api.postJson("/api/posts/${p.optInt("id")}/like", JSONObject()); reactions = Api.getJson("/api/posts/${p.optInt("id")}/reactions") } } })
                    CxText("${reactions.optInt("commentsCount")} تعليق", 10f, 700, CX_MUTED)
                }
            }
            CxCard {
                CxText("التعليقات", 14f, 900)
                comments.forEach { c ->
                    CxText(c.cxString("username", "مستخدم"), 10f, 900, CX_PINK_DARK)
                    CxText(c.cxString("body"), 11f, 500)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CxText("♥ ${c.optInt("likesCount")}", 10f, 700, CX_PINK, Modifier.clickable { scope.launch { runCatching { Api.postJson("/api/comments/${c.optInt("id")}/like", JSONObject()); comments = Api.getArray("/api/posts/${p.optInt("id")}/comments").cxObjects() } } })
                        CxText("${c.cxString("createdAt")}", 9f, 400, CX_MUTED)
                    }
                    Spacer(Modifier.height(7.dp))
                }
                CxInput(commentText, { commentText = it }, "اكتب تعليقك…", singleLine = false)
                CxButton("إرسال التعليق", enabled = commentText.isNotBlank(), onClick = { scope.launch { runCatching { Api.postJson("/api/posts/${p.optInt("id")}/comments", JSONObject().put("body", commentText.trim())); commentText = ""; comments = Api.getArray("/api/posts/${p.optInt("id")}/comments").cxObjects(); reactions = Api.getJson("/api/posts/${p.optInt("id")}/reactions") }.onFailure { error = it.message ?: "تعذر إرسال التعليق" } } })
                if (error.isNotBlank()) CxText(error, 10f, 600, CX_ROSE)
            }
        }
    }
}

@Composable
fun NativeFreefireAccountsScreen(onNavigate: (String) -> Unit) {
    var accounts by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var selected by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    val uri = LocalUriHandler.current
    LaunchedEffect(Unit) {
        try { accounts = Api.getArray("/api/freefire-accounts").cxObjects() } catch (_: Throwable) { accounts = emptyList() }
        loading = false
    }
    CxFrame("/freefire-accounts", "حسابات Free Fire", "حسابات Premium أصلية بأفضل الأسعار", onNavigate, "/freefire") {
        CxCard {
            CxText("✦ تصفح الحسابات المتاحة ✦", 14f, 900, CX_PINK_DARK, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            CxText("تعرّف على تفاصيل كل حساب وصوره وإحصاءاته قبل التواصل معنا.", 10f, 500, CX_MUTED, align = TextAlign.Center)
        }
        if (loading) CxText("جاري تحميل الحسابات…", 12f, 700, CX_MUTED)
        if (!loading && accounts.isEmpty()) CxCard { CxText("لا توجد حسابات متاحة حالياً", 13f, 800, CX_MUTED, align = TextAlign.Center) }
        accounts.forEach { account ->
            val status = account.cxString("status", "available")
            CxCard(Modifier.clickable { if (status != "sold") selected = account }) {
                val cover = account.cxString("cover_image")
                if (cover.isNotBlank()) AsyncImage(model = cover, contentDescription = account.cxString("account_name"), modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(17.dp)))
                CxText(account.cxString("account_name", "حساب Free Fire"), 15f, 900)
                CxText("$${String.format(Locale.US, "%.2f", account.cxNum("price"))} USD", 20f, 900, CX_PINK_DARK)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CxText("${account.optInt("level")} مستوى", 9f, 700, CX_MUTED)
                    CxText("${account.optInt("skins_count")} سكن", 9f, 700, CX_MUTED)
                    CxText(when(status) { "sold" -> "مباع"; "reserved" -> "محجوز"; else -> "متوفر" }, 9f, 900, when(status) { "sold" -> Color.Gray; "reserved" -> Color(0xFFD97706); else -> CX_GREEN })
                }
            }
        }
        CxButton("مراسلة الدعم", onClick = { onNavigate("/support/new") })
    }
    selected?.let { acc ->
        Dialog(onDismissRequest = { selected = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(CX_BG).padding(17.dp).verticalScroll(rememberScrollState())) {
                CxText("تفاصيل الحساب", 17f, 900)
                val images = listOf(acc.cxString("cover_image")) + acc.optJSONArray("images").cxStrings()
                images.filter(String::isNotBlank).forEach { image -> AsyncImage(model = image, contentDescription = null, modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)).padding(vertical = 4.dp)) }
                CxText(acc.cxString("account_name"), 16f, 900)
                CxText("$${String.format(Locale.US, "%.2f", acc.cxNum("price"))} USD", 20f, 900, CX_PINK_DARK)
                CxText("المستوى: ${acc.optInt("level")} • أسلحة Evo: ${acc.optInt("evo_weapons_count")} • السكنات: ${acc.optInt("skins_count")} • الشخصيات: ${acc.optInt("characters_count")}", 10f, 600)
                CxText(acc.cxString("description"), 11f, 500, CX_MUTED)
                acc.optJSONArray("features").cxStrings().forEach { CxText("• $it", 10f, 600) }
                CxButton("فتح تذكرة لشراء الحساب", onClick = { selected = null; onNavigate("/support/new") })
                CxText("إغلاق", 11f, 800, CX_PINK_DARK, Modifier.align(Alignment.CenterHorizontally).clickable { selected = null }.padding(10.dp))
            }
        }
    }
}

@Composable
fun NativePrizesScreen(onNavigate: (String) -> Unit) {
    var draws by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var mine by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var apiError by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val problems = mutableListOf<String>()
        try { draws = Api.getArray("/api/prize-draws").cxObjects() } catch (e: Throwable) { problems += "قائمة السحوبات: ${e.message ?: "غير متاحة"}" }
        try { mine = Api.getArray("/api/prize-draws/my-tickets").cxObjects() } catch (e: Throwable) { problems += "تذاكري: ${e.message ?: "غير متاحة"}" }
        apiError = problems.joinToString(" • ")
    }
    CxFrame("/prizes", "سحوبات الجوائز", "فرص للفوز كل شهر", onNavigate, "/account") {
        CxCard(background = Brush.linearGradient(listOf(Color(0xFFF59E0B), CX_PINK, CX_ROSE))) {
            CxText("🎁 OVELIN MALL", 19f, 900, Color.White)
            CxText("كل ${draws.firstOrNull()?.cxString("ticketsPerSpend", "10") ?: "10"} دولار إنفاق = تذكرة سحب مجانية. عضو PRIME = تذاكر مضاعفة!", 10f, 600, Color.White)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CxText("تذاكري: ${mine.sumOf { it.optInt("myTickets") }}", 12f, 900, Color.White)
                CxText("سحوبات نشطة: ${draws.size}", 12f, 900, Color.White)
            }
        }
        if (apiError.isNotBlank()) CxCard { CxText("خدمة السحوبات غير متاحة من الخادم", 12f, 900, CX_ROSE); CxText(apiError, 9f, 600, CX_MUTED); CxText("مصدر Backend المرفق لا يعرّف مسارات السحوبات العامة؛ لم نعرض بيانات تجريبية أو نفترض وجود سحوبات.", 9f, 500, CX_MUTED) }
        CxText("السحوبات النشطة", 14f, 900, CX_PINK_DARK)
        if (draws.isEmpty() && apiError.isBlank()) CxCard { CxText("لا توجد سحوبات الآن. ترقّب سحوبات قريبة قادمة.", 11f, 600, CX_MUTED, align = TextAlign.Center) }
        draws.forEach { d ->
            CxCard {
                CxText(d.cxString("title", d.cxString("prizeName")), 15f, 900)
                CxText(d.cxString("description"), 10f, 500, CX_MUTED)
                CxText("الجائزة: $${d.cxNum("prizeValue")} USD", 12f, 900, CX_PINK_DARK)
                CxText("${d.optInt("totalTickets")} تذكرة • ${d.optInt("totalParticipants")} مشارك", 10f, 600, CX_MUTED)
                CxText("ينتهي: ${d.cxString("endsAt")}", 9f, 500, CX_MUTED)
            }
        }
        CxText("فرصي للفوز", 14f, 900, CX_PINK_DARK)
        mine.forEach { d -> CxCard { CxText(d.cxString("prizeName"), 12f, 900); CxText("تذاكري: ${d.optInt("myTickets")} من ${d.optInt("totalTickets")} • ${d.cxNum("chance")}%", 10f, 700, CX_PINK_DARK) } }
    }
}

@Composable
fun NativeSpinScreen(onNavigate: (String) -> Unit) {
    var prizes by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var canSpin by remember { mutableStateOf(false) }
    var spinning by remember { mutableStateOf(false) }
    var angle by remember { mutableFloatStateOf(0f) }
    var winner by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val animated by animateFloatAsState(angle, tween(4500), label = "wheel-spin")
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        try { prizes = Api.getArray("/api/spin/prizes").cxObjects() } catch (e: Throwable) { message = "تعذر تحميل الجوائز: ${e.message ?: "الخدمة غير متاحة"}. مسار /api/spin/prizes غير موجود في Backend المرفق." }
        try { canSpin = Api.getJson("/api/spin/status").optBoolean("canSpin", false) } catch (e: Throwable) { canSpin = false; if (message.isBlank()) message = "تعذر التحقق من حالة الدوران: ${e.message ?: "الخدمة غير متاحة"}." }
    }
    CxFrame("/spin", "عجلة الحظ اليومية", "دورة واحدة كل يوم — جرب حظك!", onNavigate) {
        if (prizes.isEmpty()) CxText(if (message.isBlank()) "جاري تحميل عجلة الحظ…" else message, 12f, 700, CX_MUTED)
        else {
            Box(Modifier.fillMaxWidth().height(310.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(278.dp).graphicsLayer { rotationZ = animated }) {
                    val sweep = 360f / prizes.size
                    prizes.forEachIndexed { index, p ->
                        val color = runCatching { Color(android.graphics.Color.parseColor(p.cxString("color", "#EC4899"))) }.getOrDefault(CX_PINK)
                        drawArc(color, index * sweep, sweep, true)
                    }
                    drawCircle(Color.White, style = Stroke(width = 9.dp.toPx()))
                    drawCircle(Color.White, radius = 31.dp.toPx())
                }
                CxText("🎁", 33f, 900, CX_PINK_DARK)
                CxText("▼", 24f, 900, CX_ROSE, Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
                // Native rotation indicator is kept independent from the server's winning result.
                CxText("${animated.toInt()}°", 1f, 400, Color.Transparent)
            }
            prizes.forEach { p -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(runCatching { Color(android.graphics.Color.parseColor(p.cxString("color", "#EC4899"))) }.getOrDefault(CX_PINK))); Spacer(Modifier.width(8.dp)); CxText(p.cxString("label"), 10f, 700) } }
            CxButton(if (spinning) "تدور…" else if (!canSpin) "تم استخدام دورتك اليوم" else "🎰 دوّر العجلة", enabled = canSpin && !spinning, modifier = Modifier.fillMaxWidth(), onClick = {
                scope.launch {
                    spinning = true; winner = ""; message = ""
                    try {
                        val result = Api.postJson("/api/spin", JSONObject())
                        val prize = result.optJSONObject("prize") ?: result
                        val index = prizes.indexOfFirst { it.optInt("id") == prize.optInt("id") }.coerceAtLeast(0)
                        angle += 2160f + 360f - ((index + .5f) * (360f / max(1, prizes.size)))
                        delay(4550)
                        winner = prize.cxString("label", "الجائزة")
                        canSpin = false
                    } catch (e: Throwable) { message = e.message ?: "تعذر تنفيذ الدوران" }
                    spinning = false
                }
            })
            if (winner.isNotBlank()) CxCard { CxText("🎉 ربحت: $winner", 16f, 900, CX_GREEN); CxText("تم تنفيذ نتيجة الدوران من الخادم.", 10f, 500, CX_MUTED) }
            if (message.isNotBlank()) CxText(message, 10f, 600, CX_ROSE)
        }
    }
}

@Composable
fun NativeFlashScreen(onNavigate: (String) -> Unit) {
    var sales by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loadError by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            try { sales = Api.getArray("/api/flash-sales/active").cxObjects(); loadError = "" } catch (e: Throwable) { loadError = e.message ?: "تعذر تحميل العروض" }
            delay(15_000)
        }
    }
    CxFrame("/flash", "⚡ العروض السريعة", "عروض محدودة الوقت", onNavigate) {
        if (loadError.isNotBlank()) CxCard { CxText("تعذر تحميل العروض السريعة", 13f, 900, CX_ROSE); CxText(loadError, 9f, 600, CX_MUTED); CxText("مسار /api/flash-sales/active غير معرّف في Backend المرفق (الموجود هو مسارات إدارة العروض فقط).", 9f, 500, CX_MUTED) }
        else if (sales.isEmpty()) CxCard { CxText("🌸", 35f, 400, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()); CxText("لا توجد عروض سريعة حالياً", 13f, 800, CX_MUTED, align = TextAlign.Center); CxText("تابعنا للحصول على آخر العروض", 10f, 500, CX_MUTED, align = TextAlign.Center) }
        sales.forEach { s ->
            CxCard(Modifier.clickable { onNavigate("/product/${s.optInt("productId")}") }) {
                val image = s.cxString("imageUrl")
                if (image.isNotBlank()) AsyncImage(model = image, contentDescription = null, modifier = Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(17.dp)))
                else CxText("🔥", 40f, 900, CX_PINK, Modifier.fillMaxWidth(), TextAlign.Center)
                CxText("-${s.optInt("discountPct")}% خصم", 11f, 900, CX_ROSE)
                CxText(s.cxString("productName"), 14f, 900)
                val original = s.cxNum("price")
                val finalPrice = original * (100 - s.optInt("discountPct")) / 100
                CxText("$${String.format(Locale.US, "%.2f", finalPrice)} USD", 16f, 900, CX_PINK_DARK)
                CxText("السعر قبل الخصم: $${String.format(Locale.US, "%.2f", original)} • ينتهي: ${s.cxString("endsAt")}", 9f, 500, CX_MUTED)
                CxButton("عرض المنتج", onClick = { onNavigate("/product/${s.optInt("productId")}") })
            }
        }
    }
}

@Composable
fun NativeCryptoScreen(onNavigate: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var currencies by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var mine by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var currency by remember { mutableStateOf("USDT") }
    var amount by remember { mutableStateOf("10") }
    var pending by remember { mutableStateOf<JSONObject?>(null) }
    var txHash by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun reload() {
        try { mine = Api.getArray("/api/crypto/my").cxObjects() }
        catch (e: Throwable) {
            error = e.message ?: "تعذر تحميل سجل عمليات العملات الرقمية"
            if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
        }
    }
    LaunchedEffect(Unit) {
        loading = true
        try {
            currencies = Api.getArray("/api/crypto/currencies").cxObjects()
            if (currencies.none { it.cxString("code") == currency } && currencies.isNotEmpty()) currency = currencies.first().cxString("code", "USDT")
        } catch (e: Throwable) { error = e.message ?: "تعذر تحميل العملات المتاحة" }
        reload()
        loading = false
    }
    CxFrame("/crypto", "💎 شحن بالعملات الرقمية", "إرسال طلب شحن وإرفاق TX Hash للمراجعة", onNavigate, "/wallet") {
        if (loading) CxCard { CxText("جاري تحميل العملات وسجل العمليات…", 11f, 700, CX_MUTED) }
        if (pending == null) {
            CxCard {
                CxText("العملة", 11f, 800, CX_MUTED)
                if (currencies.isEmpty()) CxText("قائمة العملات غير متاحة من الخادم.", 10f, 700, CX_ROSE)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    currencies.forEach { c ->
                        val code = c.cxString("code")
                        val label = "${c.cxString("icon")} ${c.cxString("label", code)}"
                        CxText(label, 10f, 800, if (currency == code) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (currency == code) CX_PINK else CX_BG).clickable { currency = code }.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                CxText("المبلغ", 11f, 800, CX_MUTED)
                CxInput(amount, { amount = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) }, "10")
                CxButton(if (busy) "جاري إنشاء الطلب…" else "إنشاء طلب شحن", Modifier.fillMaxWidth(), enabled = !busy && currencies.any { it.cxString("code") == currency } && (amount.toDoubleOrNull() ?: 0.0) > 0) {
                    scope.launch {
                        busy = true; error = ""; info = ""
                        try {
                            pending = Api.postJson("/api/crypto/create", JSONObject().put("currency", currency).put("amount", amount.toDouble()))
                            reload()
                        } catch (e: Throwable) {
                            error = e.message ?: "تعذر إنشاء طلب الشحن"
                            if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
                        }
                        busy = false
                    }
                }
            }
        } else {
            val p = pending!!
            CxCard {
                CxText("أرسل المبلغ إلى العنوان التالي:", 12f, 800)
                CxText(p.cxString("address"), 10f, 700, CX_INK, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CX_BG).padding(12.dp))
                CxButton("نسخ العنوان", Modifier.fillMaxWidth(), onClick = { clipboard.setText(AnnotatedString(p.cxString("address"))); info = "تم نسخ عنوان المحفظة" })
                CxText("الشبكة: ${p.cxString("network")} • المبلغ: ${p.cxString("amount")} ${p.cxString("currency")}", 11f, 900, CX_PINK_DARK)
                CxInput(txHash, { txHash = it }, "رقم العملية (TX Hash)")
                CxButton(if (busy) "جاري الإرسال…" else "إرسال الرقم المرجعي للمراجعة", Modifier.fillMaxWidth(), enabled = !busy && txHash.isNotBlank()) {
                    scope.launch {
                        busy = true; error = ""; info = ""
                        try {
                            Api.postJson("/api/crypto/${p.optInt("id")}/submit-tx", JSONObject().put("txHash", txHash.trim()))
                            pending = null; txHash = ""; info = "تم إرسال الرقم المرجعي للمراجعة"; reload()
                        } catch (e: Throwable) { error = e.message ?: "تعذر إرسال الرقم المرجعي" }
                        busy = false
                    }
                }
                CxButton("إلغاء العرض", Modifier.fillMaxWidth(), enabled = !busy) { pending = null; txHash = "" }
            }
        }
        if (error.isNotBlank()) CxCard { CxText("خطأ في خدمة العملات الرقمية", 11f, 900, CX_ROSE); CxText(error, 9f, 600, CX_MUTED); CxText("مسارات /api/crypto/* التي تستدعيها واجهة الموقع الأصلية غير معرّفة في Backend المرفق. أبقينا نفس المسارات وسلوك الصفحة ولم نستبدلها ببوابة دفع مختلفة.", 9f, 500, CX_MUTED) }
        if (info.isNotBlank()) CxText(info, 10f, 700, CX_GREEN)
        CxText("سجل المعاملات", 14f, 900, CX_PINK_DARK)
        if (mine.isEmpty() && error.isBlank() && !loading) CxText("لا توجد معاملات", 10f, 500, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center)
        mine.forEach { m ->
            CxCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CxText("${m.cxString("amount")} ${m.cxString("currency")}", 11f, 900)
                    val st = m.cxString("status")
                    CxText(when (st) { "confirmed" -> "مؤكد"; "rejected" -> "مرفوض"; "submitted" -> "قيد المراجعة"; else -> "بانتظار الدفع" }, 9f, 800, when (st) { "confirmed" -> CX_GREEN; "rejected" -> CX_ROSE; else -> Color(0xFFD97706) })
                }
                if (m.cxString("txHash").isNotBlank()) CxText(m.cxString("txHash"), 9f, 500, CX_MUTED)
                CxText("${m.cxString("network")} • ${m.cxString("createdAt")}", 9f, 500, CX_MUTED)
            }
        }
    }
}

@Composable
fun NativeLoungeScreen(onNavigate: (String) -> Unit) {
    var tab by remember { mutableStateOf("rewards") }
    var loyalty by remember { mutableStateOf(JSONObject()) }
    var achievements by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var draws by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var prime by remember { mutableStateOf(JSONObject()) }
    var leaderboard by remember { mutableStateOf<JSONObject?>(null) }
    var goal by remember { mutableStateOf(JSONObject()) }
    var travel by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var target by remember { mutableStateOf("100") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        try { loyalty = Api.getJson("/api/loyalty") } catch (e: Throwable) { error = e.message ?: "تعذر تحميل نقاط الولاء" }
        try { achievements = Api.getArray("/api/achievements").cxObjects() } catch (_: Throwable) {}
        try { draws = Api.getArray("/api/prize-draws").cxObjects() } catch (_: Throwable) {}
        try { prime = Api.getJson("/api/prime/status") } catch (_: Throwable) {}
        try { goal = Api.getJson("/api/monthly-goal") } catch (_: Throwable) {}
    }
    LaunchedEffect(tab) {
        if (tab == "leaderboard") try { leaderboard = Api.getJson("/api/leaderboard") } catch (_: Throwable) {}
        if (tab == "travel") try { travel = Api.getArray("/api/travel/destinations").cxObjects() } catch (_: Throwable) {}
    }
    CxFrame("/lounge", "صالة الفخامة", "OVELIN PRIME • الولاء والمكافآت", onNavigate, "/account") {
        CxCard { CxText("تنبيه تكامل", 11f, 900, CX_ROSE); CxText("واجهة الموقع الأصلية تعتمد على واجهات ولاء وPRIME والسحوبات والإنجازات والسفر، لكن مساراتها العامة غير موجودة في حزمة Backend المرفقة. لذلك قد تظهر الأقسام فارغة، ولن نولّد بيانات أو ننفّذ اشتراكات وهمية.", 9f, 500, CX_MUTED) }
        CxCard(background = Brush.linearGradient(listOf(CX_PINK_DARK, CX_PINK, Color(0xFFF59E0B)))) {
            CxText("رصيد ولائك", 10f, 700, Color.White)
            CxText(if (error.isBlank()) "✦ ${loyalty.optInt("points")}" else "✦ —", 30f, 900, Color.White)
            CxText(if (error.isNotBlank()) "حالة العضوية غير متاحة من الخادم" else if (prime.optBoolean("active")) "عضوية PRIME نشطة" else "اكتشف مزايا PRIME", 10f, 700, Color.White)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("rewards" to "المكافآت", "draws" to "السحوبات", "achievements" to "الإنجازات", "leaderboard" to "الترتيب", "travel" to "السفر").forEach { (id, label) -> CxText(label, 10f, 800, if (tab == id) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (tab == id) CX_PINK else Color.White).clickable { tab = id }.padding(horizontal = 13.dp, vertical = 8.dp)) }
        }
        when (tab) {
            "rewards" -> {
                CxCard { CxText("OVELIN PRIME", 15f, 900); CxText("استمتع بمزايا العضوية الشهرية ونقاط الولاء.", 10f, 500, CX_MUTED); CxButton(if (prime.optBoolean("active")) "العضوية مفعّلة" else "اشترك في PRIME", enabled = !prime.optBoolean("active"), onClick = { scope.launch { runCatching { Api.postJson("/api/prime/subscribe", JSONObject()); prime = Api.getJson("/api/prime/status") }.onFailure { error = it.message ?: "تعذر الاشتراك" } } }) }
                CxCard { CxText("هدفي الشهري", 13f, 900); CxText("${goal.optJSONObject("goal")?.optString("achievedSpend") ?: "0"} / ${goal.optJSONObject("goal")?.optString("targetSpend") ?: "—"} USD", 15f, 900, CX_PINK_DARK); CxInput(target, { target = it }, "100"); CxButton("حفظ الهدف", onClick = { scope.launch { runCatching { Api.postJson("/api/monthly-goal", JSONObject().put("targetSpend", (target.toDoubleOrNull() ?: 100.0).toString())); goal = Api.getJson("/api/monthly-goal") }.onFailure { error = it.message ?: "تعذر حفظ الهدف" } } }) }
            }
            "draws" -> draws.forEach { d -> CxCard { CxText(d.cxString("prizeName", d.cxString("title")), 13f, 900); CxText(d.cxString("description"), 10f, 500, CX_MUTED); CxText("${d.cxString("myTickets", "0")} تذكرة • ${d.cxString("endsAt")}", 10f, 700, CX_PINK_DARK) } }
            "achievements" -> achievements.forEach { a -> CxCard { CxText("${a.cxString("icon", "🏆")} ${a.cxString("title")}", 13f, 900); CxText(a.cxString("description"), 10f, 500, CX_MUTED); CxText("${if (a.optBoolean("unlocked")) "مفتوح" else "مقفل"} • +${a.optInt("rewardPoints")} نقطة", 10f, 800, CX_PINK_DARK) } }
            "leaderboard" -> {
                CxText("لوحة المتصدرين", 14f, 900, CX_PINK_DARK)
                val leaders = leaderboard?.optJSONArray("leaders")?.cxObjects() ?: leaderboard?.optJSONArray("items")?.cxObjects() ?: emptyList()
                leaders.forEachIndexed { index, person -> CxCard { CxText("${index + 1}. ${person.cxString("username", person.cxString("name"))}", 11f, 900); CxText("${person.cxString("points", person.cxString("score"))} نقطة", 9f, 600, CX_MUTED) } }
                if (leaders.isEmpty()) CxCard { CxText("تعذر تحميل المتصدرين من واجهة الخادم المتاحة", 10f, 500, CX_MUTED) }
            }
            "travel" -> travel.forEach { d -> CxCard { val img = d.cxString("imageUrl"); if (img.isNotBlank()) AsyncImage(model = img, contentDescription = null, modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(15.dp))); CxText(d.cxString("name"), 13f, 900); CxText(d.cxString("country"), 10f, 600, CX_MUTED); CxText("${d.optInt("pricePoints")} نقطة", 11f, 900, CX_PINK_DARK) } }
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeHelpScreen(onNavigate: (String) -> Unit) {
    var faqs by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var status by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<Int?>(null) }
    var category by remember { mutableStateOf("all") }
    var tab by remember { mutableStateOf("faq") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        try { faqs = Api.getArray("/api/faq").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الأسئلة" }
        try { status = Api.getArray("/api/status").cxObjects() } catch (_: Throwable) {}
    }
    LaunchedEffect(Unit) { load() }
    CxFrame("/help", "مركز المساعدة", "إجابات سريعة ومتابعة حالة خدمات OVELIN", onNavigate, "/account") {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color.White).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("faq" to "أسئلة شائعة", "status" to "حالة الخدمات").forEach { (id, label) -> CxText(label, 10f, 800, if (tab == id) Color.White else CX_PINK_DARK, Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (tab == id) CX_PINK else Color.White).clickable { tab = id }.padding(10.dp), TextAlign.Center) }
        }
        if (tab == "faq") {
            CxInput(query, { query = it }, "ابحث في الأسئلة...")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("all" to "الكل", "wallet" to "المحفظة", "orders" to "الطلبات", "account" to "الحساب", "lounge" to "صالة الفخامة", "general" to "عام").forEach { (id, label) ->
                    CxText(label, 10f, 800, if (category == id) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (category == id) CX_PINK else Color.White).clickable { category = id }.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
        faqs.filter { f ->
            val text = listOf(f.cxString("question"), f.cxString("answer")).joinToString(" ")
            (query.isBlank() || text.contains(query, true)) && (category == "all" || f.cxString("category") == category)
        }.forEach { f ->
            val id = f.optInt("id")
            CxCard {
                Row(Modifier.fillMaxWidth().clickable { expanded = if (expanded == id) null else id }, verticalAlignment = Alignment.CenterVertically) {
                    CxText(f.cxString("question", f.cxString("title")), 12f, 800, modifier = Modifier.weight(1f))
                    CxText(if (expanded == id) "−" else "+", 18f, 900, CX_PINK)
                }
                if (expanded == id) {
                    CxText(f.cxString("answer"), 11f, 500, CX_MUTED, Modifier.padding(top = 9.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CxButton("مفيد", modifier = Modifier.weight(1f), onClick = { scope.launch { runCatching { Api.postJson("/api/faq/$id/feedback", JSONObject().put("helpful", true)) } } })
                        CxButton("غير مفيد", modifier = Modifier.weight(1f), onClick = { scope.launch { runCatching { Api.postJson("/api/faq/$id/feedback", JSONObject().put("helpful", false)) } } })
                    }
                }
            }
        }
        }
        if (tab == "status") status.forEach { s ->
            CxCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CxText(s.cxString("name"), 12f, 800)
                    val v = s.cxString("status", "operational")
                    CxText(when (v) { "operational" -> "يعمل"; "degraded" -> "بطء"; "maintenance" -> "صيانة"; else -> "انقطاع" }, 10f, 800, if (v == "operational") CX_GREEN else CX_ROSE)
                }
                CxText(s.cxString("description"), 10f, 500, CX_MUTED)
                CxText("التوفر ${s.cxString("uptimePct", "99.95")}%", 9f, 700, CX_PINK_DARK)
            }
        }
        CxButton("تواصل مع الدعم الفني", modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("/support/new") })
    }
}

@Composable
fun NativeNotificationsScreen(onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { rows = Api.getArray("/api/notifications").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الإشعارات"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(30_000); load() } }
    CxFrame("/notifications", "الإشعارات", "كل تحديثات حسابك وطلباتك", onNavigate, "/account") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            CxText("${rows.count { !it.optBoolean("isRead") }} غير مقروء", 10f, 800, CX_PINK_DARK)
            CxText("تحديد الكل كمقروء", 10f, 800, CX_PINK, Modifier.clickable { scope.launch { runCatching { Api.postJson("/api/notifications/read-all", JSONObject()); load() }.onFailure { error = it.message ?: "تعذر التحديث" } } }.padding(7.dp))
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
        rows.forEach { n ->
            CxCard(Modifier.clickable {
                val id = n.optInt("id")
                scope.launch { runCatching { if (!n.optBoolean("isRead")) Api.postJson("/api/notifications/$id/read", JSONObject()); val link = n.cxString("link"); load(); if (link.startsWith("/")) onNavigate(link) } }
            }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    CxText(n.cxString("title", "إشعار من OVELIN"), 12f, 900, modifier = Modifier.weight(1f))
                    CxText(if (n.optBoolean("isRead")) "مقروء" else "جديد", 9f, 800, if (n.optBoolean("isRead")) CX_MUTED else CX_PINK)
                }
                CxText(n.cxString("body", n.cxString("message")), 10f, 500, CX_MUTED)
                CxText(n.cxString("createdAt"), 9f, 500, CX_MUTED)
            }
        }
        if (rows.isEmpty() && error.isBlank()) CxCard { CxText("لا توجد إشعارات حالياً", 11f, 600, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center) }
    }
}

@Composable
fun NativeWishlistScreen(onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { rows = Api.getArray("/api/wishlist").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل المفضلة"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load() }
    CxFrame("/wishlist", "قائمة المفضلة", "منتجاتك المحفوظة للعودة إليها لاحقاً", onNavigate, "/categories") {
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
        rows.forEach { p ->
            CxCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val img = p.cxString("imageUrl")
                    if (img.isNotBlank()) AsyncImage(model = img, contentDescription = null, modifier = Modifier.size(76.dp).clip(RoundedCornerShape(15.dp)))
                    Column(Modifier.weight(1f)) { CxText(p.cxString("name"), 12f, 900); CxText("$${p.cxString("price", "0.00")} USD", 11f, 800, CX_PINK_DARK); CxText(p.cxString("platform"), 9f, 500, CX_MUTED) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CxButton("عرض المنتج", Modifier.weight(1f), onClick = { onNavigate("/product/${p.optInt("id")}") })
                    CxButton("إزالة", Modifier.weight(1f), onClick = { scope.launch { runCatching { Api.delete("/api/wishlist/${p.optInt("id")}"); load() }.onFailure { error = it.message ?: "تعذر الحذف" } } })
                }
            }
        }
        if (rows.isEmpty() && error.isBlank()) CxCard { CxText("قائمة المفضلة فارغة", 11f, 700, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center); CxButton("استكشف المنتجات", Modifier.fillMaxWidth()) { onNavigate("/categories") } }
    }
}

@Composable
fun NativeStatusScreen(onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    suspend fun load() { try { rows = Api.getArray("/api/status").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر جلب الحالة" } }
    LaunchedEffect(Unit) { load(); while (true) { delay(15_000); load() } }
    CxFrame("/status", "حالة النظام", "متابعة مباشرة لخدمات OVELIN MALL", onNavigate) {
        CxCard { CxText(if (rows.all { it.cxString("status") == "operational" }) "جميع الأنظمة تعمل بصورة طبيعية" else "بعض الخدمات تحتاج إلى الانتباه", 14f, 900, if (rows.all { it.cxString("status") == "operational" }) CX_GREEN else CX_ROSE); CxText("يتم تحديث الحالة تلقائياً كل 15 ثانية", 9f, 500, CX_MUTED) }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
        rows.forEach { s -> CxCard { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText(s.cxString("name"), 12f, 800); val st = s.cxString("status"); CxText(st, 10f, 900, if (st == "operational") CX_GREEN else CX_ROSE) }; CxText(s.cxString("description"), 10f, 500, CX_MUTED); CxText("Uptime ${s.cxString("uptimePct", "99.95")}%", 9f, 700, CX_PINK_DARK) } }
    }
}

@Composable
fun NativeGiftCardsScreen(onNavigate: (String) -> Unit) {
    var tab by remember { mutableStateOf("create") }
    var amount by remember { mutableStateOf("10") }
    var message by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var generated by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    suspend fun load() { try { rows = Api.getArray("/api/giftcards/my").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل البطاقات"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load() }
    CxFrame("/gift-cards", "بطاقات الهدايا", "أرسل رصيد OVELIN إلى من تحب", onNavigate, "/account") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("create" to "إنشاء بطاقة", "redeem" to "استرداد", "mine" to "بطاقاتي").forEach { (id, label) -> CxText(label, 10f, 800, if (tab == id) Color.White else CX_PINK_DARK, Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if (tab == id) CX_PINK else Color.White).clickable { tab = id }.padding(10.dp), TextAlign.Center) }
        }
        when (tab) {
            "create" -> {
                CxCard {
                    CxText("قيمة البطاقة بالدولار", 11f, 800)
                    CxInput(amount, { amount = it }, "10")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("5", "10", "20", "50", "100").forEach { a -> CxText("$$a", 10f, 800, CX_PINK_DARK, Modifier.clip(CircleShape).background(CX_BG).clickable { amount = a }.padding(9.dp)) } }
                    CxText("رسالة اختيارية", 11f, 800)
                    CxInput(message, { message = it }, "اكتب رسالة لصاحب البطاقة", singleLine = false)
                    CxButton("إنشاء بطاقة وخصم المبلغ من المحفظة", Modifier.fillMaxWidth(), enabled = (amount.toDoubleOrNull() ?: 0.0) in 1.0..1000.0) {
                        scope.launch { runCatching { val r = Api.postJson("/api/giftcards", JSONObject().put("amount", amount.toDouble()).put("message", message)); generated = r.cxString("code"); load() }.onFailure { error = it.message ?: "تعذر إنشاء البطاقة" } }
                    }
                    CxText("الحد الأدنى $1 والحد الأقصى $1,000. سيتم الخصم من رصيدك بعد تأكيد الخادم.", 9f, 500, CX_MUTED)
                }
            }
            "redeem" -> CxCard { CxText("أدخل كود بطاقة الهدية", 12f, 900); CxInput(code, { code = it.uppercase() }, "OVELIN-XXXX-XXXX"); CxButton("استرداد البطاقة", Modifier.fillMaxWidth(), enabled = code.isNotBlank()) { scope.launch { runCatching { Api.postJson("/api/giftcards/redeem", JSONObject().put("code", code.trim())); code = ""; load(); error = "تم استرداد البطاقة وإضافة قيمتها إلى محفظتك" }.onFailure { error = it.message ?: "الكود غير صالح" } } } }
            "mine" -> rows.forEach { g -> CxCard { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText("$${g.cxString("amount")} USD", 14f, 900, CX_PINK_DARK); CxText(if (g.optBoolean("owned")) "أنشأتها" else "استلمتها", 9f, 700, CX_MUTED) }; CxText(g.cxString("code"), 12f, 900); CxText("${g.cxString("status")} • ${g.cxString("createdAt")}", 9f, 500, CX_MUTED); CxText("نسخ الكود", 10f, 800, CX_PINK, Modifier.clickable { clipboard.setText(AnnotatedString(g.cxString("code"))) }) } }
        }
        if (generated.isNotBlank()) CxCard { CxText("تم إنشاء البطاقة بنجاح", 13f, 900, CX_GREEN); CxText(generated, 14f, 900); CxButton("نسخ الكود", Modifier.fillMaxWidth()) { clipboard.setText(AnnotatedString(generated)) }; CxButton("إخفاء", Modifier.fillMaxWidth()) { generated = "" } }
        if (error.isNotBlank()) CxText(error, 10f, 700, if (error.startsWith("تم")) CX_GREEN else CX_ROSE)
    }
}

@Composable
fun NativeSubscriptionsScreen(onNavigate: (String) -> Unit) {
    var plans by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var subscriptions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var targets by remember { mutableStateOf(mutableMapOf<Int, String>()) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        try { plans = Api.getArray("/api/subscription-plans").cxObjects() } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الخطط" }
        try { subscriptions = Api.getArray("/api/subscriptions/my").cxObjects() } catch (e: Throwable) { error = e.message ?: "تعذر تحميل اشتراكاتك"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") }
    }
    LaunchedEffect(Unit) { load() }
    CxFrame("/subscriptions", "الاشتراكات الدورية", "خدمات تتجدد حسب المدة المحددة", onNavigate, "/account") {
        CxText("الخطط المتاحة", 14f, 900, CX_PINK_DARK)
        plans.forEach { p ->
            val id = p.optInt("id")
            CxCard {
                val img = p.cxString("imageUrl")
                if (img.isNotBlank()) AsyncImage(model = img, contentDescription = null, modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(15.dp)))
                CxText(p.cxString("name", p.cxString("productName")), 14f, 900)
                CxText(p.cxString("description"), 10f, 500, CX_MUTED)
                CxText("$${p.cxString("price")} USD • كل ${p.optInt("intervalDays")} يوم", 12f, 900, CX_PINK_DARK)
                CxInput(targets[id] ?: "", { targets = targets.toMutableMap().also { m -> m[id] = it } }, "رابط الحساب أو معلومات المستهدف")
                CxButton("اشترك الآن", Modifier.fillMaxWidth(), enabled = !targets[id].isNullOrBlank()) {
                    scope.launch { runCatching { Api.postJson("/api/subscriptions/subscribe", JSONObject().put("planId", id).put("targetInfo", targets[id])); load(); error = "تم الاشتراك بنجاح" }.onFailure { error = it.message ?: "تعذر الاشتراك" } }
                }
            }
        }
        CxText("اشتراكاتي", 14f, 900, CX_PINK_DARK)
        subscriptions.forEach { s ->
            val id = s.optInt("id")
            CxCard {
                CxText(s.cxString("planName", s.cxString("productName")), 13f, 900)
                CxText("${s.cxString("status")} • ${s.cxString("targetInfo")}", 10f, 600, CX_MUTED)
                CxText("التجديد التالي: ${s.cxString("nextBillingAt", "—")}", 9f, 500, CX_MUTED)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CxButton(if (s.optBoolean("autoRenew")) "إيقاف التجديد" else "تفعيل التجديد", Modifier.weight(1f), enabled = s.cxString("status") == "active") { scope.launch { runCatching { Api.postJson("/api/subscriptions/$id/toggle-renew", JSONObject()); load() }.onFailure { error = it.message ?: "تعذر تعديل التجديد" } } }
                    CxButton("إلغاء", Modifier.weight(1f), enabled = s.cxString("status") == "active") { scope.launch { runCatching { Api.postJson("/api/subscriptions/$id/cancel", JSONObject()); load() }.onFailure { error = it.message ?: "تعذر الإلغاء" } } }
                }
            }
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, if (error.startsWith("تم")) CX_GREEN else CX_ROSE)
    }
}

@Composable
fun NativeSupportNewScreen(onNavigate: (String) -> Unit) {
    var subject by remember { mutableStateOf("") }; var category by remember { mutableStateOf("general") }; var message by remember { mutableStateOf("") }; var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    CxFrame("/support/new", "تذكرة دعم جديدة", "راسل فريق OVELIN MALL", onNavigate, "/support") {
        CxCard {
            CxText("الموضوع", 11f, 800); CxInput(subject, { subject = it.take(200) }, "مثال: استفسار عن حالة الطلب #123")
            CxText("القسم", 11f, 800)
            listOf("general" to "استفسار عام", "order" to "طلب أو متابعة", "wallet" to "محفظة / إيداع / سحب", "technical" to "مشكلة تقنية", "complaint" to "شكوى", "other" to "أخرى").chunked(2).forEach { group -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { group.forEach { (id, label) -> CxText(label, 9f, 800, if (category == id) Color.White else CX_PINK_DARK, Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (category == id) CX_PINK else CX_BG).clickable { category = id }.padding(9.dp), TextAlign.Center) } } }
            CxText("الرسالة", 11f, 800); CxInput(message, { message = it.take(4000) }, "اشرح المشكلة أو الاستفسار بالتفصيل...", singleLine = false)
            CxText("${message.length}/4000", 9f, 500, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.End)
            CxButton("إرسال التذكرة", Modifier.fillMaxWidth(), enabled = subject.trim().length >= 3 && message.trim().isNotEmpty()) {
                scope.launch { runCatching { val r = Api.postJson("/api/support/tickets", JSONObject().put("subject", subject.trim()).put("category", category).put("message", message.trim())); onNavigate("/support/${r.optInt("id")}") }.onFailure { e -> error = e.message ?: "تعذر إنشاء التذكرة"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
            }
            CxText("ضع رقم الطلب أو المعاملة في رسالتك لتسريع الرد. ستصلك إشعارات بكل رد.", 9f, 500, CX_MUTED)
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeSupportDetailScreen(route: String, onNavigate: (String) -> Unit) {
    val id = route.substringAfterLast('/').substringBefore('?').toIntOrNull() ?: 0
    var ticket by remember { mutableStateOf(JSONObject()) }; var messages by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var body by remember { mutableStateOf("") }; var error by remember { mutableStateOf("") }; var score by remember { mutableStateOf(0) }; var rating by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    suspend fun load() { try { val r = Api.getJson("/api/support/tickets/$id"); ticket = r.optJSONObject("ticket") ?: JSONObject(); messages = r.optJSONArray("messages")?.cxObjects() ?: emptyList(); error = "" } catch (e: Throwable) { error = e.message ?: "التذكرة غير موجودة"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked != null) scope.launch {
            runCatching {
                val bytes = context.contentResolver.openInputStream(picked)?.use { it.readBytes() } ?: throw IllegalStateException("تعذر قراءة الصورة")
                require(bytes.size <= 1_100_000) { "حجم الصورة يجب أن يكون قريباً من 1 ميجابايت أو أقل" }
                val mime = context.contentResolver.getType(picked) ?: "image/jpeg"
                val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                Api.postJson("/api/support/tickets/$id/attach", JSONObject().put("dataUrl", dataUrl).put("caption", body.trim()))
                body = ""; load()
            }.onFailure { error = it.message ?: "تعذر إرفاق الصورة" }
        }
    }
    LaunchedEffect(id) { if (id > 0) load(); while (id > 0) { delay(5_000); load() } }
    CxFrame("/support/$id", "تذكرة #$id", ticket.cxString("subject"), onNavigate, "/support") {
        CxCard { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText(ticket.cxString("subject"), 13f, 900); CxText(ticket.cxString("status"), 10f, 800, CX_PINK_DARK) }; CxText("${ticket.cxString("category")} • ${ticket.cxString("createdAt")}", 9f, 500, CX_MUTED) }
        messages.forEach { m ->
            val mine = m.cxString("sender") == "user"
            Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                Column(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(18.dp)).background(if (mine) Color(0xFFFCE7F3) else Color.White).border(1.dp, CX_LINE, RoundedCornerShape(18.dp)).padding(12.dp)) { CxText(m.cxString("authorName", if (mine) "أنت" else "فريق الدعم"), 9f, 900, CX_PINK_DARK); CxText(m.cxString("body"), 11f, 500); CxText(m.cxString("createdAt"), 8f, 500, CX_MUTED) }
            }
        }
        if (ticket.cxString("status") != "closed") {
            CxInput(body, { body = it }, "اكتب ردك...")
            CxButton("إرسال الرد", Modifier.fillMaxWidth(), enabled = body.isNotBlank()) { scope.launch { runCatching { Api.postJson("/api/support/tickets/$id/messages", JSONObject().put("body", body.trim())); body = ""; load() }.onFailure { error = it.message ?: "تعذر إرسال الرد" } } }
            CxButton("إرفاق صورة", Modifier.fillMaxWidth()) { imagePicker.launch("image/*") }
            CxButton("إغلاق التذكرة", Modifier.fillMaxWidth()) { scope.launch { runCatching { Api.postJson("/api/support/tickets/$id/close", JSONObject()); load() }.onFailure { error = it.message ?: "تعذر إغلاق التذكرة" } } }
        } else {
            CxCard { CxText("قيّم تجربة الدعم", 12f, 900); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..5).forEach { n -> CxText(if (n <= score) "★" else "☆", 22f, 900, CX_PINK, Modifier.clickable { score = n }) } }; CxInput(rating, { rating = it }, "تعليق اختياري"); CxButton("إرسال التقييم", Modifier.fillMaxWidth(), enabled = score > 0) { scope.launch { runCatching { Api.postJson("/api/support/tickets/$id/csat", JSONObject().put("score", score).put("comment", rating)); error = "شكراً لتقييمك" }.onFailure { error = it.message ?: "تعذر إرسال التقييم" } } } }
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeTransfersScreen(onNavigate: (String) -> Unit) {
    var tab by remember { mutableStateOf("send") }; var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var cards by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var username by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; var giftAmount by remember { mutableStateOf("10") }; var giftMessage by remember { mutableStateOf("") }; var code by remember { mutableStateOf("") }; var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { rows = Api.getArray("/api/transfers").cxObjects(); cards = Api.getArray("/api/giftcards/my").cxObjects() } catch (e: Throwable) { error = e.message ?: "تعذر تحميل التحويلات"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load() }
    CxFrame("/transfers", "التحويلات والهدايا", "أرسل الرصيد أو بطاقة هدية", onNavigate, "/account") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("send" to "تحويل", "gift" to "بطاقة هدية", "redeem" to "استرداد", "history" to "السجل").forEach { (k, t) -> CxText(t, 9f, 800, if (tab == k) Color.White else CX_PINK_DARK, Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (tab == k) CX_PINK else Color.White).clickable { tab = k }.padding(9.dp), TextAlign.Center) } }
        when (tab) {
            "send" -> CxCard { CxText("اسم المستخدم المستلم", 11f, 800); CxInput(username, { username = it }, "username"); CxText("المبلغ بالدولار", 11f, 800); CxInput(amount, { amount = it }, "5"); CxText("رسالة اختيارية", 11f, 800); CxInput(note, { note = it }, "رسالة"); CxButton("إرسال التحويل", Modifier.fillMaxWidth(), enabled = username.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0) { scope.launch { runCatching { Api.postJson("/api/transfers", JSONObject().put("toUsername", username.trim()).put("amount", (amount.toDoubleOrNull() ?: 0.0).toString()).put("message", note)); username = ""; amount = ""; note = ""; load(); error = "تم التحويل" }.onFailure { error = it.message ?: "فشل التحويل" } } } }
            "gift" -> CxCard { CxText("قيمة البطاقة", 11f, 800); CxInput(giftAmount, { giftAmount = it }, "10"); CxInput(giftMessage, { giftMessage = it }, "رسالة مرفقة"); CxButton("إنشاء بطاقة", Modifier.fillMaxWidth(), enabled = (giftAmount.toDoubleOrNull() ?: 0.0) >= 1) { scope.launch { runCatching { val r = Api.postJson("/api/giftcards", JSONObject().put("amount", giftAmount.toDouble()).put("message", giftMessage)); error = "كود البطاقة: ${r.cxString("code")}"; load() }.onFailure { error = it.message ?: "تعذر إنشاء البطاقة" } } } }
            "redeem" -> CxCard { CxText("كود البطاقة", 11f, 800); CxInput(code, { code = it }, "OVELIN-XXXX-XXXX"); CxButton("استرداد", Modifier.fillMaxWidth(), enabled = code.isNotBlank()) { scope.launch { runCatching { Api.postJson("/api/giftcards/redeem", JSONObject().put("code", code)); code = ""; load(); error = "تم إضافة الرصيد" }.onFailure { error = it.message ?: "كود غير صالح" } } } }
            "history" -> { rows.forEach { t -> CxCard { CxText("${t.cxString("amount")} USD • ${t.cxString("status")}", 12f, 900); CxText("${t.cxString("toUsername", t.cxString("username"))} • ${t.cxString("createdAt")}", 9f, 500, CX_MUTED); CxText(t.cxString("message"), 10f, 500) } }; cards.forEach { c -> CxCard { CxText("${c.cxString("code")} • $${c.cxString("amount")}", 11f, 900); CxText(c.cxString("status"), 9f, 500, CX_MUTED) } } }
        }
        if (error.isNotBlank()) CxText(error, 10f, 700, if (error.startsWith("تم") || error.startsWith("كود البطاقة")) CX_GREEN else CX_ROSE)
    }
}

@Composable
fun NativeSecurityScreen(onNavigate: (String) -> Unit) {
    var sessions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var history by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var prefs by remember { mutableStateOf(JSONObject()) }
    var pin by remember { mutableStateOf("") }; var daily by remember { mutableStateOf("") }; var monthly by remember { mutableStateOf("") }; var currentPwd by remember { mutableStateOf("") }; var newPwd by remember { mutableStateOf("") }; var confirmPwd by remember { mutableStateOf("") }; var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { sessions = Api.getArray("/api/sessions").cxObjects(); history = Api.getArray("/api/login-history").cxObjects(); prefs = Api.getJson("/api/preferences"); daily = prefs.cxString("dailySpendLimit"); monthly = prefs.cxString("monthlySpendLimit") } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الأمان"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(15_000); runCatching { sessions = Api.getArray("/api/sessions").cxObjects() } } }
    CxFrame("/security", "الأمان", "حماية حسابك وأجهزتك", onNavigate, "/account") {
        CxCard { CxText("تغيير كلمة المرور", 13f, 900); CxInput(currentPwd, { currentPwd = it }, "كلمة المرور الحالية"); CxInput(newPwd, { newPwd = it }, "كلمة المرور الجديدة"); CxInput(confirmPwd, { confirmPwd = it }, "تأكيد كلمة المرور الجديدة"); CxButton("تغيير كلمة المرور", Modifier.fillMaxWidth(), enabled = currentPwd.isNotBlank() && newPwd.length >= 4 && newPwd == confirmPwd) { scope.launch { runCatching { Api.postJson("/api/account/change-password", JSONObject().put("currentPassword", currentPwd).put("newPassword", newPwd)); currentPwd = ""; newPwd = ""; confirmPwd = ""; error = "تم تغيير كلمة المرور" }.onFailure { error = it.message ?: "تعذر تغيير كلمة المرور" } } } }
        CxCard { CxText("رقم PIN", 13f, 900); CxText(if (prefs.optBoolean("hasPin")) "PIN مفعّل" else "لا يوجد PIN", 10f, 700, CX_MUTED); CxInput(pin, { pin = it.filter(Char::isDigit).take(6) }, "4 إلى 6 أرقام"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CxButton("حفظ PIN", Modifier.weight(1f), enabled = pin.length in 4..6) { scope.launch { runCatching { Api.postJson("/api/security/pin", JSONObject().put("pin", pin)); pin = ""; load() }.onFailure { error = it.message ?: "تعذر الحفظ" } } }; CxButton("تعطيل", Modifier.weight(1f), enabled = prefs.optBoolean("hasPin")) { scope.launch { runCatching { Api.delete("/api/security/pin"); load() }.onFailure { error = it.message ?: "تعذر التعطيل" } } } } }
        CxCard { CxText("حدود الإنفاق", 13f, 900); CxInput(daily, { daily = it }, "الحد اليومي بالدولار"); CxInput(monthly, { monthly = it }, "الحد الشهري بالدولار"); CxButton("حفظ الحدود", Modifier.fillMaxWidth()) { scope.launch { runCatching { Api.postJson("/api/security/limits", JSONObject().put("daily", daily).put("monthly", monthly)); error = "تم تحديث الحدود"; load() }.onFailure { error = it.message ?: "تعذر الحفظ" } } } }
        CxCard { CxText("الإشعارات", 13f, 900); listOf("notifyOrders" to "إشعارات الطلبات", "notifyPromos" to "العروض الترويجية", "notifyDeposits" to "إشعارات الإيداع").forEach { (key, label) -> Row(Modifier.fillMaxWidth().clickable { scope.launch { runCatching { Api.postJson("/api/preferences", JSONObject().put(key, !prefs.optBoolean(key))); load() } } }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { CxText(label, 11f, 700); CxText(if (prefs.optBoolean(key, true)) "مفعّل" else "متوقف", 10f, 900, CX_PINK_DARK) } } }
        CxText("الأجهزة والجلسات النشطة", 14f, 900, CX_PINK_DARK)
        sessions.forEach { s -> CxCard { CxText(s.cxString("userAgent", "جهاز غير معروف"), 10f, 700); CxText("${s.cxString("ip")} • ${s.cxString("lastSeenAt")}", 9f, 500, CX_MUTED); CxButton(if (s.optBoolean("current")) "الجلسة الحالية" else "إنهاء الجلسة", Modifier.fillMaxWidth(), enabled = !s.optBoolean("current")) { scope.launch { runCatching { Api.delete("/api/sessions/${s.cxString("id")}"); load() }.onFailure { error = it.message ?: "تعذر إنهاء الجلسة" } } } } }
        CxText("سجل تسجيل الدخول", 14f, 900, CX_PINK_DARK)
        history.forEach { h -> CxCard { CxText("${h.cxString("event")} • ${if (h.optBoolean("ok")) "ناجح" else "فاشل"}", 10f, 800); CxText("${h.cxString("ip")} • ${h.cxString("createdAt")}", 9f, 500, CX_MUTED) } }
        if (error.isNotBlank()) CxText(error, 10f, 700, if (error.startsWith("تم")) CX_GREEN else CX_ROSE)
    }
}

@Composable
fun NativeReferralsScreen(onNavigate: (String) -> Unit) {
    var me by remember { mutableStateOf(JSONObject()) }; var earnings by remember { mutableStateOf(JSONObject()) }; var leaderboard by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var error by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current; val scope = rememberCoroutineScope(); val context = LocalContext.current
    suspend fun load() { try { me = Api.getJson("/api/referrals/me"); earnings = Api.getJson("/api/referrals/earnings"); leaderboard = Api.getArray("/api/referrals/leaderboard").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الإحالات"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(30_000); runCatching { me = Api.getJson("/api/referrals/me"); earnings = Api.getJson("/api/referrals/earnings") } } }
    val link = "https://ovelinmall.com/register?ref=${me.cxString("referralCode")}"
    CxFrame("/referrals", "نظام الإحالات", "ادعُ أصدقاءك واربح عمولة", onNavigate, "/account") {
        CxCard { CxText("رابط دعوتك", 11f, 800, Color.White); CxText(link, 10f, 700, Color.White); CxButton("نسخ رابط الدعوة", Modifier.fillMaxWidth()) { clipboard.setText(AnnotatedString(link)); android.widget.Toast.makeText(context, "تم نسخ الرابط", android.widget.Toast.LENGTH_SHORT).show() } }
        CxCard { CxText("إحصائيات الإحالة", 13f, 900); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf("المستخدمون" to me.optInt("totalReferrals").toString(), "إجمالي الأرباح" to "${me.cxString("totalEarned", "0")} USD", "العمولة" to "${me.cxString("commissionPct", "5")}%").forEach { (t, v) -> Column { CxText(t, 9f, 500, CX_MUTED); CxText(v, 13f, 900, CX_PINK_DARK) } } } }
        CxCard { CxText("الأرباح", 13f, 900); CxText("هذا الشهر: ${earnings.cxString("thisMonth", "0")} USD", 11f, 800); CxText("الشهر السابق: ${earnings.cxString("lastMonth", "0")} USD", 10f, 600, CX_MUTED); CxText("كل الأرباح: ${earnings.cxString("allTime", me.cxString("totalEarned", "0"))} USD", 10f, 600, CX_MUTED) }
        CxText("الأصدقاء الذين انضموا", 13f, 900, CX_PINK_DARK)
        (me.optJSONArray("referrals")?.cxObjects() ?: emptyList()).forEach { u -> CxCard { CxText(u.cxString("username"), 11f, 900); CxText("${u.cxString("earned")} USD • ${u.cxString("joinedAt")}", 9f, 500, CX_MUTED) } }
        CxText("أفضل المسوقين", 13f, 900, CX_PINK_DARK)
        leaderboard.forEachIndexed { i, u -> CxCard { CxText("${i + 1}. ${u.cxString("username")}", 11f, 900); CxText("${u.optInt("count")} إحالة • ${u.cxString("earned")} USD", 9f, 500, CX_MUTED) } }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeGoogleCallbackScreen(route: String, onNavigate: (String) -> Unit) {
    var message by remember { mutableStateOf("جارٍ تأكيد تسجيل الدخول عبر Google…") }
    LaunchedEffect(route) {
        val code = route.substringAfter("code=", "").substringBefore('&').substringBefore('#')
        if (code.isNotBlank()) {
            runCatching { Api.postJson("/api/auth/google", JSONObject().put("code", Uri.decode(code))) }
                .onFailure { message = it.message ?: "تعذر إكمال تسجيل الدخول" }
        }
        delay(350)
        onNavigate("/")
    }
    Box(Modifier.fillMaxSize().background(CX_BG), contentAlignment = Alignment.Center) { CxText(message, 13f, 800, CX_PINK_DARK) }
}

@Composable
fun NativeNotFoundScreen(onNavigate: (String) -> Unit) {
    CxFrame("/not-found", "الصفحة غير موجودة", "الرابط المطلوب غير متاح", onNavigate) { CxButton("العودة للرئيسية", Modifier.fillMaxWidth()) { onNavigate("/") } }
}

@Composable
fun NativeAccountScreen(onNavigate: (String) -> Unit) {
    var dashboard by remember { mutableStateOf(JSONObject()) }; var activity by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { dashboard = Api.getJson("/api/account/dashboard"); activity = Api.getArray("/api/account/activity").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الحساب"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(30_000); runCatching { dashboard = Api.getJson("/api/account/dashboard"); activity = Api.getArray("/api/account/activity").cxObjects() } } }
    val user = dashboard.optJSONObject("user") ?: JSONObject(); val wallet = dashboard.optJSONObject("wallet") ?: JSONObject(); val refs = dashboard.optJSONObject("referralStats") ?: JSONObject()
    CxFrame("/account", "حسابي", "إدارة حسابك وعضويتك ونشاطك", onNavigate) {
        CxCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val avatar = user.cxString("avatarUrl")
                if (avatar.isNotBlank()) AsyncImage(model = avatar, contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape)) else Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFFCE7F3)), contentAlignment = Alignment.Center) { CxText(user.cxString("username").take(1).uppercase(), 24f, 900, CX_PINK_DARK) }
                Column(Modifier.weight(1f)) { CxText(user.cxString("username", "مستخدم OVELIN"), 16f, 900); CxText(user.cxString("email"), 9f, 500, CX_MUTED); CxText("عضوية ${wallet.cxString("vipLevel", user.cxString("vipLevel", "عادية"))}", 10f, 800, CX_PINK_DARK) }
            }
        }
        CxCard { CxText("المحفظة", 12f, 800, CX_MUTED); CxText("$${wallet.cxString("balance", user.cxString("balance", "0.00"))} USD", 25f, 900, CX_PINK_DARK); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText("إجمالي الإنفاق: $${wallet.cxString("totalSpent", "0")}", 9f, 600, CX_MUTED); CxText("كاش باك: $${wallet.cxString("cashbackBalance", "0")}", 9f, 600, CX_MUTED) }; CxButton("فتح المحفظة", Modifier.fillMaxWidth()) { onNavigate("/wallet") } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الطلبات" to "/orders", "الإحالات" to "/referrals", "الأكواد" to "/my-codes").forEach { (label, path) -> CxButton(label, Modifier.weight(1f)) { onNavigate(path) } }
        }
        CxText("الخدمات والحساب", 14f, 900, CX_PINK_DARK)
        listOf("الدعم الفني" to "/support", "التحويلات والهدايا" to "/transfers", "الأمان" to "/security", "الإشعارات" to "/notifications", "قائمة المفضلة" to "/wishlist", "صالة PRIME" to "/lounge", "بطاقات الهدايا" to "/gift-cards", "مركز المساعدة" to "/help", "واجهة المطورين" to "/developer-api").forEach { (label, path) -> CxCard(Modifier.clickable { onNavigate(path) }) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText(label, 11f, 800); CxText("‹", 18f, 900, CX_PINK) } } }
        CxCard { CxText("إحصائيات الإحالة", 12f, 800); CxText("${refs.optInt("count")} مستخدم • ${refs.cxString("earned", "0")} USD أرباح", 10f, 600, CX_MUTED); CxText("إشعارات غير مقروءة: ${dashboard.optInt("unreadNotifications")}", 10f, 700, CX_PINK_DARK) }
        CxText("آخر النشاطات", 14f, 900, CX_PINK_DARK)
        activity.take(8).forEach { a -> CxCard { CxText(a.cxString("title"), 11f, 800); CxText(a.cxString("description"), 9f, 500, CX_MUTED); CxText("${a.cxString("amount")} USD • ${a.cxString("createdAt")}", 9f, 600, CX_PINK_DARK) } }
        CxButton("تسجيل الخروج", Modifier.fillMaxWidth()) { scope.launch { runCatching { Api.postJson("/api/auth/logout", JSONObject()) }; onNavigate("/login") } }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeOrdersScreen(onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var tab by remember { mutableStateOf("all") }; var search by remember { mutableStateOf("") }; var selected by remember { mutableStateOf<JSONObject?>(null) }; var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() { try { rows = Api.getArray("/api/orders/me").cxObjects(); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل الطلبات"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(5_000); runCatching { rows = Api.getArray("/api/orders/me").cxObjects() } } }
    val visible = rows.filter { (tab == "all" || it.cxString("status") == tab) && (search.isBlank() || listOf(it.optInt("id").toString(), it.cxString("productName"), it.cxString("targetInfo")).any { v -> v.contains(search, true) }) }
    CxFrame("/orders", "طلباتي", "متابعة الطلبات وتفاصيل التنفيذ", onNavigate, "/account") {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("all" to "الكل", "pending" to "قيد الانتظار", "processing" to "قيد التنفيذ", "completed" to "مكتمل", "cancelled" to "ملغي").forEach { (id, label) -> CxText(label, 9f, 800, if (tab == id) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (tab == id) CX_PINK else Color.White).clickable { tab = id }.padding(horizontal = 11.dp, vertical = 8.dp)) } }
        CxInput(search, { search = it }, "ابحث برقم الطلب أو المنتج أو الهدف")
        CxText("${visible.size} طلب", 10f, 700, CX_MUTED)
        visible.forEach { o ->
            CxCard(Modifier.clickable { selected = o }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText("طلب #${o.optInt("id")}", 11f, 900); CxText(o.cxString("status"), 9f, 800, when (o.cxString("status")) { "completed" -> CX_GREEN; "pending" -> Color(0xFFD97706); else -> CX_PINK_DARK }) }
                CxText(o.cxString("productName"), 13f, 900)
                CxText("${o.cxString("quantity")} • ${o.cxString("targetInfo")}", 9f, 500, CX_MUTED)
                CxText("$${o.cxString("finalPrice", o.cxString("price"))} USD • ${o.cxString("createdAt")}", 10f, 800, CX_PINK_DARK)
                CxText("عرض التفاصيل", 9f, 800, CX_PINK)
            }
        }
        if (visible.isEmpty() && error.isBlank()) CxCard { CxText("لا توجد طلبات في هذا القسم", 11f, 700, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center); CxButton("تصفح الخدمات", Modifier.fillMaxWidth()) { onNavigate("/categories") } }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
    selected?.let { o ->
        val id = o.optInt("id")
        Dialog(onDismissRequest = { selected = null }) {
            var detail by remember(id) { mutableStateOf(o) }
            var detailError by remember { mutableStateOf("") }
            LaunchedEffect(id) { runCatching { detail = Api.getJson("/api/orders/$id") }.onFailure { detailError = it.message ?: "تعذر جلب التفاصيل" } }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CX_BG).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CxText("تفاصيل الطلب #$id", 16f, 900)
                listOf("المنتج" to detail.cxString("productName"), "الحالة" to detail.cxString("status"), "الهدف" to detail.cxString("targetInfo"), "الكمية" to detail.cxString("quantity"), "السعر" to "$${detail.cxString("finalPrice")} USD", "تاريخ الإنشاء" to detail.cxString("createdAt")).forEach { (k, v) -> CxText("$k: $v", 10f, 600) }
                detail.optJSONArray("events")?.cxObjects()?.forEach { ev -> CxText("• ${ev.cxString("status")} — ${ev.cxString("message")}", 9f, 500, CX_MUTED) }
                if (detail.cxString("status") == "pending") CxButton("إلغاء الطلب", Modifier.fillMaxWidth()) { scope.launch { runCatching { Api.postJson("/api/orders/$id/cancel", JSONObject()); load(); selected = null }.onFailure { detailError = it.message ?: "تعذر الإلغاء" } } }
                CxButton("إعادة الطلب", Modifier.fillMaxWidth()) { scope.launch { runCatching { Api.postJson("/api/orders/$id/reorder", JSONObject()); load(); selected = null; onNavigate("/orders") }.onFailure { detailError = it.message ?: "تعذر إعادة الطلب" } } }
                if (detailError.isNotBlank()) CxText(detailError, 9f, 700, CX_ROSE)
                CxButton("إغلاق", Modifier.fillMaxWidth()) { selected = null }
            }
        }
    }
}

@Composable
fun NativeSupportListScreen(onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<JSONObject>>(emptyList()) }; var counts by remember { mutableStateOf(JSONObject()) }; var tab by remember { mutableStateOf("all") }; var error by remember { mutableStateOf("") }
    suspend fun load() { try { rows = Api.getArray("/api/support/tickets").cxObjects(); counts = Api.getJson("/api/support/unread-count"); error = "" } catch (e: Throwable) { error = e.message ?: "تعذر تحميل التذاكر"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") } }
    LaunchedEffect(Unit) { load(); while (true) { delay(8_000); runCatching { rows = Api.getArray("/api/support/tickets").cxObjects(); counts = Api.getJson("/api/support/unread-count") } } }
    val visible = rows.filter { tab == "all" || it.cxString("status") == tab }
    CxFrame("/support", "الدعم الفني", "نحن هنا لمساعدتك", onNavigate, "/account") {
        CxCard { CxText("${counts.optInt("totalCount")} تذكرة • ${counts.optInt("count")} رد غير مقروء", 11f, 800, CX_PINK_DARK); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText("مفتوحة ${counts.optInt("openCount")}", 9f, 600); CxText("بانتظارك ${counts.optInt("waitingUserCount")}", 9f, 600); CxText("محلولة ${counts.optInt("resolvedCount")}", 9f, 600) } }
        CxButton("+ إنشاء تذكرة جديدة", Modifier.fillMaxWidth()) { onNavigate("/support/new") }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("all" to "الكل", "open" to "مفتوحة", "waiting_user" to "بانتظار ردك", "resolved" to "تم الحل", "closed" to "مغلقة").forEach { (id, label) -> CxText(label, 9f, 800, if (tab == id) Color.White else CX_PINK_DARK, Modifier.clip(CircleShape).background(if (tab == id) CX_PINK else Color.White).clickable { tab = id }.padding(horizontal = 10.dp, vertical = 8.dp)) } }
        visible.forEach { t -> CxCard(Modifier.clickable { onNavigate("/support/${t.optInt("id")}") }) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { CxText("#${t.optInt("id")} • ${t.cxString("subject")}", 11f, 900, modifier = Modifier.weight(1f)); CxText(t.cxString("status"), 9f, 800, CX_PINK_DARK) }; CxText("${t.cxString("category")} • ${t.cxString("updatedAt")}", 9f, 500, CX_MUTED); if (t.optInt("unreadForUser") > 0) CxText("${t.optInt("unreadForUser")} رسالة جديدة", 9f, 800, CX_PINK) } }
        if (visible.isEmpty() && error.isBlank()) CxCard { CxText("لا توجد تذاكر دعم", 11f, 600, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center) }
        if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
    }
}

@Composable
fun NativeCartScreen(onNavigate: (String) -> Unit) {
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var coupon by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busyId by remember { mutableStateOf<Int?>(null) }
    var checkoutBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    suspend fun load() {
        loading = true
        try {
            items = Api.getArray("/api/cart").cxObjects()
            items.firstOrNull { it.cxString("recoveryCouponCode").isNotBlank() }?.let { recovered ->
                if (coupon.isBlank()) coupon = recovered.cxString("recoveryCouponCode").uppercase(Locale.ROOT)
            }
            error = ""
        } catch (e: Throwable) {
            error = e.message ?: "تعذر تحميل السلة"
            if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
        } finally { loading = false }
    }
    LaunchedEffect(Unit) { load() }
    val total = items.sumOf { it.cxNum("price") * it.optInt("qty", 1).coerceAtLeast(1) }
    CxFrame("/cart", "سلة التسوق", "راجع خدماتك قبل تأكيد الطلب", onNavigate, "/categories") {
        if (loading) CxCard { CxText("جاري تحميل السلة…", 12f, 700, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center) }
        if (error.isNotBlank()) {
            CxCard {
                CxText("تعذر الوصول إلى السلة", 14f, 900, CX_ROSE)
                CxText(error, 10f, 600, CX_MUTED)
                CxButton("إعادة المحاولة", Modifier.fillMaxWidth()) { scope.launch { load() } }
                CxText("ملاحظة تقنية: واجهة الموقع تستخدم /api/cart و/api/cart/checkout، لكن تعريف هذه المسارات غير موجود في نسخة Backend المرفقة؛ لذلك لن ننشئ سلة بديلة محلية أو نعتبر العملية ناجحة دون رد الخادم.", 9f, 500, CX_MUTED)
            }
        }
        if (!loading && error.isBlank() && items.isEmpty()) {
            CxCard {
                CxText("🛒", 40f, 400, CX_PINK, Modifier.fillMaxWidth(), TextAlign.Center)
                CxText("سلتك فارغة", 16f, 900, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                CxText("أضف الخدمات التي تحتاجها من صفحات الألعاب والاشتراكات.", 10f, 500, CX_MUTED, Modifier.fillMaxWidth(), TextAlign.Center)
                CxButton("تصفح الخدمات", Modifier.fillMaxWidth()) { onNavigate("/categories") }
            }
        }
        items.forEach { item ->
            val itemId = item.optInt("id")
            CxCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val img = item.cxString("imageUrl")
                    if (img.isNotBlank()) AsyncImage(model = if (img.startsWith("http")) img else Api.BASE + if (img.startsWith("/")) img else "/$img", contentDescription = null, modifier = Modifier.size(68.dp).clip(RoundedCornerShape(15.dp)))
                    else Box(Modifier.size(68.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFFCE7F3)), contentAlignment = Alignment.Center) { CxText("📦", 27f) }
                    Column(Modifier.weight(1f)) {
                        CxText(item.cxString("productName", "خدمة OVELIN"), 12f, 900)
                        CxText(item.cxString("targetInfo"), 9f, 500, CX_MUTED, maxLines = 2)
                        CxText("$${String.format(Locale.US, "%.2f", item.cxNum("price"))} × ${item.optInt("qty", 1)}", 11f, 900, CX_PINK_DARK)
                    }
                    CxText(if (busyId == itemId) "…" else "حذف", 10f, 900, CX_ROSE, Modifier.clickable(enabled = busyId == null && !checkoutBusy) {
                        scope.launch {
                            busyId = itemId; error = ""; info = ""
                            try { Api.delete("/api/cart/$itemId"); items = Api.getArray("/api/cart").cxObjects() }
                            catch (e: Throwable) { error = e.message ?: "تعذر حذف العنصر"; if ((e as? Api.ApiException)?.status == 401) onNavigate("/login") }
                            busyId = null
                        }
                    }.padding(8.dp))
                }
            }
        }
        if (items.isNotEmpty()) {
            CxCard {
                CxText("كود الخصم", 12f, 900)
                CxInput(coupon, { coupon = it.uppercase(Locale.ROOT) }, "أدخل كود الخصم")
                CxText("الإجمالي قبل الخصم", 10f, 600, CX_MUTED)
                CxText("$${String.format(Locale.US, "%.2f", total)} USD", 22f, 900, CX_PINK_DARK)
                CxButton(if (checkoutBusy) "جاري تأكيد الطلب…" else "تأكيد الطلب", Modifier.fillMaxWidth(), enabled = !checkoutBusy && busyId == null) {
                    scope.launch {
                        checkoutBusy = true; error = ""; info = ""
                        try {
                            val body = JSONObject(); if (coupon.isNotBlank()) body.put("couponCode", coupon.trim())
                            val result = Api.postJson("/api/cart/checkout", body)
                            val orders = result.optJSONArray("orders")
                            info = "تم إنشاء ${orders?.length() ?: 0} طلب بنجاح"
                            onNavigate("/orders")
                        } catch (e: Throwable) {
                            error = e.message ?: "تعذر تأكيد الطلب"
                            if ((e as? Api.ApiException)?.status == 401) onNavigate("/login")
                        }
                        checkoutBusy = false
                    }
                }
                if (error.isNotBlank()) CxText(error, 10f, 700, CX_ROSE)
                if (info.isNotBlank()) CxText(info, 10f, 700, CX_GREEN)
                CxText("يُخصم المبلغ من رصيد المحفظة عند تنفيذ التأكيد من الخادم.", 9f, 500, CX_MUTED)
            }
        }
    }
}
