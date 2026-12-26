package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale

data class Commission(val from: String, val date: String, val amount: Double)
data class Friend(val username: String, val joined: String, val earned: Double)
data class Leader(val username: String, val earned: Double, val count: Int)
data class RecentOrder(val id: Int, val product: String, val date: String, val price: Double, val status: String)
data class Activity(val title: String, val description: String, val date: String, val amount: Double?)
data class AccountData(
    val thisMonth: Double = 0.0, val lastMonth: Double = 0.0, val allTime: Double = 0.0, val totalEarned: Double = 0.0, val totalReferrals: Int = 0,
    val monthly: List<Pair<String, Double>> = emptyList(), val commissions: List<Commission> = emptyList(), val friends: List<Friend> = emptyList(),
    val leaders: List<Leader> = emptyList(), val orders: List<RecentOrder> = emptyList(), val activity: List<Activity> = emptyList(),
    val signupBonus: Double = 0.0, val referralEnabled: Boolean = true, val referredBy: String? = null, val memberSince: String = "—",
    val displayId: String? = null, val adminRole: String = "none", val spent: Double = 0.0, val notifications: List<Notice> = emptyList()
)

private fun c(v: Long) = Color(0xFF000000 or v)
private val P100 = c(0xFCE7F3); private val P200 = c(0xFBCFE8); private val P400 = c(0xF472B6); private val P500 = c(0xEC4899)
private val P600 = c(0xDB2777); private val P700 = c(0xBE185D); private val P800 = c(0x9D174D); private val P900 = c(0x831843)
private val Muted = c(0x64748B); private val Green = c(0x16A34A)
private val r12 = RoundedCornerShape(12.dp); private val r16 = RoundedCornerShape(16.dp); private val r24 = RoundedCornerShape(24.dp)
internal fun money(v: Double) = "$" + String.format(Locale.US, "%,.2f", v)

@Composable
private fun LetterTile(name: String, size: Int, from: Color, to: Color) {
    Box(Modifier.size(size.dp).background(cssGrad(GDir.BR, from, to), r12), contentAlignment = Alignment.Center) { T(name.take(1).uppercase(), 14f, 900, Color.White) }
}

@Composable
private fun PersonRow(name: String, title: String, sub: String, amount: String, bg: Color) {
    Row(Modifier.fillMaxWidth().background(bg, r16).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LetterTile(name, 36, P400, P500)
        Column(Modifier.weight(1f)) { T(title, 12f, 700, P900, maxLines = 1); T(sub, 10f, 400, Muted) }
        T("\u200E$amount", 14f, 800, Green)
    }
}

@Composable
fun CommissionRows(list: List<Commission>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (x in list) PersonRow(x.from, "عمولة من ${x.from}", x.date, "+${money(x.amount)} USD", Color.White.copy(alpha = 0.7f))
}

@Composable
fun FriendRows(list: List<Friend>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (x in list) PersonRow(x.username, x.username, "انضم ${x.joined}", "+${money(x.earned)} USD", Color.White.copy(alpha = 0.4f))
}

@Composable
fun LeaderRows(list: List<Leader>) {
    Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEachIndexed { i, x ->
            val bg = when (i) { 0 -> c(0xFFFBEB) to c(0xFEFCE8); 1 -> c(0xF8FAFC) to c(0xF9FAFB); 2 -> c(0xFFF7ED) to c(0xFFFBEB); else -> Color.White to Color.White }
            val line = when (i) { 0 -> c(0xFDE68A); 1 -> c(0xE2E8F0); 2 -> c(0xFED7AA); else -> P100 }
            val tile = when (i) { 0 -> c(0xFBBF24) to c(0xEAB308); 1 -> c(0x94A3B8) to c(0x6B7280); 2 -> c(0xFB923C) to c(0xD97706); else -> P400 to P500 }
            val ink = when (i) { 0 -> c(0x92400E); 1 -> c(0x334155); 2 -> c(0x9A3412); else -> P800 }
            Row(Modifier.fillMaxWidth().background(cssGrad(GDir.R, bg.first, bg.second), r16).border(1.dp, line, r16).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) { if (i < 3) T(listOf("🥇", "🥈", "🥉")[i], 20f) else T("#${i + 1}", 11f, 900, P400) }
                LetterTile(x.username, 32, tile.first, tile.second)
                T(x.username, 13f, 800, ink, Modifier.weight(1f), maxLines = 1)
                Column(horizontalAlignment = Alignment.End) { T("\u200E${money(x.earned)} USD", 11f, 900, c(0x059669)); T("${x.count} إحالة", 9f, 700, P400) }
            }
        }
    }
}

@Composable
fun OrderRows(list: List<RecentOrder>, onOpen: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val labels = mapOf("pending" to "قيد الانتظار", "processing" to "قيد التنفيذ", "completed" to "مكتمل", "cancelled" to "ملغي", "rejected" to "مرفوض", "partial" to "تنفيذ جزئي")
    for (o in list.take(3)) Row(Modifier.fillMaxWidth().pressable(0.99f, onOpen).background(Color.White.copy(alpha = 0.5f), r16).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(o.product, 12f, 700, P900, maxLines = 1); T("#${o.id} • ${o.date}", 10f, 400, Muted) }
        Column(horizontalAlignment = Alignment.End) { T("\u200E${money(o.price)} USD", 14f, 800, P600); T(labels[o.status] ?: o.status, 9f, 700, P500) }
    }
}

