package com.ovelinmall.nativeapp

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun c(v: Long) = Color(0xFF000000 or v)
private val P50 = c(0xFDF2F8); private val P100 = c(0xFCE7F3); private val P200 = c(0xFBCFE8)
private val P400 = c(0xF472B6); private val P500 = c(0xEC4899); private val P600 = c(0xDB2777)
private val P700 = c(0xBE185D); private val P900 = c(0x831843)
private val Em50 = c(0xECFDF5); private val Em200 = c(0xA7F3D0); private val Em600 = c(0x059669); private val Em700 = c(0x047857)
private val r12 = RoundedCornerShape(12.dp); private val r16 = RoundedCornerShape(16.dp); private val r24 = RoundedCornerShape(24.dp)

private fun Modifier.fancy(shape: RoundedCornerShape, corner: Float) = fillMaxWidth()
    .cssShadow(20f, 40f, -8f, Color(0x0F000000), corner).clip(shape).background(Color.White).border(2.dp, Color(0x8CC8C8C8), shape)

@Composable
private fun IconTile(icon: String, from: Color, to: Color) {
    Box(Modifier.size(28.dp).background(cssGrad(GDir.BR, from, to), r12), contentAlignment = Alignment.Center) { Lucide(icon, 16.dp, Color.White) }
}

/** wallet-extras.tsx — التذاكر، الإحصائيات، النصائح، الجيوب، كشف الحساب */
@Composable
fun WalletExtras(ticker: Ticker? = null, analytics: Analytics = Analytics(), statement: StatementData? = null) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        CurrencyTicker(ticker)
        AnalyticsCard(analytics)
        Insights()
        Pots()
        Fold("send", c(0x34D399), c(0x14B8A6), "تحويل بين المستخدمين / QR", "أرسل أو استقبل بضغطة") { P2PBody() }
        Statement(statement)
    }
}

@Composable
private fun AnalyticsCard(a: Analytics) {
    var days by rememberSaveable { mutableStateOf(30) }
    Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, Color.White, Color.White.copy(alpha = 0.3f)), r24).border(1.dp, P100, r24).padding(16.dp)) {
        Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconTile("trending-up", P500, c(0xE11D48))
            T("إحصائيات المحفظة", 14f, 800, P900, Modifier.weight(1f))
            for (d in listOf(7, 30, 90)) Box(Modifier.clickable { days = d }.background(if (days == d) P600 else P100, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                T("${d}ي", 10f, 700, if (days == d) Color.White else P700)
            }
        }
        Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Percent("💰", "الادخار", a.savingsRate, c(0x34D399), c(0x22C55E), Modifier.weight(1f))
            Percent("🛍️", "نسبة الإنفاق", a.spendRatio, P400, P500, Modifier.weight(1f))
        }
        Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Total("trending-up", "داخل", Em50, Em200, Em700, c(0x064E3B), a.inflow, Modifier.weight(1f))
            Total("trending-down", "خارج", Color.White, P200, P700, P900, a.outflow, Modifier.weight(1f))
        }
        AnalyticsCharts(a, days)
    }
}

@Composable
private fun Percent(icon: String, label: String, value: Float, from: Color, to: Color, modifier: Modifier) {
    Column(modifier.fancy(r16, 16f).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(icon, 16f)
        T(label, 9f, 700, P600)
        T(String.format(Locale.US, "%.1f%%", value), 14f, 800, P900)
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(P100)) {
            Box(Modifier.fillMaxWidth(value.coerceIn(0f, 100f) / 100f).fillMaxHeight().background(cssGrad(GDir.R, from, to), CircleShape))
        }
    }
}

@Composable
private fun Total(icon: String, label: String, bg: Color, line: Color, head: Color, ink: Color, amount: Double, modifier: Modifier) {
    Column(modifier.background(bg, r16).border(1.dp, line, r16).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Lucide(icon, 12.dp, head); T(label, 10f, 700, head)
        }
        Money(amount, 16f, 400, ink)
    }
}

@Composable
private fun Insights() {
    Box(Modifier.fillMaxWidth().background(P500, r24).padding(2.dp)) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(16.dp)) {
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconTile("sparkles", P500, P600)
                Column(Modifier.weight(1f)) { T("نصائح OVELIN MALL", 14f, 800, P900); T("نصائح ذكية", 9f, 400, P500) }
                Box(Modifier.padding(6.dp)) { Lucide("refresh-ccw", 16.dp, P600) }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Lucide("lightbulb", 12.dp, c(0x64748B)); T("ابدأ بالشحن أو الطلب لتظهر النصائح", 11f, 400, c(0x64748B))
            }
        }
    }
}

