package com.ovelinmall.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject

private val Pink = Color(0xFFDB2777)
private val Deep = Color(0xFF831843)
private val Gray = Color(0xFF71717A)
private val Box24 = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))

private fun JSONObject.text(k: String) = if (isNull(k)) "" else optString(k)
private fun JSONObject.image() = text("imageUrl").let { if (it.startsWith("/")) Api.BASE + it else it }
private fun JSONObject.tags() = optJSONArray("tags")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

private fun timeAgo(s: String): String {
    val t = runCatching { java.time.Instant.parse(s) }.getOrNull() ?: return ""
    val d = (System.currentTimeMillis() - t.toEpochMilli()) / 1000
    return when {
        d < 60 -> "منذ لحظات"
        d < 3600 -> "منذ ${d / 60} دقيقة"
        d < 86400 -> "منذ ${d / 3600} ساعة"
        d < 2592000 -> "منذ ${d / 86400} يوم"
        else -> java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy", java.util.Locale("ar", "EG")).withZone(java.time.ZoneId.systemDefault()).format(t)
    }
}

@Composable
private fun Meta(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) { Lucide(icon, 10.dp, Gray); T(text, 10f, 400, Gray) }
}

@Composable
private fun Chip(text: String, color: Color = Pink, back: Color = Color(0xFFFDF2F8)) {
    T(text, 10f, 700, color, Modifier.background(back, CircleShape).padding(8.dp, 2.dp))
}

