package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

private val R100 = Color(0xFFFEE2E2)
private val R200 = Color(0xFFFECACA)
private val R400 = Color(0xFFF87171)
private val R700 = Color(0xFFB91C1C)
private val R900 = Color(0xFF7F1D1D)
private fun w(a: Float) = Color.White.copy(alpha = a)

/** القيمة الافتراضية لسعر الصرف في كود الموقع */
private fun usdAmount(amount: String, binance: Boolean): Double = (amount.toDoubleOrNull() ?: 0.0) / (if (binance) 1.0 else WalletConfig.rate ?: Double.POSITIVE_INFINITY)
private fun dollars(v: Double) = "$" + String.format(java.util.Locale.US, "%,.2f", v)

@Composable
private fun BackLink(onClick: () -> Unit) {
    Row(Modifier.clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Lucide("chevron-down", 14.dp, Color(0xFFEF4444), Modifier.rotate(90f))
        T("رجوع", 12f, 700, Color(0xFFEF4444))
    }
}

@Composable
private fun BigButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val s = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().then(if (enabled) Modifier.pressable(0.97f, onClick) else Modifier)
            .cssShadow(12f, 30f, 0f, Color(0x57B4232E).copy(alpha = if (enabled) 0.34f else 0.15f), 16f)
            .background(cssGradDeg(135f, listOf(0f to R900, 0.55f to Color(0xFFB4232E), 1f to Color(0xFFEF4444))), s, if (enabled) 1f else 0.45f)
            .padding(vertical = 16.dp), contentAlignment = Alignment.Center
    ) { T(label, 16f, 900, Color.White) }
}

@Composable
private fun GlassPanel(label: String, value: String, extra: @Composable () -> Unit = {}) {
    val s = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().background(w(0.14f), s).border(1.dp, w(0.22f), s).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            T(label, 10f, 600, w(0.55f))
            T(value, 14f, 700, Color.White)
        }
        extra()
    }
}

/** بيانات الحساب تأتي من السيرفر في الموقع، لذلك تظهر "—" إلى أن يتم الربط */
@Composable
fun DepositStepTwo(method: String, icon: String, badge: String, gradient: List<Color>, amount: String, onAmount: (String) -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    val binance = icon == "binance"
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackLink(onBack)
        val card = RoundedCornerShape(24.dp)
        Column(Modifier.fillMaxWidth().clip(card).background(cssGrad(GDir.BR, gradient)).drawBehind {
            val step = 11.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) { drawCircle(w(0.04f), 1.dp.toPx(), Offset(x, y)); x += step }
                y += step
            }
            fun orb(c: Offset, r: Float, a: Float) = drawCircle(Brush.radialGradient(listOf(w(a), w(0f)), c, r), r, c)
            orb(Offset(40.dp.toPx(), 40.dp.toPx()), 104.dp.toPx() * 0.9f, 0.18f)
            orb(Offset(size.width - 40.dp.toPx(), size.height - 24.dp.toPx()), 72.dp.toPx() * 0.85f, 0.12f)
        }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AsyncImage("file:///android_asset/payment/$icon.jpg", null, Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).border(2.dp, w(0.3f), RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    T(method, 16f, 900, Color.White, lh = 1.25f)
                    T("حوّل المبلغ لهذا الحساب", 10f, 400, w(0.6f))
                }
                Box(Modifier.background(w(0.22f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) { T(badge, 10f, 900, w(0.9f)) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(cssGrad(GDir.R, Color.Transparent, w(0.3f), Color.Transparent)))
            val account = WalletConfig.accounts?.get(WalletConfig.methodId(icon))
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            GlassPanel("اسم الحساب", account?.name ?: "—")
            GlassPanel(if (binance) "ايدي الحساب" else "رقم الحساب", account?.number ?: "—") {
                Row(Modifier.clickable { account?.let { clipboard.setText(androidx.compose.ui.text.AnnotatedString(it.number)) } }.background(w(0.2f), RoundedCornerShape(12.dp)).border(1.dp, w(0.3f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    T("نسخ", 11f, 900, Color.White)
                }
            }
        }
        val box = RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth().background(Color.White, box).border(1.dp, R100, box).padding(20.dp)) {
            T(if (binance) "المبلغ بالدولار" else "المبلغ المُراد شحنه", 10f, 900, R400, Modifier.padding(bottom = 8.dp), spacing = 0.18f)
            if (binance) {
                Row(Modifier.padding(bottom = 8.dp).fillMaxWidth().background(Color(0xFFFFFBEB), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    T("الرصيد والإجماليات بالدولار", 11f, 700, Color(0xFFB45309))
                    T("سعر الصرف الحالي", 11f, 400, Color(0xFFF59E0B))
                }
            }
            T(if (binance) "مبلغ التحويل بالدولار" else "مبلغ التحويل بالجنيه السوداني", 12f, 900, Color(0xFF334155), Modifier.padding(bottom = 6.dp))
            BasicTextField(
                amount, { v -> if (v.all { it.isDigit() || it == '.' }) onAmount(v) }, Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = tstyle(20f, 700, Color(0xFF0F172A), 1.4f, TextAlign.Left, 0f, false, null, null).copy(textDirection = TextDirection.Ltr),
                decorationBox = { field ->
                    Row(Modifier.border(2.dp, R200, box), verticalAlignment = Alignment.CenterVertically) {
                        T(if (binance) "USD" else "SDG", 14f, 900, R700, Modifier.padding(horizontal = 16.dp))
                        Box(Modifier.weight(1f).padding(16.dp)) { field() }
                    }
                }
            )
        }
        val usd = usdAmount(amount, binance)
        if (usd > 0) {
            Row(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, Color.White, Color(0xFFFEF2F2), Color.White), box).border(1.dp, R200, box).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(40.dp).background(cssGrad(GDir.BR, Color(0xFFEF4444), Color(0xFF991B1B)), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Lucide("sparkles", 20.dp, Color.White) }
                Column(Modifier.weight(1f)) {
                    T("بعد اعتماد الشحن", 10f, 600, Color(0xFFDC2626))
                    T("سيصبح رصيدك", 14f, 900, Color(0xFF1E293B))
                }
                // الرصيد الحالي 0 إلى أن يتم الربط
                Box(Modifier.background(Color.White, RoundedCornerShape(12.dp)).border(1.dp, R100, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) { T(dollars(usd), 14f, 900, Color(0xFF991B1B)) }
            }
        }
        if (!binance) {
            Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, Color.White, Color(0xFFFFF1F2), Color.White), box).border(1.dp, Color(0xFFFFE4E6), box).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("الحد الأدنى للشحن العادي", 10f, 700, Color(0xFF64748B))
                    T("٠ جنيه سوداني", 16f, 900, Color(0xFF881337))
                }
                Column(Modifier.background(Color.White, RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFFFE4E6), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    T("سعر الصرف المعتمد", 9f, 600, Color(0xFF64748B))
                    T("\u20661 USD = " + (WalletConfig.rate?.toLong() ?: "—") + " SDG\u2069", 12f, 900, Color(0xFF9F1239))
                }
            }
        }
        val account = WalletConfig.accounts?.get(WalletConfig.methodId(icon))
        if (WalletConfig.accounts != null && account == null) T("طريقة الدفع دي غير متاحة حالياً", 12f, 700, R700)
        BigButton("التالي — رفع الإيصال →", account != null && (amount.toDoubleOrNull() ?: 0.0) > 0, onNext)
    }
}

