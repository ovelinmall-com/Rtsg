package com.ovelinmall.nativeapp

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

/** pages/support-detail.tsx — الواجهة فقط (callbacks تتوصل بالسيرفر لاحقاً) */
@Composable
fun SupportDetailScreen(
    id: Int,
    onNavigate: (String) -> Unit,
    ticket: Ticket? = null,
    messages: List<TicketMessage> = emptyList(),
    notFound: Boolean = false,
    sending: Boolean = false,
    uploading: Boolean = false,
    onSend: (body: String, sent: () -> Unit) -> Unit = { _, _ -> },
    onAttach: (file: Uri, caption: String?) -> Unit = { _, _ -> },
    onClose: (closed: () -> Unit) -> Unit = { it() },
    onCsat: (score: Int, comment: String, sent: () -> Unit) -> Unit = { _, _, _ -> }
) {
    if (notFound) {
        Box(Modifier.fillMaxSize().background(Th.Page)) {
            T("التذكرة غير موجودة", 16f, 400, Th.OnSurfaceSoft, Modifier.fillMaxWidth().padding(24.dp), align = TextAlign.Center)
            BottomNav("/support", onNavigate, Modifier.align(Alignment.BottomCenter))
            Chatbot(Modifier.align(Alignment.BottomEnd))
        }
        return
    }

    var body by rememberSaveable { mutableStateOf("") }
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    var showCsat by rememberSaveable { mutableStateOf(false) }
    val closed = ticket?.status == "closed"
    val scroll = rememberScrollState()
    LaunchedEffect(messages.size, scroll.maxValue) { if (messages.isNotEmpty()) scroll.animateScrollTo(scroll.maxValue) }

    fun submit() {
        val text = body.trim()
        if (text.isEmpty() || closed || sending) return
        onSend(text) { body = "" }
    }

    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val size = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } }.getOrNull() ?: 0L
            if (size > 1_200_000) Toast.makeText(context, "حجم الملف يجب أن يكون أقل من 1 ميجا", Toast.LENGTH_LONG).show()
            else onAttach(uri, body.trim().ifEmpty { null })
        }
    }

    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            SupportHero {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BackSquare { onNavigate("/support") }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Lucide("life-buoy", 14.dp, Color.White.copy(alpha = 0.8f))
                            T("تذكرة #$id", 11f, 400, Color.White.copy(alpha = 0.8f))
                        }
                        T(ticket?.subject ?: "...", 16f, 800, Color.White, maxLines = 1)
                        val status = ticket?.status ?: "open"
                        val (bg, fg) = statusColor(status)
                        Box(Modifier.padding(top = 4.dp)) { Pill(STATUS_LABEL[status] ?: status, bg, fg) }
                    }
                    if (!closed) {
                        Box(
                            Modifier.pressable(0.95f) { confirmClose = true }
                                .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) { T("إغلاق", 11f, 700, Color.White) }
                    }
                }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (m in messages) Bubble(m)
                if (messages.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Lucide("sparkles", 20.dp, Tw.pink300, Modifier.padding(bottom = 8.dp))
                        T("في انتظار الرسائل...", 12f, 400, Color(0xFF8A5C73), lh = 1.3333f)
                    }
                }
                if (ticket?.status == "resolved") {
                    StateBox(Tw.emerald50, Tw.emerald800, "check-circle-2", "تم حل التذكرة من قبل فريق الدعم") {
                        val score = ticket.csat
                        if (score == null || score == 0) RateLink(Tw.emerald800) { showCsat = true }
                        else T("تقييمك: " + "★".repeat(score.coerceIn(0, 5)) + "☆".repeat(5 - score.coerceIn(0, 5)), 11f, 700, Tw.emerald800)
                    }
                }
                if (closed) {
                    StateBox(Tw.zinc100, Tw.zinc700, "lock", "هذه التذكرة مغلقة") {
                        val score = ticket?.csat
                        if (score == null || score == 0) RateLink(Tw.pink600) { showCsat = true }
                    }
                }
            }

            /* input bar: sticky bottom-[88px] px-3 pb-2 */
            Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 96.dp)) {
                Row(
                    Modifier.fillMaxWidth().supportCard().padding(10.dp),
                    verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val r16 = RoundedCornerShape(16.dp)
                    val canAttach = !closed && !uploading
                    Box(
                        Modifier.alpha(if (canAttach) 1f else 0.5f).clip(r16).background(Th.Surface)
                            .clickable(enabled = canAttach) { picker.launch(arrayOf("image/*", "application/pdf")) }
                            .padding(12.dp)
                    ) {
                        if (uploading) {
                            val inf = rememberInfiniteTransition(label = "up")
                            val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "a")
                            Lucide("loader-circle", 16.dp, Th.OnSurfaceSoft, Modifier.rotate(a))
                        } else Lucide("paperclip", 16.dp, Th.OnSurfaceSoft)
                    }
                    val enabled = !closed && !sending
                    BasicTextField(
                        value = body,
                        onValueChange = { v ->
                            // Enter = send (same as the site)
                            if (v.length == body.length + 1 && v.count { it == '\n' } == body.count { it == '\n' } + 1) submit()
                            else body = v
                        },
                        modifier = Modifier.weight(1f).alpha(if (enabled) 1f else 0.5f),
                        enabled = enabled, maxLines = 5, cursorBrush = SolidColor(Tw.pink600),
                        textStyle = TextStyle(color = Color(0xFF361726), fontSize = 14.sp, lineHeight = 20.sp, textDirection = TextDirection.Content),
                        decorationBox = { field ->
                            Box(Modifier.background(Th.Surface, r16).padding(horizontal = 12.dp, vertical = 10.dp)) {
                                if (body.isEmpty()) T(if (closed) "التذكرة مغلقة" else "اكتب ردك...", 14f, 400, Th.OnSurfaceMuted, lh = 1.4286f)
                                field()
                            }
                        }
                    )
                    val canSend = enabled && body.isNotBlank()
                    Box(
                        Modifier.alpha(if (canSend) 1f else 0.5f).pressable(0.95f) { submit() }
                            .cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f)
                            .background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), r16).padding(12.dp)
                    ) { Lucide("send", 16.dp, Color.White) }
                }
            }
        }
        BottomNav("/support", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }

    if (confirmClose) {
        ConfirmDialog("هل تريد إغلاق هذه التذكرة؟", { confirmClose = false }) {
            confirmClose = false
            onClose { showCsat = true }
        }
    }
    if (showCsat) CsatDialog(onCsat) { showCsat = false }
}