/** pages/posts.tsx (signed-out: reactions and comments are read only) */
@Composable
fun PostsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }
    var selected by remember { mutableStateOf<JSONObject?>(null) }
    val posts by produceState<List<JSONObject>?>(null) { value = runCatching { JSONArray(Api.text("/api/posts")).objects() }.getOrDefault(emptyList()) }
    val scroll = rememberScrollState()
    LaunchedEffect(selected) { scroll.scrollTo(0) }
    BackHandler(enabled = selected != null) { selected = null }
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 128.dp)) {
            PageHeader("المنشورات", "أخبار وتحديثات OVELIN MALL", onBack)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val post = selected
                if (post != null) PostDetail(post, onNavigate) { selected = null }
                else {
                    BasicTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null),
                        decorationBox = { inner ->
                            Row(Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp, 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                Lucide("search", 16.dp, Color(0xFFF472B6))
                                Box { if (search.isEmpty()) T("ابحث في المنشورات...", 14f, 400, Color(0xFFF9A8D4)); inner() }
                            }
                        })
                    val all = posts.orEmpty()
                    val cats = listOf("الكل") + all.map { it.text("category") }.distinct()
                    if (cats.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                        for (c in cats) Box(Modifier.clip(CircleShape).clickable { category = c }) {
                            Chip(c, if (category == c) Color.White else Pink, if (category == c) Pink else Color.White)
                        }
                    }
                    val q = search.lowercase()
                    val shown = all.filter { p ->
                        (category == "الكل" || p.text("category") == category) &&
                            (q.isEmpty() || p.text("title").lowercase().contains(q) || p.text("summary").lowercase().contains(q) || p.tags().any { it.lowercase().contains(q) })
                    }
                    if (posts == null) T("...", 24f, 700, Pink, Modifier.fillMaxWidth().padding(vertical = 64.dp), align = TextAlign.Center)
                    else if (shown.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 80.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Lucide("newspaper", 32.dp, Color(0xFFF472B6))
                        T("لا توجد منشورات", 16f, 700, Color.White)
                        T(if (search.isNotEmpty()) "لا نتائج لبحثك، جرّب كلمة أخرى" else "لم يُنشر أي منشور بعد", 12f, 400, Th.OnSurfaceMuted)
                    } else for (p in shown) Column(Box24.clip(RoundedCornerShape(24.dp)).clickable { selected = p }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (p.optBoolean("pinned")) Chip("📌 مثبّت")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                T(p.text("title"), 14f, 800, Deep, maxLines = 2)
                                if (p.text("summary").isNotEmpty()) T(p.text("summary"), 11f, 400, Gray, Modifier.padding(top = 4.dp), maxLines = 2)
                            }
                            Lucide("chevron-left", 16.dp, Color(0xFFF472B6))
                        }
                        if (p.image().isNotEmpty()) AsyncImage(p.image(), p.text("title"), Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Chip(p.text("category"))
                            for (t in p.tags().take(2)) T(t, 9f, 500, Color(0xFFE11D48))
                            Spacer(Modifier.weight(1f))
                            Meta("eye", p.optInt("views").toString())
                            Meta("clock", timeAgo(p.text("createdAt")))
                        }
                    }
                }
            }
        }
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun PostDetail(post: JSONObject, onNavigate: (String) -> Unit, onClose: () -> Unit) {
    val id = post.optInt("id")
    val reactions by produceState<JSONObject?>(null, id) { runCatching { JSONObject(Api.text("/api/posts/$id/reactions")) }.onSuccess { value = it } }
    val comments by produceState(emptyList<JSONObject>(), id) { runCatching { JSONArray(Api.text("/api/posts/$id/comments")).objects() }.onSuccess { value = it } }
    Row(Modifier.clickable(onClick = onClose), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Lucide("chevron-right", 16.dp, Pink); T("العودة للمنشورات", 14f, 700, Pink)
    }
    Column(Box24.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (post.optBoolean("pinned")) Chip("📌 مثبّت")
        T(post.text("title"), 18f, 800, Deep, lh = 1.375f)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip(post.text("category")); Meta("eye", "${post.optInt("views")} مشاهدة"); Meta("clock", timeAgo(post.text("createdAt")))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp)) { for (t in post.tags()) Chip("#$t", Color(0xFFE11D48)) }
        if (post.text("summary").isNotEmpty()) T(post.text("summary"), 14f, 600, Color(0xFF9D174D))
        val body = post.text("body").replace(Regex("<br\\s*/?>"), "\n").replace(Regex("<[^>]+>"), "")
        if (body.isNotEmpty()) T(body, 13f, 400, Color(0xFF1F2937), lh = 2f)
        if (post.image().isNotEmpty()) AsyncImage(post.image(), post.text("title"), Modifier.fillMaxWidth().heightIn(max = 256.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            T("♡ ${reactions?.optInt("likesCount") ?: 0} إعجاب", 12f, 700, Gray)
            T("💬 ${reactions?.optInt("commentsCount") ?: comments.size} تعليق", 12f, 700, Gray)
        }
    }
    Column(Box24.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        T("التعليقات", 14f, 800, Deep)
        if (comments.isEmpty()) T("لا توجد تعليقات بعد — كن أول من يعلّق!", 12f, 400, Gray, Modifier.fillMaxWidth().padding(vertical = 24.dp), align = TextAlign.Center)
        val top = comments.filter { it.isNull("parentId") }
        for (c in top) for (r in listOf(c) + comments.filter { !it.isNull("parentId") && it.optInt("parentId") == c.optInt("id") })
            Row(Modifier.padding(start = if (r === c) 0.dp else 16.dp), Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(28.dp).background(Color(0xFFEC4899), CircleShape), contentAlignment = Alignment.Center) { T(r.text("username").take(1).uppercase().ifEmpty { "؟" }, 10f, 900, Color.White) }
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { T(r.text("username"), 11f, 800, Deep); T(timeAgo(r.text("createdAt")), 9f, 400, Gray) }
                    T(r.text("body"), 12f, 400, Color(0xFF1F2937))
                }
            }
        T("سجّل دخولك للتعليق والتفاعل", 11f, 700, Pink, Modifier.fillMaxWidth().background(Color(0xFFFDF2F8), RoundedCornerShape(16.dp)).clickable { onNavigate("/login") }.padding(vertical = 12.dp), align = TextAlign.Center)
    }
}
