package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

private val P900 = Th.OnSurface
private val P700 = Th.PinkLight
private val P500 = Th.Pink
private val P200 = Th.SurfaceLine
private val box = RoundedCornerShape(16.dp)

private fun Modifier.whiteCard() = fillMaxWidth().background(Th.Surface, RoundedCornerShape(24.dp)).border(1.dp, Th.SurfaceLine, RoundedCornerShape(24.dp)).padding(20.dp)

@Composable
private fun Field(label: String, value: String, placeholder: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(label, 12f, 600, Th.OnSurfaceSoft)
        BasicTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Th.Pink),
            textStyle = tstyle(14f, 400, P900, 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Box(Modifier.background(Th.SurfaceHigh, box).border(1.dp, P200, box).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (value.isEmpty()) T(placeholder, 14f, 400, Th.OnSurfaceMuted)
                    f()
                }
            })
    }
}

@Composable
private fun PinkButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().then(if (enabled) Modifier.pressable(0.97f, onClick) else Modifier)
            .background(rubyBrush(), box, if (enabled) 1f else 0.5f).padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) { T(label, 14f, 700, Color.White) }
}

@Composable
private fun StepHead(text: String, onBack: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(text, 12f, 800, P900, Modifier.weight(1f))
        if (onBack != null) T("رجوع", 10f, 700, P500, Modifier.clickable(onClick = onBack))
    }
}