@Composable
private fun Bubble(m: TicketMessage) {
    val uri = LocalUriHandler.current
    val mine = m.sender == "user"
    val ai = m.isAiGenerated
    // justify-end = physical left in RTL; rounded-tr-md / rounded-tl-md are physical corners
    val shape = if (mine) AbsoluteRoundedCornerShape(topLeft = 24.dp, topRight = 12.dp, bottomRight = 24.dp, bottomLeft = 24.dp)
    else AbsoluteRoundedCornerShape(topLeft = 12.dp, topRight = 24.dp, bottomRight = 24.dp, bottomLeft = 24.dp)
    val side = if (mine) Alignment.CenterEnd else Alignment.CenterStart
    val text = when { mine -> Color.White; ai -> Tw.rose900; else -> Tw.pink900 }
    Box(Modifier.fillMaxWidth(), contentAlignment = side) {
        Box(Modifier.fillMaxWidth(0.78f), contentAlignment = side) {
            var box = Modifier.shadowSm().clip(shape)
            box = when {
                mine -> box.background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600))
                ai -> box.background(Th.Surface).border(1.dp, Th.SurfaceLine, shape)
                else -> box.background(Th.Surface).border(1.dp, Th.PinkTint, shape)
            }
            Column(box.padding(horizontal = 16.dp, vertical = 10.dp)) {
                val head = when { mine -> Tw.pink100; ai -> Tw.rose600; else -> Tw.pink500 }
                Row(
                    Modifier.padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!mine) Lucide(if (ai) "bot" else "crown", 12.dp, head)
                    T(m.authorName, 10f, 800, head)
                    if (ai) {
                        Box(
                            Modifier.padding(start = 4.dp).background(Th.SurfaceLine, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) { T("AI", 8f, 800, Th.OnSurface) }
                    }
                }
                m.attachmentUrl?.let { att ->
                    if (att.startsWith("data:image/")) {
                        val bmp = remember(att) {
                            runCatching {
                                val bytes = Base64.decode(att.substringAfter(","), Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            }.getOrNull()
                        }
                        if (bmp != null) Image(
                            bmp, "مرفق", Modifier.padding(bottom = 6.dp).heightIn(max = 192.dp).clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        androidx.compose.foundation.text.BasicText(
                            "📎 تنزيل المرفق",
                            Modifier.padding(bottom = 6.dp).clickable { runCatching { uri.openUri(att) } },
                            style = TextStyle(color = text, fontSize = 11.sp, textDecoration = TextDecoration.Underline)
                        )
                    }
                }
                T(m.body, 13f, 400, text, lh = 1.375f)
                val time = when { mine -> Tw.pink100.copy(alpha = 0.8f); ai -> Tw.rose400; else -> Tw.pink400 }
                // text-left = physical left = end in RTL
                T(arDate(m.createdAt), 9.5f, 400, time, Modifier.align(Alignment.End).padding(top = 4.dp))
            }
        }
    }
}