@Composable
fun DepositStepThree(method: String, icon: String, amount: String, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<android.net.Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { if (it != null) { picked = it; error = null } }
    val box = RoundedCornerShape(16.dp)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackLink(onBack)
        Column(Modifier.fillMaxWidth().background(Color.White, box).border(1.dp, R100, box)) {
            T("ملخص طلب الشحن", 10f, 900, R400, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), spacing = 0.1f)
            Box(Modifier.fillMaxWidth().height(1.dp).background(R100))
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage("file:///android_asset/payment/$icon.jpg", null, Modifier.size(48.dp).clip(box).border(2.dp, R100, box), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    T(method, 14f, 900, R900)
                    T("اسم الحساب: " + (WalletConfig.accounts?.get(WalletConfig.methodId(icon))?.name ?: "—"), 10f, 600, Color(0xFF475569))
                    T(WalletConfig.accounts?.get(WalletConfig.methodId(icon))?.number ?: "—", 11f, 400, R700)
                }
                T(dollars(usdAmount(amount, icon == "binance")) + " USD", 24f, 400, R900)
            }
        }
        T("صورة الإيصال", 14f, 900, R900)
        Column(
            Modifier.fillMaxWidth().clickable(enabled = !busy && !sent) { picker.launch("image/*") }.border(2.dp, R200, box).padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Lucide("image-up", 32.dp, R400)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (picked != null) AsyncImage(picked, null, Modifier.height(160.dp))
                T(if (picked != null) "تم اختيار الصورة — اضغط لتغييرها" else "اضغط لرفع صورة الإيصال", 14f, 700, R700)
                T("PNG أو JPG · حتى 20 ميجا", 11f, 400, R400)
            }
        }
        error?.let { T(it, 12f, 700, R700) }
        if (sent) T("طلبك قيد المراجعة", 16f, 900, Color(0xFF15803D))
        BigButton(if (busy) "جاري الإرسال…" else "تأكيد طلب الشحن", picked != null && !busy && !sent) {
            val uri = picked ?: return@BigButton
            busy = true; error = null
            scope.launch {
                val path = runCatching { Session.uploadReceipt(receiptJpeg(context, uri)) }.getOrNull()
                error = if (path == null) "فشل رفع الصورة" else Session.send("/api/wallet/deposit", org.json.JSONObject()
                    .put("method", WalletConfig.methodId(icon))
                    .put("amount", String.format(java.util.Locale.US, "%.2f", amount.toDouble()))
                    .put("receiptPath", path))
                busy = false
                if (error == null) { sent = true; WalletConfig.version++ }
            }
        }
    }
}
