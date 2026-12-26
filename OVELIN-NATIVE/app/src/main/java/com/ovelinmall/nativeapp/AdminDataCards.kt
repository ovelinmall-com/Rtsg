package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val R8 = RoundedCornerShape(8.dp)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Muted = Color(0xFF8A5C73)
private val Emerald = listOf(0xFF10B981, 0xFF16A34A)

private fun Modifier.fancy(border: Color = Color(0x8CC8C8C8)) = fillMaxWidth().background(Color.White, R16).border(2.dp, border, R16)

@Composable
private fun Btn(label: String, fg: Long, modifier: Modifier, bg: List<Long>? = null, icon: String? = null, onClick: () -> Unit = {}) {
    val base = modifier.clickable(onClick = onClick)
    val styled = if (bg != null) base.background(cssGrad(GDir.R, Color(bg[0]), Color(bg[1])), R12) else base.background(Color.White, R12).border(1.dp, c(0xFBCFE8), R12)
    Row(styled.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Lucide(icon, 12.dp, c(fg))
        T(label, 10f, 700, c(fg))
    }
}

@Composable
private fun Field(hint: String) {
    var v by remember { mutableStateOf("") }
    BasicTextField(v, { v = it }, Modifier.fillMaxWidth(), textStyle = tstyle(12f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (v.isEmpty()) T(hint, 12f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Line(label: String, value: String = "—", color: Long = 0x831843) = Row(Modifier.fillMaxWidth()) {
    T(label, 11f, 600, c(0xBE185D), Modifier.weight(1f))
    T(value, 11f, 700, c(color))
}

/** UsersTab card (preview values) */
@Composable
fun AdminUserCard() {
    var edit by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fancy().clip(R16)) {
        Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xDB2777), c(0xE11D48), c(0xBE185D))).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(32.dp).background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { T("—", 14f, 900, Color.White) }
            T("@—", 14f, 800, Color.White, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                T("$— USD", 14f, 900, Color.White)
                T("إحالة: $— USD", 10f, 400, Color.White.copy(alpha = 0.7f))
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                T("ID :", 10f, 700, c(0xEC4899))
                T("—", 16f, 900, c(0x831843), Modifier.weight(1f), spacing = 0.1f)
                Lucide("copy", 14.dp, c(0xDB2777))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((label, fg, bg) in listOf(Triple("الطلبات", 0x831843L, 0xFFFFFFL), Triple("الإحالات", 0x881337L, 0xFFFFFFL), Triple("VIP", 0x78350FL, 0xFFFBEBL))) {
                    Column(Modifier.weight(1f).background(c(bg), R12).border(1.dp, c(0xFCE7F3), R12).padding(vertical = 6.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(label, 9f, 700, c(fg))
                        T("—", 14f, 900, c(fg))
                    }
                }
            }
            Line("الانضمام"); Line("آخر ظهور"); Line("البريد")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn("تعديل المحفظة", 0xBE185D, Modifier.weight(1f), icon = "wallet") { edit = if (edit == "w") null else "w" }
                Btn("رصيد الإحالة", 0xBE185D, Modifier.weight(1f), icon = "trending-up") { edit = if (edit == "r") null else "r" }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn("تجميد الحساب", 0xBE185D, Modifier.weight(1f), icon = "shield-check")
                Btn("فتح دردشة", 0xBE185D, Modifier.weight(1f), icon = "message-circle")
            }
            if (edit != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Field(if (edit == "w") "رصيد المحفظة" else "رصيد الإحالة") }
                Btn("حفظ", 0xFFFFFF, Modifier.width(64.dp), listOf(0xFFEC4899, 0xFFE11D48))
            }
        }
    }
}

/** DepositRequestsTab card (preview values) */
@Composable
fun AdminDepositCard() {
    var reject by remember { mutableStateOf(false) }
    Column(Modifier.fancy(c(0xFDE68A)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).background(c(0xFCE7F3), R12))
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("@—", 14f, 800, c(0x831843))
                    T("بانتظار المراجعة", 10f, 700, c(0xB45309), Modifier.background(c(0xFEF3C7), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
                }
                T("—", 10f, 400, Muted)
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    T("$— USD", 12f, 700, c(0x831843)); T("—", 11f, 400, c(0xDB2777))
                }
            }
        }
        Column(Modifier.fillMaxWidth().border(1.dp, c(0xFCE7F3), R12), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { Lucide("image-plus", 28.dp, c(0xF9A8D4)) }
            T("اضغط لعرض الإيصال كاملاً", 10f, 700, c(0xDB2777), Modifier.padding(vertical = 4.dp))
        }
        if (reject) Column(Modifier.fillMaxWidth().border(1.dp, c(0xFBCFE8), R12).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("سبب الرفض (يُرسل للمستخدم)", 12f, 700, c(0x831843))
            Field("مثال: الإيصال غير واضح أو الحساب غير صحيح")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("تأكيد الرفض", 0xFFFFFF, Modifier.weight(1f), listOf(0xFFDB2777, 0xFFDB2777))
                Btn("إلغاء", 0xBE185D, Modifier.width(72.dp)) { reject = false }
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("✅ قبول وشحن المحفظة", 0xFFFFFF, Modifier.weight(1f), Emerald)
            Btn("❌ رفض", 0xBE185D, Modifier.weight(1f)) { reject = true }
        }
    }
}

/** ReferralWithdrawalsTab card (preview values) */
@Composable
fun AdminWithdrawCard() {
    Column(Modifier.fancy().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                T("@—", 16f, 700, c(0x831843)); T("—", 10f, 400, Muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                T("$— USD", 14f, 800, c(0xE11D48))
                T("قيد الانتظار", 10f, 700, c(0xB45309), Modifier.background(c(0xFEF3C7), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
            }
        }
        Column(Modifier.fillMaxWidth().border(1.dp, c(0xFCE7F3), R12).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Line("طريقة الدفع"); Line("رقم الحساب"); Line("اسم الحساب"); Line("رصيد الإحالة وقت الطلب", "$— USD", 0x15803D)
        }
        Field("ملاحظات الأدمن (اختياري — تُرسل للمستخدم عند الرفض)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("موافقة", 0xFFFFFF, Modifier.weight(1f), Emerald, "check-circle-2")
            Btn("رفض", 0xFFFFFF, Modifier.weight(1f), listOf(0xFFF43F5E, 0xFFDC2626), "x")
        }
    }
}