@Composable
fun ActivityRows(list: List<Activity>) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    for (a in list.take(8)) Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.4f), r16).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(a.title, 11f, 700, P900, maxLines = 1); T("${a.description} • ${a.date}", 10f, 400, Muted, maxLines = 1) }
        a.amount?.let { T("\u200E${if (it < 0) "-" else "+"}${money(Math.abs(it))} USD", 11f, 800, if (it < 0) P600 else Green) }
    }
}

@Composable
fun MonthlyBars(monthly: List<Pair<String, Double>>) {
    if (monthly.isEmpty()) return
    val max = maxOf(0.0001, monthly.maxOf { it.second })
    Column(Modifier.padding(top = 16.dp)) {
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Lucide("calendar", 14.dp, P800); T("آخر ${monthly.size} أشهر", 11f, 400, P800.copy(alpha = 0.8f))
        }
        Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((month, total) in monthly) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val h = maxOf(4, Math.round(total / max * 88).toInt())
                // the column is 96 high including the label, so tall bars shrink like the site's flex items
                Box(Modifier.fillMaxWidth().height(minOf(h, 78).dp).background(cssGrad(GDir.T, P500, c(0xFB7185)), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)))
                T(month.drop(5), 9f, 400, Muted)
            }
        }
    }
}

@Composable
fun IdBadge(id: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { kotlinx.coroutines.delay(2000); copied = false } }
    val w = Color.White
    Column(Modifier.padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T("رقم حسابك", 9f, 700, w.copy(alpha = 0.6f))
        Row(Modifier.background(w.copy(alpha = 0.25f), r16).border(1.dp, w.copy(alpha = 0.25f), r16).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T("\u200EID : $id", 24f, 900, w, spacing = 0.18f)
            Box(Modifier.size(32.dp).background(w.copy(alpha = 0.2f), r12).clickable { clipboard.setText(AnnotatedString(id)); copied = true }, contentAlignment = Alignment.Center) {
                Lucide(if (copied) "check" else "copy", 16.dp, if (copied) c(0x6EE7B7) else w)
            }
        }
        if (copied) T("✓ تم النسخ", 10f, 700, c(0x6EE7B7))
    }
}

@Composable
fun AdminPanelButton(role: String, onClick: () -> Unit) {
    if (role == "none") return
    Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().pressable(0.96f, onClick)
        .background(cssGrad(GDir.BR, c(0x27272A), c(0x18181B), Color.Black), r24).border(1.dp, c(0x3F3F46), r24).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.background(Color.White.copy(alpha = 0.2f), r16).padding(10.dp)) { Lucide("shield", 20.dp, Color.White) }
        Column(Modifier.weight(1f)) { T("لوحة الإدارة", 14f, 800, Color.White); T("دخول حصري للمسؤول", 11f, 400, c(0xA1A1AA)) }
        Lucide("chevron-left", 16.dp, c(0x71717A))
    }
}

/** components/ChangePasswordModal.tsx */
@Composable
fun ChangePasswordModal(onClose: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().background(Color.White, r24).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.background(P100, r12).padding(8.dp)) { Lucide("lock", 16.dp, P600) }
                T("تغيير كلمة المرور", 16f, 800, P900, Modifier.weight(1f))
                Box(Modifier.clickable(onClick = onClose).padding(6.dp)) { Lucide("x", 16.dp, P700) }
            }
            Secret(current, "كلمة المرور الحالية") { current = it }
            Secret(next, "كلمة المرور الجديدة") { next = it }
            Secret(confirm, "تأكيد كلمة المرور الجديدة") { confirm = it }
            error?.let {
                Row(Modifier.fillMaxWidth().border(1.dp, P200, r12).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Lucide("alert-circle", 16.dp, P700); T(it, 12f, 400, P700)
                }
            }
            Box(Modifier.fillMaxWidth().pressable(0.95f) {
                // validation only; saving needs the server
                error = when {
                    current.isEmpty() || next.isEmpty() || confirm.isEmpty() -> "يرجى ملء جميع الحقول"
                    next.length < 4 -> "كلمة المرور قصيرة (4 أحرف على الأقل)"
                    next != confirm -> "تأكيد كلمة المرور غير مطابق"
                    else -> null
                }
            }.background(cssGrad(GDir.R, P500, c(0xE11D48)), r16).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T("حفظ التغييرات", 16f, 700, Color.White) }
        }
    }
}

@Composable
private fun Secret(value: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, Modifier.fillMaxWidth().border(1.dp, P200, r16).padding(horizontal = 16.dp, vertical = 12.dp), singleLine = true,
        textStyle = TextStyle(fontSize = 14.sp), visualTransformation = PasswordVisualTransformation(),
        decorationBox = { field -> Box { if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF)); field() } })
}