private fun Modifier.shadowSm(): Modifier = this.cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 24f)

@Composable
private fun StateBox(bg: Color, fg: Color, icon: String, title: String, extra: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(bg, RoundedCornerShape(16.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Lucide(icon, 16.dp, fg)
            T(title, 12f, 700, fg)
        }
        extra()
    }
}

@Composable
private fun RateLink(color: Color, onClick: () -> Unit) {
    androidx.compose.foundation.text.BasicText(
        "⭐ قيّم تجربتك", Modifier.clickable(onClick = onClick),
        style = TextStyle(color = color, fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, textDecoration = TextDecoration.Underline)
    )
}

/** window.confirm(...) */
@Composable
private fun ConfirmDialog(text: String, onCancel: () -> Unit, onOk: () -> Unit) {
    Dialog(onDismissRequest = onCancel) {
        Column(Modifier.fillMaxWidth().background(Th.Surface, RoundedCornerShape(16.dp)).padding(20.dp)) {
            T(text, 15f, 400, Th.OnSurface)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.End)) {
                T("إلغاء", 14f, 700, Th.OnSurfaceSoft, Modifier.clickable(onClick = onCancel).padding(6.dp))
                T("موافق", 14f, 700, Th.OnSurfaceSoft, Modifier.clickable(onClick = onOk).padding(6.dp))
            }
        }
    }
}

@Composable
private fun CsatDialog(onCsat: (Int, String, () -> Unit) -> Unit, onDismiss: () -> Unit) {
    var score by rememberSaveable { mutableIntStateOf(0) }
    var comment by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sent) { if (sent) { delay(1400); onDismiss() } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = onDismiss).padding(16.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 448.dp).fillMaxWidth().background(Th.Surface, RoundedCornerShape(24.dp))
                    .clickable(interactionSource = null, indication = null) {}.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("قيّم تجربتك مع الدعم", 16f, 800, Th.OnSurface, Modifier.weight(1f))
                    Box(Modifier.clickable(onClick = onDismiss)) { Lucide("x", 20.dp, Tw.pink400) }
                }
                if (sent) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Lucide("check-circle-2", 48.dp, Tw.emerald500, Modifier.padding(bottom = 8.dp))
                        T("شكراً لك!", 16f, 800, Tw.emerald700)
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                        for (s in 1..5) {
                            val on = s <= score
                            Box(Modifier.clickable { score = s }) {
                                Lucide("star", 36.dp, if (on) Tw.amber400 else Tw.zinc300, fill = if (on) Tw.amber400 else null)
                            }
                        }
                    }
                    BasicTextField(
                        comment, { comment = it }, Modifier.fillMaxWidth(), minLines = 3, maxLines = 3,
                        textStyle = TextStyle(color = Color(0xFF361726), fontSize = 13.sp, textDirection = TextDirection.Content),
                        cursorBrush = SolidColor(Tw.pink600),
                        decorationBox = { field ->
                            Box(Modifier.background(Th.Surface, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (comment.isEmpty()) T("ملاحظتك (اختياري)", 13f, 400, Th.OnSurfaceMuted)
                                field()
                            }
                        }
                    )
                    Box(
                        Modifier.fillMaxWidth().alpha(if (score > 0) 1f else 0.5f)
                            .clip(RoundedCornerShape(16.dp)).clickable(enabled = score > 0) { onCsat(score, comment) { sent = true } }
                            .background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600)).padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { T("إرسال التقييم", 16f, 800, Color.White) }
                }
            }
        }
    }
}
