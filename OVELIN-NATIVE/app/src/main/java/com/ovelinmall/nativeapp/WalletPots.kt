package com.ovelinmall.nativeapp

import android.app.AlertDialog
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import java.net.URLEncoder
import java.util.Locale

data class Pot(val id: Int, val name: String, val emoji: String, val color: String, val balance: Double, val target: Double)

private fun c(v: Long) = Color(0xFF000000 or v)
private val P100 = c(0xFCE7F3); private val P300 = c(0xF9A8D4); private val P400 = c(0xF472B6); private val P500 = c(0xEC4899)
private val P600 = c(0xDB2777); private val P700 = c(0xBE185D); private val P800 = c(0x9D174D); private val P900 = c(0x831843)
private val Em500 = c(0x10B981); private val Em600 = c(0x059669); private val Em800 = c(0x065F46); private val Teal = c(0x0D9488)
private val r8 = RoundedCornerShape(8.dp); private val r12 = RoundedCornerShape(12.dp); private val r16 = RoundedCornerShape(16.dp); private val r24 = RoundedCornerShape(24.dp)

private val POT_COLORS = linkedMapOf(
    "from-pink-400 to-pink-500" to (P400 to P500), "from-pink-400 to-indigo-500" to (P400 to c(0x6366F1)),
    "from-amber-400 to-orange-500" to (c(0xFBBF24) to c(0xF97316)), "from-emerald-400 to-teal-500" to (c(0x34D399) to c(0x14B8A6)),
    "from-sky-400 to-blue-500" to (c(0x38BDF8) to c(0x3B82F6)), "from-pink-400 to-red-500" to (P400 to c(0xEF4444))
)
private val POT_EMOJIS = listOf("🐷", "✈️", "🎁", "📱", "👜", "🚗", "🏠", "💍", "🎓", "💎")

@Composable
private fun Input(value: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), number: Boolean = false) {
    BasicTextField(value, onChange, modifier.background(Color.White, r16).padding(horizontal = 12.dp, vertical = 10.dp), singleLine = true,
        textStyle = TextStyle(fontSize = 13.sp, fontWeight = if (number) FontWeight.ExtraBold else FontWeight.Normal),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
        decorationBox = { field -> Box { if (value.isEmpty()) T(hint, 13f, 400, c(0x9CA3AF)); field() } })
}

@Composable
private fun Action(label: String, enabled: Boolean, from: Color, to: Color, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).background(cssGrad(GDir.BR, from, to), r16)
        .clickable(enabled = enabled, onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T(label, 16f, 800, Color.White) }
}

@Composable
private fun Segments(items: List<Pair<String, String>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color.White, r12).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            Row(Modifier.weight(1f).then(if (on) Modifier.cssShadow(1f, 3f, 0f, Color(0x1A000000), 8f) else Modifier).background(Color.White, r8)
                .clickable { onSelect(i) }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Lucide(icon, 14.dp, if (on) P700 else P500); T(label, 12f, 700, if (on) P700 else P500)
            }
        }
    }
}

/** fixed inset-0 bg-black/50, sheet at the bottom */
@Composable
private fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().clickable(onClick = onClose).padding(12.dp), contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().background(Color.White, r24).clickable {}.verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            }
        }
    }
}

@Composable
private fun Close(onClose: () -> Unit) { Box(Modifier.clickable(onClick = onClose)) { Lucide("x", 20.dp, P400) } }

@Composable
fun PotCard(p: Pot, onClick: () -> Unit) {
    val (a, b) = POT_COLORS[p.color] ?: (P400 to P500)
    val pct = if (p.target > 0) minOf(100.0, p.balance / p.target * 100).toFloat() else 0f
    Column(Modifier.fillMaxWidth().pressable(0.99f, onClick).background(cssGrad(GDir.BR, a, b), r16).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T(p.emoji, 24f)
            Column(Modifier.weight(1f)) {
                T(p.name, 14f, 800, Color.White)
                if (p.target > 0) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { T("الهدف", 10f, 400, Color.White); Money(p.target, 10f, 400, Color.White) }
            }
            Column(horizontalAlignment = Alignment.End) {
                Money(p.balance, 16f, 400, Color.White)
                if (p.target > 0) T("${Math.round(pct)}%", 10f, 400, Color.White)
            }
        }
        if (p.target > 0) Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(Color.White))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePotModal(onClose: () -> Unit, onSubmit: (String, String, String, Double) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("🐷") }
    var color by rememberSaveable { mutableStateOf(POT_COLORS.keys.first()) }
    Sheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) { T("جيب جديد", 16f, 800, P900, Modifier.weight(1f)); Close(onClose) }
        Input(name, "اسم الجيب (مثل: سفر الصيف)", { name = it })
        Input(target, "الهدف بالدولار (اختياري)", { target = it }, number = true)
        val t = target.toDoubleOrNull() ?: 0.0
        if (t > 0) Money(t, 14f, 400, P800)
        Column {
            T("الإيموجي", 10f, 700, P700, Modifier.padding(bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (e in POT_EMOJIS) Box(Modifier.size(36.dp).background(if (emoji == e) P600 else Color.White, r12)
                    .then(if (emoji == e) Modifier.border(2.dp, P300, r12) else Modifier).clickable { emoji = e }, contentAlignment = Alignment.Center) { T(e, 18f) }
            }
        }
        Column {
            T("اللون", 10f, 700, P700, Modifier.padding(bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((id, g) in POT_COLORS) Box(Modifier.size(32.dp).background(cssGrad(GDir.BR, g.first, g.second), r12)
                    .then(if (color == id) Modifier.border(2.dp, P900, r12) else Modifier).clickable { color = id })
            }
        }
        Action("إنشاء", name.isNotBlank(), P500, c(0xE11D48)) { onSubmit(name.trim(), emoji, color, t) }
    }
}

