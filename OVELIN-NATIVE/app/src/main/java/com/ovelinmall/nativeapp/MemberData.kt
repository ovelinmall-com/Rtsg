package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() }
private fun <R> JSONArray.items(f: (JSONObject) -> R): List<R> = List(length()) { f(getJSONObject(it)) }

private fun ticket(o: JSONObject) = Ticket(
    o.getInt("id"), o.optString("subject"), o.optString("category"), o.optString("status"), o.optString("priority"),
    o.optInt("unreadForUser"), o.optString("updatedAt"), o.str("aiSentiment"), if (o.isNull("csat")) null else o.optInt("csat")
)

@Composable
private fun toaster(): (String) -> Unit {
    val context = LocalContext.current
    return { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show() }
}

@Composable
fun RegisterRoute(onNavigate: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    RegisterScreen(onNavigate, busy, error) { username, email, password ->
        if (!busy) {
            busy = true; error = null
            scope.launch {
                error = Session.send("/api/auth/register", JSONObject().put("username", username.trim()).put("email", email.trim()).put("password", password))
                if (error == null) {
                    Session.refresh()
                    onNavigate(if (Session.user != null) "/account" else "/login")
                }
                busy = false
            }
        }
    }
}

@Composable
fun SupportRoute(onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val toast = toaster()
    var tickets by remember { mutableStateOf<List<Ticket>?>(null) }
    LaunchedEffect(Unit) {
        runCatching { JSONArray(Session.get("/api/support/tickets")).items(::ticket) }
            .onSuccess { tickets = it }.onFailure { toast("تعذر تحميل التذاكر") }
    }
    val list = tickets
    SupportScreen(onNavigate, list, list?.let { l ->
        TicketCounts(
            openCount = l.count { it.status == "open" }, waitingUserCount = l.count { it.status == "waiting_user" },
            urgentCount = l.count { it.priority == "urgent" }, resolvedCount = l.count { it.status == "resolved" }, totalCount = l.size
        )
    })
}

@Composable
fun SupportNewRoute(onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    SupportNewScreen(onNavigate, pending, error) { subject, category, message ->
        if (!pending) {
            pending = true; error = null
            scope.launch {
                error = Session.send("/api/support/tickets", JSONObject().put("subject", subject).put("category", category).put("message", message))
                pending = false
                if (error == null) onNavigate("/support")
            }
        }
    }
}

@Composable
fun SupportDetailRoute(id: Int, onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val scope = rememberCoroutineScope()
    val toast = toaster()
    val context = LocalContext.current
    var head by remember { mutableStateOf<Ticket?>(null) }
    var messages by remember { mutableStateOf<List<TicketMessage>>(emptyList()) }
    var missing by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(id, reload) {
        while (true) {
            runCatching { JSONObject(Session.get("/api/support/tickets/$id")) }.onSuccess { o ->
                head = ticket(o.getJSONObject("ticket"))
                messages = o.getJSONArray("messages").items { m ->
                    TicketMessage(m.getInt("id"), m.optString("sender"), m.optString("authorName"), m.optString("body"),
                        m.optString("createdAt"), m.optBoolean("isAiGenerated"), m.str("attachmentUrl"))
                }
            }.onFailure { if (it.message == "HTTP 404") missing = true }
            delay(8_000)
        }
    }
    fun post(path: String, body: JSONObject, done: () -> Unit) {
        if (sending) return
        sending = true
        scope.launch {
            val error = Session.send(path, body)
            sending = false
            if (error == null) { done(); reload++ } else toast(error)
        }
    }
    SupportDetailScreen(
        id, onNavigate, ticket = head, messages = messages, notFound = missing, sending = sending,
        onSend = { text, sent -> post("/api/support/tickets/$id/messages", JSONObject().put("body", text), sent) },
        onAttach = { file, caption ->
            if (!sending) {
                sending = true
                scope.launch {
                    val url = runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { attachmentDataUrl(context, file) } }.getOrNull()
                    val error = if (url == null) "الملف كبير جداً أو تعذر قراءته (الحد ~1MB)"
                        else Session.send("/api/support/tickets/$id/attach", JSONObject().put("dataUrl", url).put("caption", caption ?: ""))
                    sending = false
                    if (error == null) reload++ else toast(error)
                }
            }
        },
        onClose = { closed -> post("/api/support/tickets/$id/close", JSONObject(), closed) },
        onCsat = { score, comment, sent -> post("/api/support/tickets/$id/csat", JSONObject().put("score", score).put("comment", comment), sent) }
    )
}

@Composable
fun NotificationsRoute(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    val scope = rememberCoroutineScope()
    val toast = toaster()
    var list by remember { mutableStateOf<List<Notice>?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        runCatching {
            JSONArray(Session.get("/api/notifications")).items {
                Notice(it.getInt("id"), it.optString("title"), it.optString("message"), it.optString("createdAt").take(10), it.optBoolean("isRead"), it.str("link"))
            }
        }.onSuccess { list = it }.onFailure { toast("تعذر تحميل الإشعارات") }
    }
    val all = list
    if (all == null || all.isEmpty()) { NotificationsScreen(onNavigate, onBack); return }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        PageHeader("الإشعارات", "${all.count { !it.isRead }} غير مقروء", onBack, light = true)
        T("تعليم الكل كمقروء", 12f, 700, Color(0xFFDB2777), Modifier.clickable {
            scope.launch { Session.send("/api/notifications/read-all", JSONObject())?.let(toast); reload++ }
        }.padding(horizontal = 20.dp, vertical = 8.dp))
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(all.size) { i ->
                val n = all[i]
                Column(Modifier.fillMaxWidth().background(if (n.isRead) Color.White else Color(0xFFFDF2F8), RoundedCornerShape(16.dp))
                    .clickable {
                        scope.launch { Session.send("/api/notifications/${n.id}/read", JSONObject()); reload++ }
                        n.link?.let(onNavigate)
                    }.padding(12.dp)) {
                    T(n.title, 13f, 800, Color(0xFF831843))
                    T(n.message, 12f, 400, Color(0xFF8A5C73))
                    T(n.date, 10f, 400, Color(0xFFF472B6))
                }
            }
        }
    }
}
