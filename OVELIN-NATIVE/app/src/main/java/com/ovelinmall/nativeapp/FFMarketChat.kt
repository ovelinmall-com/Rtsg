package com.ovelinmall.nativeapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

private val CPINK = Color(0xFFDC2626)
private val CPINK2 = Color(0xFFEF4444)
private val CINK = Color(0xFF111827)
private val CMUTED = Color(0xFF6B7280)
private val BLUE = Color(0xFF1D9BF0)      // verified badge
private val TICK_READ = Color(0xFF38BDF8)
private val CHAT_BG = Color(0xFFFBF5F5)

private fun timeText(t: Long) = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(t))
private fun durText(ms: Long): String { val s = (ms / 1000).toInt(); return "%d:%02d".format(s / 60, s % 60) }

/** the official support name with the blue verification badge */
@Composable
private fun SupportName(size: Float, color: Color = CINK) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        T(SUPPORT_NAME, size, 800, color)
        Lucide("badge-check", (size + 3f).dp, BLUE, fill = BLUE.copy(alpha = 0.15f))
    }
}

// ───────────────────────────── voice ─────────────────────────────

private class VoiceRecorder(val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var startAt = 0L
    private val amps = mutableListOf<Float>()

    /** called every ~80ms while recording: real microphone level 0..1 */
    fun sample(): Float {
        val r = rec ?: return 0f
        val a = runCatching { r.maxAmplitude }.getOrDefault(0)
        val v = sqrt(a / 32767f).coerceIn(0f, 1f)
        amps.add(v)
        return v
    }

    fun bars(n: Int = 32): List<Float> {
        if (amps.isEmpty()) return List(n) { 0.15f }
        val src = amps.toList()
        return List(n) { i ->
            val a = (i * src.size) / n
            val b = minOf(src.size, maxOf(a + 1, ((i + 1) * src.size) / n))
            var sum = 0f
            for (k in a until b) sum += src[k]
            (sum / (b - a).coerceAtLeast(1)).coerceIn(0.08f, 1f)
        }
    }

    @Suppress("DEPRECATION")
    fun start(): Boolean = runCatching {
        val dir = File(ctx.cacheDir, "ffchat").apply { mkdirs() }
        val f = File(dir, "voice_${System.nanoTime()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(64000)
        r.setAudioSamplingRate(44100)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        rec = r; file = f; startAt = System.currentTimeMillis(); amps.clear()
        true
    }.getOrDefault(false)

    /** returns (file uri, duration) or null when cancelled / too short */
    fun stop(keep: Boolean): Pair<String, Long>? {
        val r = rec ?: return null
        val f = file
        val dur = System.currentTimeMillis() - startAt
        val ok = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        rec = null
        if (!keep || !ok || f == null || !f.exists() || dur < 600) { f?.delete(); return null }
        return Uri.fromFile(f).toString() to dur
    }
}

private object VoicePlayer {
    private var player: MediaPlayer? = null
    var playingId by mutableStateOf(-1L)

    fun position(): Long = runCatching { player?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playingId = -1L
    }

    fun toggle(m: Msg) {
        if (playingId == m.id) { stop(); return }
        stop()
        runCatching {
            val p = MediaPlayer()
            p.setDataSource(Uri.parse(m.uri).path)
            p.prepare()
            p.setOnCompletionListener { stop() }
            p.start()
            player = p
            playingId = m.id
        }.onFailure { stop() }
    }
}

@Composable
private fun VoiceBubble(m: Msg, tint: Color) {
    val playing = VoicePlayer.playingId == m.id
    var pos by remember { mutableStateOf(0L) }
    LaunchedEffect(playing) {
        while (playing) { pos = VoicePlayer.position(); kotlinx.coroutines.delay(80) }
        pos = 0L
    }
    val n = 32
    val bars = if (m.amps.size == n) m.amps else List(n) { i -> 0.2f + ((m.id * 7 + i * 13) % 17).toInt() / 24f }
    val progress = if (playing && m.durMs > 0) (pos.toFloat() / m.durMs).coerceIn(0f, 1f) else 0f
    val left = if (playing) (m.durMs - pos).coerceAtLeast(0L) else m.durMs
    Row(Modifier.widthIn(min = 200.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(34.dp).clickable { VoicePlayer.toggle(m) }.background(tint.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
            Lucide(if (playing) "pause" else "play", 16.dp, tint, fill = tint)
        }
        Row(Modifier.weight(1f).height(30.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until n) {
                val h = 4f + bars[i] * 22f
                val active = playing && i.toFloat() / n <= progress
                Box(Modifier.width(2.5.dp).height(h.dp).background(tint.copy(alpha = if (active) 1f else 0.4f), CircleShape))
            }
        }
        T(if (playing) durText(left + 999) else durText(m.durMs), 11f, 600, tint)
    }
}

@Composable
private fun TypingDots(color: Color) {
    val tr = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 3) {
            val a by tr.animateFloat(0.25f, 1f, infiniteRepeatable(tween(450, delayMillis = i * 150, easing = LinearEasing), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.size(5.dp).graphicsLayer { alpha = a }.background(color, CircleShape))
        }
    }
}

// ───────────────────────────── chat screen ─────────────────────────────

/** admin = true when opened from the admin panel (support side) */
@Composable
fun FFChatScreen(threadId: String, admin: Boolean, onNavigate: (String) -> Unit) {
    val t = FFMarket.thread(threadId)
    val home = if (admin) (if (t?.type == "sub") "/admin/sub-chats" else "/admin/freefire-accounts") else "/chats"
    if (!admin && Session.user == null) { LoginScreen(onNavigate); return }
    if (t == null) {
        Column(Modifier.fillMaxSize().background(CHAT_BG).padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Lucide("message-square", 40.dp, CPINK.copy(alpha = 0.4f))
            T("هذه المحادثة غير موجودة أو تم إنهاؤها", 15f, 700, CINK, Modifier.padding(top = 12.dp), align = TextAlign.Center)
            T("رجوع", 14f, 700, CPINK, Modifier.clickable { onNavigate(home) }.padding(16.dp))
        }
        return
    }
    val ctx = LocalContext.current
    val me = FFMarket.meId
    val viewerId = if (admin) SUPPORT_ID else me
    val role = FFMarket.roleOf(t, me, admin)
    var text by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var elapsed by remember { mutableStateOf(0L) }
    var endStep by remember { mutableStateOf(0) }
    val recorder = remember { VoiceRecorder(ctx) }

    // entering the chat clears the "forced" flag; leaving it stops audio and the typing state
    DisposableEffect(t.id) {
        FFMarket.openThreadId = t.id
        FFMarket.enter(t, me)
        onDispose { FFMarket.openThreadId = null; FFMarket.setTyping(t, viewerId, false); VoicePlayer.stop(); if (recording) recorder.stop(false) }
    }
    // automatic reply: 3 animated dots for 3 seconds, then "this is an automated reply"
    LaunchedEffect(t.id) {
        if (!admin && me == t.buyerId && !t.autoDone) {
            t.typing[SUPPORT_ID] = true
            try { kotlinx.coroutines.delay(3000) } finally { t.typing[SUPPORT_ID] = false }
            FFMarket.autoReply(t)
        }
    }
    // back: chat -> chats list -> out of the chats
    BackHandler(enabled = !admin) { onNavigate("/chats") }
    val visible = t.messages.filter { it.visibleTo(me, admin) }
    LaunchedEffect(visible.size) { FFMarket.markRead(t, me, admin) }
    val listState = rememberLazyListState()
    var focused by remember { mutableStateOf(false) }
    // typing dots show for the other side as soon as the keyboard opens on the message field
    LaunchedEffect(text, recording, focused) { FFMarket.setTyping(t, viewerId, text.isNotBlank() || recording || focused) }
    LaunchedEffect(focused) {
        if (focused) { kotlinx.coroutines.delay(350); val n = listState.layoutInfo.totalItemsCount; if (n > 0) listState.animateScrollToItem(n - 1) }
    }
    LaunchedEffect(recording) {
        val start = System.currentTimeMillis()
        while (recording) { elapsed = System.currentTimeMillis() - start; recorder.sample(); kotlinx.coroutines.delay(80) }
    }
    val typingNow = t.typing.any { it.value && it.key != viewerId && (admin || it.key !in t.hidden) }
    LaunchedEffect(visible.size, typingNow) {
        kotlinx.coroutines.delay(40)
        val n = listState.layoutInfo.totalItemsCount
        if (n > 0) listState.animateScrollToItem(n - 1)
    }

    fun startRec() { if (recorder.start()) recording = true else Toast.makeText(ctx, "تعذر تشغيل الميكروفون", Toast.LENGTH_SHORT).show() }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else Toast.makeText(ctx, "اسمح بالوصول للميكروفون لإرسال رسالة صوتية", Toast.LENGTH_SHORT).show()
    }
    fun tapMic() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
        else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun finishRec(send: Boolean) {
        recording = false
        val r = recorder.stop(send)
        if (send) { if (r != null) FFMarket.send(t, role, "voice", "", r.first, r.second, recorder.bars()) else Toast.makeText(ctx, "التسجيل قصير جداً", Toast.LENGTH_SHORT).show() }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) copyToCache(ctx, uri, "img")?.let { FFMarket.send(t, role, "image", "", it) }
    }
    fun sendText() {
        val s = text.trim()
        if (s.isEmpty()) return
        FFMarket.send(t, role, "text", s)
        text = ""
    }

    Column(Modifier.fillMaxSize().background(CHAT_BG).imePadding()) {
        // header
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.R, CPINK, CPINK2)).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 12.dp)) {
            Row(Modifier.clickable { onNavigate(home) }.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.85f))
                T(if (admin) "لوحة الحسابات" else "المحادثات", 14f, 400, Color.White.copy(alpha = 0.85f))
            }
            T(if (t.type == "sub" && !admin) SUPPORT_NAME else (if (t.type == "sub") "اشتراك: " else "محادثة شراء: ") + t.accountName, 17f, 900, Color.White, maxLines = 1)
            if (!(t.type == "sub" && !admin)) T(if (t.type == "sub") "اشتراكات ${FFMarket.gameName(t.game)}" else "حسابات ${FFMarket.gameName(t.game)}", 11f, 600, Color.White.copy(alpha = 0.85f))
            if (!(t.type == "sub" && !admin)) T("السعر ${fmtMoney(t.accountPrice)} $FEE_UNIT", 12f, 600, Color.White.copy(alpha = 0.9f))
        }
        // participants (support side only; customers see no names and no "online" line)
        if (admin) Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(30.dp).background(Color(0xFFE8F4FE), CircleShape), contentAlignment = Alignment.Center) { Lucide("shield-check", 16.dp, BLUE) }
                Column(Modifier.weight(1f)) {
                    SupportName(13f)
                    if (FFMarket.supportOnline) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(7.dp).background(Color(0xFF22C55E), CircleShape))
                        T("نشط الآن في الدعم", 11f, 600, Color(0xFF16A34A))
                    }
                }
            }
            for ((uid, label) in (if (t.type == "sub") listOf(t.buyerId to "العميل") else listOf(t.buyerId to "المشتري", t.sellerId to "البائع")).distinctBy { it.first }) {
                val name = FFMarket.nameOf(t, uid)
                val hid = uid in t.hidden
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(30.dp).background(Color(0xFFFEF2F2), CircleShape), contentAlignment = Alignment.Center) { T(name.take(1).uppercase(), 13f, 800, CPINK) }
                    Column(Modifier.weight(1f)) {
                        T(name, 13f, 700, CINK, maxLines = 1)
                        T(if (t.type != "sub" && uid == t.buyerId && uid == t.sellerId) "المشتري والبائع" else label, 11f, 500, CMUTED)
                    }
                    if (admin) {
                        if (t.type != "sub") Row(
                            Modifier.pressable(0.95f) { FFMarket.setHidden(t, uid, !hid) }
                                .background(if (hid) Color(0xFFFEF3C7) else Color(0xFFF3F4F6), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Lucide(if (hid) "eye" else "eye-off", 13.dp, if (hid) Color(0xFFB45309) else CMUTED)
                            T(if (hid) "إلغاء الإخفاء" else "إخفاء", 11f, 700, if (hid) Color(0xFFB45309) else CMUTED)
                        }
                    } else if (hid && uid == me) Lucide("eye-off", 14.dp, Color(0xFFB45309))
                }
            }
        }
        if (admin) Row(Modifier.fillMaxWidth().background(Color.White).padding(start = 12.dp, end = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (t.type != "sub") Row(
                Modifier.weight(1f).alpha(if (t.sold) 0.5f else 1f).pressable(0.96f) { FFMarket.markSold(t) }.background(Color(0xFF16A34A), CircleShape).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
            ) { Lucide("check", 16.dp, Color.White); T(if (t.sold) "تم البيع ✓" else "تم البيع", 13f, 800, Color.White) }
            Row(
                Modifier.weight(1f).pressable(0.96f) { endStep = 1 }.background(Color(0xFFDC2626), CircleShape).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
            ) { Lucide("trash-2", 16.dp, Color.White); T("إنهاء المحادثة", 13f, 800, Color.White) }
        }
        // messages
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!(t.type == "sub" && !admin)) item { ChatAccountCard(t) }
            items(visible, key = { it.id }) { m -> MessageRow(m, viewerId) }
            if (typingNow) item(key = "typing") {
                val who = t.typing.filter { it.value && it.key != viewerId && (admin || it.key !in t.hidden) }.keys.map { FFMarket.nameOf(t, it) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    if (admin) T(who.joinToString("، ") + " يكتب", 11f, 600, CMUTED, Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    Box(Modifier.background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFEDE9EE), RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        TypingDots(CPINK)
                    }
                }
            }
        }
        // input
        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (recording) {
                Box(Modifier.size(38.dp).clickable { finishRec(false) }.background(Color(0xFFF3F4F6), CircleShape), contentAlignment = Alignment.Center) { Lucide("trash-2", 18.dp, Color(0xFFDC2626)) }
                Row(Modifier.weight(1f).background(Color(0xFFFEF2F2), CircleShape).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(9.dp).background(Color(0xFFDC2626), CircleShape))
                    T("جارٍ التسجيل… " + durText(elapsed), 13f, 700, Color(0xFFDC2626))
                }
                Box(Modifier.size(42.dp).clickable { finishRec(true) }.background(cssGrad(GDir.BR, CPINK, CPINK2), CircleShape), contentAlignment = Alignment.Center) { Lucide("send", 18.dp, Color.White) }
            } else {
                Box(Modifier.size(38.dp).clickable { imagePicker.launch("image/*") }.background(Color(0xFFF3F4F6), CircleShape), contentAlignment = Alignment.Center) { Lucide("image", 18.dp, CMUTED) }
                BasicTextField(
                    text, { text = it }, Modifier.weight(1f).onFocusChanged { focused = it.isFocused }.background(Color(0xFFF3F4F6), RoundedCornerShape(22.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                    textStyle = tstyle(14f, 400, CINK, 1.4f, TextAlign.Start, 0f, false, null, null), cursorBrush = SolidColor(CPINK), maxLines = 4,
                    decorationBox = { f -> Box { if (text.isEmpty()) T("اكتب رسالة…", 14f, 400, Color(0xFF9CA3AF)); f() } }
                )
                if (text.isBlank()) Box(Modifier.size(42.dp).clickable { tapMic() }.background(cssGrad(GDir.BR, CPINK, CPINK2), CircleShape), contentAlignment = Alignment.Center) { Lucide("mic", 19.dp, Color.White) }
                else Box(Modifier.size(42.dp).clickable { sendText() }.background(cssGrad(GDir.BR, CPINK, CPINK2), CircleShape), contentAlignment = Alignment.Center) { Lucide("send", 18.dp, Color.White) }
            }
        }
    }

    if (endStep > 0) Dialog(onDismissRequest = { endStep = 0 }) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(52.dp).background(Color(0xFFFEF2F2), CircleShape), contentAlignment = Alignment.Center) { Lucide("trash-2", 24.dp, Color(0xFFDC2626)) }
            T(if (endStep == 1) "إنهاء المحادثة؟" else "تأكيد نهائي", 17f, 900, CINK)
            T(
                if (endStep == 1) "سيتم إغلاق محادثة الشراء بين المشتري والبائع." else "سيتم حذف المحادثة بالكامل بكل رسائلها وصورها وتسجيلاتها ولن يبقى لها أي أثر. لا يمكن التراجع.",
                13f, 400, CMUTED, align = TextAlign.Center, lh = 1.6f
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                T("إلغاء", 14f, 700, CMUTED, Modifier.weight(1f).clickable { endStep = 0 }.background(Color(0xFFF3F4F6), CircleShape).padding(vertical = 12.dp), align = TextAlign.Center)
                T(
                    if (endStep == 1) "متابعة" else "حذف نهائي", 14f, 800, Color.White,
                    Modifier.weight(1f).clickable {
                        if (endStep == 1) endStep = 2 else { endStep = 0; FFMarket.endThread(ctx, t); onNavigate(home) }
                    }.background(Color(0xFFDC2626), CircleShape).padding(vertical = 12.dp), align = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ChatAccountCard(t: ChatThread) {
    val a = FFMarket.account(t.accountId)
    val shape = RoundedCornerShape(18.dp)
    if (t.type == "sub") {
        Row(Modifier.fillMaxWidth().background(Color.White, shape).border(1.dp, Color(0xFFFECACA), shape).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFEF2F2)), contentAlignment = Alignment.Center) {
                val img = SubCatalog.get(t.game)?.image
                if (img != null) AsyncImage(assetUrl(img), t.accountName, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Lucide("crown", 26.dp, CPINK)
            }
            Column(Modifier.weight(1f)) {
                T("اشتراكك", 11f, 600, CPINK)
                T(t.accountName, 15f, 800, CINK, maxLines = 2)
                T("${fmtMoney(t.accountPrice)} $FEE_UNIT", 13f, 800, CPINK)
            }
            T("قيد التفعيل", 11f, 700, Color.White, Modifier.background(Color(0xFFF59E0B), CircleShape).padding(horizontal = 10.dp, vertical = 3.dp))
        }
        return
    }
    Row(Modifier.fillMaxWidth().background(Color.White, shape).border(1.dp, Color(0xFFFECACA), shape).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFEF2F2))) {
            val cover = a?.images?.firstOrNull()
            if (cover != null) AsyncImage(cover, t.accountName, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f)) {
            T("الحساب المطلوب", 11f, 600, CPINK)
            T(t.accountName, 15f, 800, CINK, maxLines = 1)
            T("${fmtMoney(t.accountPrice)} $FEE_UNIT", 13f, 800, CPINK)
        }
        val st = if (t.sold) "مباع" to Color(0xFF6B7280) else "محجوز" to Color(0xFFF59E0B)
        T(st.first, 11f, 700, Color.White, Modifier.background(st.second, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

/** the customer's subscription request with the official page link; only the admin ever receives it */
@Composable
private fun LinkCard(m: Msg) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().background(Color(0xFFEFF6FF), shape).border(1.dp, Color(0xFFBFDBFE), shape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        T("رسالة من ${m.senderName} — لا يراها العميل", 10f, 800, BLUE)
        T(m.text, 13f, 700, CINK, lh = 1.5f)
        Row(
            Modifier.fillMaxWidth().pressable(0.97f) { runCatching { uri.openUri(m.uri) } }.background(BLUE, CircleShape).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Lucide("send", 14.dp, Color.White)
            T("فتح صفحة الاشتراك الرسمية", 13f, 800, Color.White)
        }
        T(m.uri, 10f, 500, Color(0xFF3B82F6), maxLines = 1)
    }
}

@Composable
private fun MessageRow(m: Msg, viewerId: Int) {
    if (m.kind == "system") {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            T(m.text, 11.5f, 600, Color(0xFF92400E), Modifier.background(Color(0xFFFEF3C7), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp), align = TextAlign.Center, lh = 1.5f)
        }
        return
    }
    if (m.kind == "link") { LinkCard(m); return }
    val own = m.senderId == viewerId
    val support = m.role == "support"
    val bubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (own) 4.dp else 18.dp, bottomEnd = if (own) 18.dp else 4.dp)
    val bg = if (own) cssGrad(GDir.BR, CPINK, CPINK2) else if (support) cssGrad(GDir.B, Color(0xFFEAF5FE), Color(0xFFDDEFFC)) else cssGrad(GDir.B, Color.White, Color.White)
    val ink = if (own) Color.White else CINK
    val sub = if (own) Color.White.copy(alpha = 0.8f) else CMUTED
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (own) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.Bottom) {
        if (own) { ChatAvatar(m); Spacer(Modifier.width(6.dp)) }
        Column(
            Modifier.widthIn(max = 260.dp).background(bg, bubbleShape).then(if (own || support) Modifier else Modifier.border(1.dp, Color(0xFFEDE9EE), bubbleShape)).padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // the sender's name lives inside the bubble, like WhatsApp groups
            if (support) SupportName(11.5f, BLUE) else T(m.senderName, 11.5f, 800, if (own) Color.White.copy(alpha = 0.92f) else CPINK, Modifier.padding(bottom = 2.dp), maxLines = 1)
            when (m.kind) {
                "image" -> AsyncImage(m.uri, null, Modifier.size(210.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                "voice" -> VoiceBubble(m, if (own) Color.White else CPINK)
                else -> T(m.text, 14f, 500, ink, lh = 1.5f)
            }
            Row(Modifier.align(Alignment.End).padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                T(timeText(m.time), 10f, 500, sub)
                if (own) {
                    val read = m.readBy.any { it != m.senderId }
                    Lucide(if (read) "check-check" else "check", 14.dp, if (read) TICK_READ else Color.White.copy(alpha = 0.85f), stroke = 2.4f)
                }
            }
        }
        if (!own) { Spacer(Modifier.width(6.dp)); ChatAvatar(m) }
    }
}

/** support: shield with the blue verification badge; customers: the first letter of their name */
@Composable
private fun ChatAvatar(m: Msg) {
    if (m.role == "support") Box(Modifier.size(36.dp)) {
        Box(Modifier.size(34.dp).background(Color(0xFFE8F4FE), CircleShape).border(1.dp, Color(0xFFBFDBFE), CircleShape), contentAlignment = Alignment.Center) { Lucide("shield-check", 18.dp, BLUE) }
        Lucide("badge-check", 15.dp, BLUE, Modifier.align(Alignment.BottomEnd).background(Color.White, CircleShape), fill = BLUE.copy(alpha = 0.15f))
    }
    else Box(Modifier.size(34.dp).background(cssGrad(GDir.BR, CPINK, CPINK2), CircleShape), contentAlignment = Alignment.Center) {
        T(m.senderName.trim().take(1).uppercase().ifEmpty { "؟" }, 15f, 800, Color.White)
    }
}

// ───────────────────────────── chats list ─────────────────────────────

/** "محادثاتي" for customers, the support inbox for admin. */
@Composable
fun FFChatsScreen(admin: Boolean, onNavigate: (String) -> Unit, onBack: () -> Unit = { onNavigate("/") }, filter: String? = null) {
    if (!admin && Session.user == null) { LoginScreen(onNavigate); return }
    val me = FFMarket.meId
    val viewer = if (admin) SUPPORT_ID else me
    val list = FFMarket.threads.filter { (admin || it.buyerId == me || it.sellerId == me) && (filter == null || it.type == filter) }
    Column(Modifier.fillMaxSize().background(CHAT_BG)) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.R, CPINK, CPINK2)).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 20.dp)) {
            Row(Modifier.clickable { if (admin) onNavigate(if (filter == "sub") "/admin/subs-market" else "/admin/freefire-accounts") else onBack() }.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.8f))
                T("رجوع", 14f, 400, Color.White.copy(alpha = 0.8f))
            }
            T(if (admin) (if (filter == "sub") "محادثات الاشتراكات" else "محادثات الشراء") else "محادثاتي", 20f, 900, Color.White)
        }
        if (list.isEmpty()) Column(Modifier.fillMaxSize().padding(48.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Lucide("message-square", 44.dp, CPINK.copy(alpha = 0.35f))
            T("لا توجد محادثات", 15f, 700, CMUTED, Modifier.padding(top = 12.dp))
        } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { t ->
                val shape = RoundedCornerShape(18.dp)
                val last = t.messages.lastOrNull { it.visibleTo(me, admin) }
                val unread = FFMarket.unread(t, me, admin)
                Row(
                    Modifier.fillMaxWidth().pressable(0.98f) {
                        if (admin) { FFMarket.joinSupport(t); onNavigate("/admin/ff-chat/${t.id}") } else onNavigate("/chat/${t.id}")
                    }.background(Color.White, shape).border(1.dp, Color(0xFFFECACA), shape).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFEF2F2))) {
                        val cover = if (t.type == "sub") (if (admin) SubCatalog.get(t.game)?.image?.let { assetUrl(it) } else null)
                                    else FFMarket.account(t.accountId)?.images?.firstOrNull()
                        if (cover != null) AsyncImage(cover, t.accountName, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Column(Modifier.weight(1f)) {
                        val hideSub = t.type == "sub" && !admin
                        T(if (hideSub) SUPPORT_NAME else t.accountName, 15f, 800, CINK, maxLines = 1)
                        T((if (hideSub) "" else FFMarket.gameName(t.game) + " · ") + (if (admin) "${t.buyerName} ⇄ ${t.sellerName}" else "مع $SUPPORT_NAME"), 11f, 600, CMUTED, maxLines = 1)
                        T(
                            when (last?.kind) { null -> "لا رسائل بعد"; "image" -> "📷 صورة"; "voice" -> "🎤 رسالة صوتية"; else -> last.text },
                            12f, 400, CMUTED, Modifier.padding(top = 2.dp), maxLines = 1
                        )
                    }
                    if (unread > 0) T("$unread", 11f, 800, Color.White, Modifier.background(CPINK, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp))
                    else if (admin) T("مراسلة", 12f, 800, CPINK, Modifier.background(Color(0xFFFEF2F2), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
    }
}