@Composable
private fun PinkIcon(name: String) {
    Box(Modifier.size(28.dp).background(rubyBrush(), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        Lucide(name, 14.dp, Color.White)
    }
}

/** wallet.tsx — تبويب السحب */
@Composable
fun WithdrawPanel() {
    var step by rememberSaveable { mutableStateOf(1) }
    var method by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val mobile = method in listOf("sudanese", "zain", "mtn")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.whiteCard(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PinkIcon("banknote")
                T("سحب رصيد الإحالة", 14f, 700, P900)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, color) in listOf("إجمالي الإحالات" to Color(0xFF4ADE80), "تم السحب" to Color(0xFFFBBF24), "المتاح للسحب" to Th.PinkLight)) {
                    Column(Modifier.weight(1f).background(color.copy(alpha = 0.14f), box).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(label, 10f, 600, color)
                        T("$0.00", 14f, 900, color)
                    }
                }
            }
            // 2000 SDG / 800 (القيم الافتراضية في كود الموقع)
            T("الحد الأدنى للسحب $2.50 USD • يُسمح فقط بسحب رصيد الإحالة", 10f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth(), align = TextAlign.Center)
        }
        Column(Modifier.whiteCard(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (step) {
                1 -> {
                    StepHead("الخطوة 1 من 3 — اختر طريقة السحب", null)
                    val all = listOf(
                        Triple("sudanese", "سوداني", "sudani"), Triple("zain", "زين", "zain"), Triple("mtn", "MTN", "mtn"),
                        Triple("okash", "أوكاش", "ocash"), Triple("mycash", "ماي كاشي", "cashi"), Triple("binance", "باينانس", "binance")
                    )
                    for (row in all.chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((id, label, icon) in row) {
                            val on = method == id
                            Column(
                                Modifier.weight(1f).pressable { method = id; error = null }.border(1.dp, if (on) P500 else P200, box).padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AsyncImage("file:///android_asset/payment/$icon.jpg", label,
                                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).then(if (on) Modifier.border(2.dp, P500, RoundedCornerShape(12.dp)) else Modifier))
                                T(label, 12f, 700, P700)
                            }
                        }
                    }
                    PinkButton("التالي ← بيانات الحساب") { if (method.isEmpty()) error = "اختر طريقة الدفع أولاً" else { error = null; step = 2 } }
                }
                2 -> {
                    StepHead("الخطوة 2 من 3 — بيانات الحساب") { step = 1; error = null }
                    T("تأكد من صحة البيانات قبل الإرسال — في حال كانت المعلومات خاطئة لا يمكن استرجاع المبلغ بأي حال.", 11f, 700, Color(0xFFFBBF24))
                    if (mobile) {
                        Field("رقم الهاتف", phone, "") { phone = it }
                        T("⚠️ تأكد من الرقم — خطأ في الرقم يعني فقدان المبلغ نهائياً", 10f, 600, Color(0xFFF59E0B))
                    } else {
                        Field(if (method == "binance") "ايدي حساب باينانس" else "رقم الحساب", number, if (method == "binance") "أدخل ID الحساب" else "أدخل رقم الحساب") { number = it }
                        Field("اسم الحساب", name, "الاسم الكامل") { name = it }
                        T("⚠️ تأكد من صحة البيانات — خطأ في المعلومات يعني فقدان المبلغ نهائياً", 10f, 600, Color(0xFFF59E0B))
                    }
                    PinkButton("التالي ← تأكيد المبلغ") {
                        error = when {
                            mobile && phone.isBlank() -> "أدخل رقم الهاتف"
                            !mobile && number.isBlank() -> "أدخل رقم الحساب"
                            !mobile && name.isBlank() -> "أدخل اسم الحساب"
                            else -> null
                        }
                        if (error == null) step = 3
                    }
                }
                else -> {
                    StepHead("الخطوة 3 من 3 — المبلغ والتأكيد") { step = 2; error = null }
                    Field("المبلغ — الحد الأدنى $2.50 USD", amount, "") { v -> if (v.all { it.isDigit() || it == '.' }) amount = v }
                    val value = amount.toDoubleOrNull() ?: 0.0
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("المتاح: $0.00", 10f, 400, P700.copy(alpha = 0.8f))
                        if (value > 0) T("≈ $" + String.format(java.util.Locale.US, "%,.2f", value / 800) + " USD", 10f, 400, Th.OnSurfaceMuted)
                    }
                    if (value > 0 && value < 2000) T("أقل من الحد الأدنى", 10f, 600, Color(0xFFF87171))
                    if (value > 0) T("يتجاوز رصيدك", 10f, 600, Color(0xFFF87171))
                    Column(Modifier.fillMaxWidth().background(Color(0x1AEF4444), box).padding(12.dp)) {
                        T("تنبيه مهم — اقرأ قبل الإرسال", 11f, 700, Color(0xFFFCA5A5))
                        for (l in listOf("تأكد من صحة رقم الحساب / الهاتف قبل الإرسال", "في حالة خطأ في البيانات لا يمكن استرجاع المبلغ بأي حال", "يُسمح فقط بسحب رصيد الإحالة، ويُعالَج الطلب خلال 24 ساعة"))
                            T("• $l", 11f, 400, Color(0xFFF87171))
                    }
                    Row(Modifier.clickable { agreed = !agreed }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(16.dp).background(if (agreed) P500 else Th.SurfaceHigh, RoundedCornerShape(4.dp)).border(1.dp, P500, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                            if (agreed) T("✓", 11f, 900, Color.White, lh = 1f)
                        }
                        T("أؤكد أن جميع البيانات صحيحة وأتحمل المسؤولية الكاملة في حالة الخطأ", 11f, 600, P900, Modifier.weight(1f))
                    }
                    PinkButton("إرسال طلب السحب ✓", false) {}
                }
            }
            error?.let { T(it, 12f, 600, Color(0xFFF87171)) }
        }
    }
}

/** wallet.tsx — سجل المعاملات (حالة بدون بيانات) */
@Composable
fun TransactionHistory() {
    var filter by rememberSaveable { mutableStateOf("الكل") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PinkIcon("activity")
            T("سجل المعاملات", 15f, 800, P900, Modifier.weight(1f))
            Box(Modifier.background(Th.PinkTint, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)) { T("0", 10f, 800, P700) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (f in listOf("الكل", "شحن", "سحوبات", "طلبات", "حوالات", "هدايا")) {
                val on = filter == f
                Box(Modifier.clickable { filter = f }.background(if (on) P500 else Th.Surface, box).border(1.dp, P200, box).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    T(f, 11f, 700, if (on) Color.White else P700)
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Th.Surface, RoundedCornerShape(24.dp)).border(1.dp, Th.SurfaceLine, RoundedCornerShape(24.dp)).padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(bottom = 12.dp).size(64.dp).border(1.dp, Th.SurfaceLine, box), contentAlignment = Alignment.Center) { Lucide("activity", 28.dp, Th.OnSurfaceMuted) }
            T("لا توجد معاملات", 14f, 700, Th.OnSurfaceSoft)
            if (filter != "الكل") T("جرّب تصنيفاً آخر", 11f, 400, Th.OnSurfaceMuted)
        }
    }
}
