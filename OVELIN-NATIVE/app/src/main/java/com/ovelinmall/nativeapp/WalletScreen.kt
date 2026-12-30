package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.util.Locale

data class WalletData(
    val balance: Double = 0.0, val totalDeposits: Double = 0.0, val totalSpent: Double = 0.0,
    val referralBalance: Double = 0.0, val pendingCount: Int = 0, val updatedAt: String = "—", val vipTier: String? = null
)

private fun usd(v: Double) = "$" + String.format(Locale.US, "%,.2f", v)

/** pages/wallet.tsx */
@Composable
fun WalletScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var loaded by remember { mutableStateOf<Pair<WalletData, List<Tx>>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val signedIn = Session.user != null
    LaunchedEffect(signedIn, reload, WalletConfig.version) {
        if (signedIn) WalletConfig.load()
        if (signedIn) runCatching { loadWallet() }.onSuccess { loaded = it; failed = false }.onFailure { failed = true }
        else loaded = null
    }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize()) {
            PageHeader("المحفظة", "رصيدك ومعاملاتك", onBack, light = true)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!signedIn) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Lucide("wallet", 48.dp, Color(0xFFF472B6))
                            T("سجّل دخولك لرؤية محفظتك", 16f, 700, Color(0xFF831843))
                            TabButton("تسجيل الدخول", "wallet", true, Modifier.fillMaxWidth()) { onNavigate("/login") }
                        }
                        return@Column
                    }
                    if (failed) T("تعذر تحديث المحفظة — اضغط زر التحديث", 12f, 600, Color(0xFFDC2626))
                    // "—" until the first answer arrives, never a fake zero balance
                    val data = loaded?.first
                    if (data != null) BalanceCard(data) { reload++ }
                    else TabButton(if (failed) "إعادة المحاولة" else "جاري التحميل…", "refresh-ccw", false, Modifier.fillMaxWidth()) { reload++ }
                    val health = WalletHealth()
                    HealthAndForecast(health)
                    DistributionCard(health)
                    var tab by rememberSaveable { mutableStateOf("deposit") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TabButton("شحن", "arrow-down-circle", tab == "deposit", Modifier.weight(1f)) { tab = "deposit" }
                        TabButton("سحب", "banknote", tab == "withdraw", Modifier.weight(1f)) { tab = "withdraw" }
                    }
                    if (tab == "deposit") DepositStepOne() else WithdrawPanel()
                    TransactionHistory(loaded?.second ?: emptyList(), onSupport = { onNavigate("/support/new") })
                    WalletExtras()
                }
                FooterBlock()
            }
        }
        BottomNav("/wallet", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun TabButton(label: String, icon: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val base = modifier.pressable(onClick = onClick)
    val shape = RoundedCornerShape(16.dp)
    val styled = if (active) base.background(cssGrad(GDir.R, Color(0xFFEC4899), Color(0xFFE11D48)), shape)
        else base.background(Color.White, shape).border(1.dp, Color(0xFFFBCFE8), shape)
    Row(styled.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Lucide(icon, 16.dp, if (active) Color.White else Color(0xFFBE185D))
        T(label, 14f, 700, if (active) Color.White else Color(0xFFBE185D))
    }
}

private fun white(a: Float) = Color.White.copy(alpha = a)

@Composable
fun BalanceCard(w: WalletData, onRefresh: () -> Unit) {
    var hidden by remember { mutableStateOf(false) }
    val spent = if (w.totalDeposits > 0) minOf(100.0, w.totalSpent / w.totalDeposits * 100).toFloat() else 0f
    fun money(v: Double) = if (hidden) "•••••• USD" else usd(v) + " USD"
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().cssShadow(24f, 60f, -12f, Color(0x99F43F5E), 32f).clip(shape)) {
        AsyncImage("file:///android_asset/ovelin-bag.jpg", null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(cssGradDeg(135f, listOf(0f to Color(0xB8DC1432), 0.55f to Color(0x80B40A28), 1f to Color(0x2EA0051E)))))
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp, 28.dp).background(cssGrad(GDir.BR, Color(0xCCFDE047), Color(0x99FBBF24)), RoundedCornerShape(6.dp))
                        .border(1.dp, white(0.3f), RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(2) { Box(Modifier.size(6.dp, 4.dp).background(Color(0x6678350F), RoundedCornerShape(1.dp))) }
                        } }
                    }
                }
                Column(Modifier.padding(start = 10.dp).weight(1f)) {
                    T("OVELIN", 10f, 700, white(0.7f), spacing = 0.1f)
                    T("محفظتي", 12f, 900, white(0.9f))
                }
                w.vipTier?.let { Lucide("crown", 10.dp, Color(0xFFFFD700)); T(" $it  ", 9f, 900, Color(0xFFFFD700)) }
                Box(Modifier.size(8.dp).background(Color(0xCCFBCFE8), CircleShape))
                T("مباشر", 9f, 700, white(0.7f), Modifier.padding(start = 4.dp, end = 8.dp))
                Box(Modifier.pressable(0.9f, onRefresh).background(white(0.1f), RoundedCornerShape(12.dp)).padding(6.dp)) {
                    Lucide("refresh-ccw", 14.dp, Color.White)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                T("الرصيد المتاح", 10f, 600, white(0.6f))
                Box(Modifier.pressable(0.9f) { hidden = !hidden }.background(white(0.12f), RoundedCornerShape(8.dp)).padding(4.dp)) {
                    Lucide(if (hidden) "eye-off" else "eye", 14.dp, white(0.7f))
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                T(if (hidden) "••••••" else usd(w.balance), 48f, 600, Color.White, lh = 1.1f)
                T("USD", 12f, 400, white(0.8f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("clock", 10.dp, white(0.5f))
                T("آخر تحديث ${w.updatedAt}", 9f, 400, white(0.5f))
                if (w.pendingCount > 0) T("${w.pendingCount} معلّق", 8f, 700, Color(0xFFFEF08A))
            }
            T("جميع أرصدة المحفظة معروضة بالدولار الأمريكي", 9f, 400, white(0.6f), Modifier.padding(top = 4.dp))

            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val bar = if (spent > 80) cssGrad(GDir.R, Color(0xFFFBBF24), Color(0xFFEF4444))
                    else if (spent > 50) cssGrad(GDir.R, Color(0xFFFDE68A), Color(0xFFFBBF24))
                    else cssGrad(GDir.R, Color(0xFF86EFAC), Color(0xFF4ADE80))
                Meter("نسبة الإنفاق", spent, bar, hidden, Modifier.weight(1f))
                if (w.totalDeposits > 0) Meter("المتبقي", 100f - spent, cssGrad(GDir.R, Color(0xFF818CF8), Color(0xFFC084FC)), hidden, Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("إجمالي الإيداع", money(w.totalDeposits), "arrow-down-circle", Color(0xFF34D399), Color(0xFF6EE7B7), Modifier.weight(1f))
                Stat("إجمالي المصروف", money(w.totalSpent), "arrow-up-circle", Color(0xFFFB7185), Color(0xFFFDA4AF), Modifier.weight(1f))
            }
            if (w.referralBalance > 0) {
                Row(
                    Modifier.padding(top = 12.dp).fillMaxWidth().background(Color(0xEB140C1C), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0x47FFD700), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    T("👑", 14f)
                    Column(Modifier.padding(start = 8.dp).weight(1f)) {
                        T("رصيد الإحالة", 9f, 900, Color(0xFFFFD700))
                        T("يُكمّل رصيدك الرئيسي تلقائياً", 8f, 400, white(0.45f))
                    }
                    T(money(w.referralBalance), 12f, 900, Color(0xFFFFD700))
                }
            }
            Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(1.dp).background(white(0.1f)))
            Row(Modifier.padding(top = 12.dp).fillMaxWidth().alpha(0.35f), verticalAlignment = Alignment.CenterVertically) {
                T("\u200EOVELIN MALL  ●●●●  ●●●●  ●●●●  0001", 9f, 400, Color.White, Modifier.weight(1f), spacing = 0.18f)
                for (s in listOf(8, 12, 16)) Box(Modifier.padding(start = 3.dp).size(s.dp).border(1.dp, white(0.6f), CircleShape))
            }
        }
    }
}

@Composable
private fun Meter(label: String, pct: Float, brush: androidx.compose.ui.graphics.Brush, hidden: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.background(white(0.08f), shape).border(1.dp, white(0.12f), shape).padding(horizontal = 12.dp, vertical = 8.dp)) {
        T(label, 8f, 600, white(0.55f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(white(0.15f))) {
                Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(brush))
            }
            T(if (hidden) "••%" else "${Math.round(pct)}%", 10f, 900, Color.White)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, icon: String, tint: Color, iconColor: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.background(white(0.10f), shape).border(1.dp, white(0.14f), shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(32.dp).background(tint.copy(alpha = 0.2f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Lucide(icon, 16.dp, iconColor)
        }
        Column {
            T(label, 8f, 600, white(0.55f))
            T(value, 12f, 400, Color.White)
        }
    }
}