@Composable
private fun Fold(icon: String, from: Color, to: Color, title: String, sub: String, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fancy(r24, 24f).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconTile(icon, from, to)
            Column(Modifier.weight(1f)) { T(title, 14f, 800, P900); T(sub, 10f, 400, P500) }
            Lucide(if (open) "chevron-up" else "chevron-down", 16.dp, P400)
        }
        if (open) Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Pots(pots: List<Pot> = emptyList()) {
    var creating by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf<Pot?>(null) }
    Fold("piggy-bank", c(0xFBBF24), c(0xF97316), "جيوب الادخار", if (pots.isNotEmpty()) "${pots.size} جيب نشط" else "وفّر لأهدافك") {
        if (pots.isEmpty()) T("لا توجد جيوب — أنشئ أول جيب ادخار 🎯", 11f, 400, c(0x64748B), Modifier.fillMaxWidth().padding(vertical = 12.dp), align = TextAlign.Center)
        for (p in pots) PotCard(p) { active = p }
        Row(Modifier.fillMaxWidth().clickable { creating = true }.border(2.dp, c(0xF9A8D4), r16).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Lucide("plus", 16.dp, P600); T("جيب جديد", 12f, 700, P600)
        }
    }
    if (creating) CreatePotModal({ creating = false }) { _, _, _, _ -> creating = false }
    active?.let { PotActionsModal(it, { active = null }, { _, _ -> active = null }) { active = null } }
}

@Composable
private fun Statement(data: StatementData?) {
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var from by rememberSaveable { mutableStateOf(fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }.time)) }
    var to by rememberSaveable { mutableStateOf(fmt.format(Calendar.getInstance().time)) }
    Fold("file-text", c(0x38BDF8), c(0x3B82F6), "كشف حساب PDF", "حمّل كشفك الرسمي") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField("من", from, Modifier.weight(1f)) { from = it }
            DateField("إلى", to, Modifier.weight(1f)) { to = it }
        }
        Box(Modifier.fillMaxWidth().background(P100, r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T("احسب الكشف", 12f, 800, P700) }
        if (data != null) StatementResult(data, from, to)
    }
}

@Composable
private fun DateField(label: String, value: String, modifier: Modifier, onPick: (String) -> Unit) {
    val context = LocalContext.current
    Column(modifier) {
        T(label, 10f, 700, P700, Modifier.padding(bottom = 4.dp))
        Box(Modifier.fillMaxWidth().clickable {
            val (y, m, d) = value.split("-").map { it.toInt() }
            DatePickerDialog(context, { _, ny, nm, nd -> onPick(String.format(Locale.US, "%04d-%02d-%02d", ny, nm + 1, nd)) }, y, m - 1, d).show()
        }.background(Color.White, r12).padding(8.dp)) { T("\u200E$value", 12f) }
    }
}

/** wallet.tsx — TxDetailModal + Row */
@Composable
fun TxDetailModal(tx: Tx, title: String, onClose: () -> Unit, onSupport: () -> Unit) {
    val negative = tx.amount < 0
    val (ink, bg) = when (tx.status) {
        "completed" -> Em600 to Em50
        "pending" -> c(0xD97706) to c(0xFFFBEB)
        "rejected" -> P600 to Color.White
        "cancelled" -> c(0x71717A) to c(0xF4F4F5)
        else -> Color.Black to c(0xF4F4F5)
    }
    val status = mapOf("completed" to "مكتملة", "pending" to "قيد المعالجة", "rejected" to "مرفوضة", "cancelled" to "ملغاة")[tx.status] ?: tx.status
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().clickable(onClick = onClose).padding(16.dp), contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().background(Color.White, r24).clickable(enabled = true, onClick = {}).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.background(if (negative) P100 else c(0xD1FAE5), r16).padding(10.dp)) {
                            Lucide(if (negative) "arrow-up-right" else "arrow-down-left", 20.dp, if (negative) P600 else Em600)
                        }
                        Column(Modifier.weight(1f)) { T(title, 16f, 800, P900); T("معاملة #${tx.id}", 10f, 400, P700.copy(alpha = 0.7f)) }
                        Box(Modifier.clickable(onClick = onClose).padding(6.dp)) { Lucide("x-circle", 16.dp, P500) }
                    }
                    Column(Modifier.padding(top = 16.dp).fillMaxWidth().background(cssGrad(GDir.BR, if (negative) Color.White else Em50, if (negative) Color.White else c(0xF0FDFA)), r16).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        T("المبلغ", 11f, 700, P700.copy(alpha = 0.7f), Modifier.padding(bottom = 4.dp))
                        Money(Math.abs(tx.amount), 30f, 400, if (negative) P600 else Em600, sign = if (negative) "-" else "+")
                    }
                    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Info("الحالة") { Box(Modifier.background(bg, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) { T(status, 10f, 800, ink) } }
                        tx.method?.let { Info("الطريقة") { T(it, 12f, 700, P900) } }
                        tx.reference?.let { Info("المرجع") { T("\u200E$it", 10f, 700, P900) } }
                        Info("تاريخ العملية") { T("${tx.date} · ${tx.time}", 12f, 700, P900) }
                    }
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f).clickable(onClick = onSupport).border(1.dp, P200, r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T("فتح تذكرة دعم", 12f, 700, P700) }
                        Box(Modifier.weight(1f).clickable(onClick = onClose).background(cssGrad(GDir.R, P500, c(0xE11D48)), r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T("تم", 12f, 700, Color.White) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Info(label: String, value: @Composable () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            T(label, 12f, 400, P700.copy(alpha = 0.7f), Modifier.weight(1f))
            value()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(P50))
    }
}