@Composable
fun PotActionsModal(pot: Pot, onClose: () -> Unit, onMove: (String, Double) -> Unit, onDelete: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var amount by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val value = amount.toDoubleOrNull() ?: 0.0
    Sheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T(pot.emoji, 24f)
            Column(Modifier.weight(1f)) {
                T(pot.name, 16f, 800, P900)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { T("رصيد الجيب:", 11f, 400, P600); Money(pot.balance, 11f, 400, P600) }
            }
            Close(onClose)
        }
        Segments(listOf("arrow-down-circle" to "إيداع", "arrow-up-circle" to "سحب"), tab) { tab = it }
        Input(amount, "أدخل المبلغ", { amount = it }, number = true)
        if (value > 0) Money(value, 14f, 400, P800)
        Action(if (tab == 0) "إيداع" else "سحب", amount.isNotEmpty(), P500, c(0xE11D48)) { if (value > 0) onMove(if (tab == 0) "deposit" else "withdraw", value) }
        Box(Modifier.fillMaxWidth().clickable {
            AlertDialog.Builder(context).setMessage("سيتم إغلاق الجيب وإرجاع رصيده للمحفظة. متأكد؟")
                .setPositiveButton("موافق") { _, _ -> onDelete() }.setNegativeButton("إلغاء", null).show()
        }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) { T("🗑 إغلاق الجيب", 11f, 700, P600) }
    }
}

/** wallet-extras.tsx — P2PSendQR */
@Composable
fun P2PBody(myUser: String = "", target: String? = null) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var username by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val payload = "ovelin:pay?to=" + URLEncoder.encode(myUser, "UTF-8")
    Segments(listOf("send" to "إرسال", "qr-code" to "استقبال QR"), tab) { tab = it }
    if (tab == 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Input(username, "اسم المستخدم", { username = it }, Modifier.weight(1f))
            Box(Modifier.alpha(if (username.isBlank()) 0.5f else 1f).background(P100, r16).padding(12.dp)) { Lucide("search", 16.dp, P700) }
        }
        if (target != null) Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xECFDF5), c(0xF0FDFA)), r16).border(1.dp, c(0xA7F3D0), r16).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(36.dp).background(Em500, CircleShape), contentAlignment = Alignment.Center) { T(target.take(1).uppercase(), 16f, 800, Color.White) }
            Column(Modifier.weight(1f)) { T("\u200E@$target", 13f, 800, Em800); T("جاهز للاستقبال", 10f, 400, Em600) }
        }
        Input(amount, "أدخل المبلغ", { amount = it }, number = true)
        val value = amount.toDoubleOrNull() ?: 0.0
        if (value > 0) Money(value, 14f, 400, Em800)
        Input(note, "ملاحظة (اختياري)", { note = it })
        // disabled on the site until a recipient has been looked up
        Action("تحويل الآن", target != null && amount.isNotEmpty(), Em500, Teal) {}
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.border(2.dp, c(0xFBCFE8), r16).padding(14.dp)) {
                AsyncImage("https://api.qrserver.com/v1/create-qr-code/?size=240x240&margin=8&data=" + URLEncoder.encode(payload, "UTF-8"), "QR", Modifier.size(192.dp))
            }
            T("\u200E@$myUser", 12f, 700, P700)
            T("اطلب من المرسل مسح هذا الرمز", 10f, 400, P500)
            T("نسخ رابط الدفع", 11f, 700, P600, Modifier.clickable {
                clipboard.setText(AnnotatedString(payload)); Toast.makeText(context, "تم نسخ رابط الدفع", Toast.LENGTH_SHORT).show()
            })
        }
    }
}
