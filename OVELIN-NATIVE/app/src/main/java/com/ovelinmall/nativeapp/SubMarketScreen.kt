package com.ovelinmall.nativeapp

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val SM_RED = Color(0xFFDC2626)
private val SM_RED_DARK = Color(0xFFB91C1C)
private val SM_RED_LINE = Color(0xFFDB2777)
private val SM_INK = Color(0xFF1F2937)

/**
 * Subscription platform page: the same hero as the game pages, then the platform's official plans as red squares
 * (the Free Fire gems look). Buying checks the wallet and opens the chat with الدعم الفني.
 */
@Composable
fun SubMarketScreen(slug: String, onNavigate: (String) -> Unit) {
    val pl = SubCatalog.get(slug)
    if (pl == null) { LaunchedEffect(Unit) { onNavigate("/") }; return }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by androidx.compose.runtime.saveable.rememberSaveable(slug) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pick = pl.plans.firstOrNull { it.id == selected }
    val page = remember(slug) { GamePage(pl.name, pl.image.orEmpty(), pl.name.uppercase(), "اختر خطة اشتراكك", "✨", "", emptyList()) }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp)) {
            Hero(page)
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 40.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((icon, label) in listOf("zap" to "تفعيل سريع", "shield-check" to "ضمان كامل", "crown" to "خطط رسمية", "headphones" to "دعم 24/7")) {
                        Row(Modifier.background(cssGradDeg(135f, listOf(0f to Color(0x14DC2626), 1f to Color(0x0FBE185D))), CircleShape).border(1.5.dp, Color(0x59DC2626), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Lucide(icon, 14.dp, SM_RED); T(label, 12f, 700, SM_INK, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f).height(1.dp).background(cssGrad(GDir.L, Color(0xFFFCA5A5), Color.Transparent)))
                    T("اختر خطتك", 14f, 700, SM_INK, Modifier.padding(horizontal = 8.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(cssGrad(GDir.R, Color(0xFFF9A8D4), Color.Transparent)))
                }
                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (row in pl.plans.chunked(2)) Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (p in row) SmPlanCell(p, p.id == selected, Modifier.weight(1f).fillMaxHeight()) { selected = if (selected == p.id) null else p.id }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (pick != null) {
                    Row(Modifier.padding(top = 16.dp).fillMaxWidth().border(1.dp, Color(0xFFFECACA), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            T("${pl.name} — ${pick.name}", 14f, 800, SM_INK, maxLines = 2)
                            T(smDuration(pick.months), 11f, 600, Color(0xFF6B7280))
                        }
                        T(if (pick.price <= 0.0) "حسب الطلب" else "$" + fmtMoney(pick.price) + " USD", 18f, 900, SM_RED)
                    }
                    Row(
                        Modifier.padding(top = 12.dp).fillMaxWidth().alpha(if (busy) 0.6f else 1f).pressable(0.97f) {
                            if (busy) return@pressable
                            if (Session.user == null) { onNavigate("/login"); return@pressable }
                            busy = true
                            scope.launch {
                                val (err, tid) = FFMarket.buySub(slug, pick.id)
                                busy = false
                                if (err != null) Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
                                else if (tid != null) { selected = null; onNavigate("/chat/$tid") }
                            }
                        }.background(cssGrad(GDir.R, SM_RED, Color(0xFFBE185D)), CircleShape).padding(vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Lucide("message-square", 18.dp, Color.White)
                        T(if (busy) "جارٍ الفحص…" else "اشتراك الآن", 16f, 800, Color.White)
                    }
                    T("يتم فحص رصيد محفظتك ثم تُفتح محادثة مع الدعم الفني لإتمام التفعيل.", 11f, 400, Color(0xFF6B7280), Modifier.padding(top = 8.dp).fillMaxWidth(), align = TextAlign.Center)
                }
            }
        }
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

private fun smDuration(m: Int) = if (m <= 0) "باقة واحدة" else if (m == 24) "اشتراك سنتين" else if (m == 1) "اشتراك شهر واحد" else if (m == 12) "اشتراك سنة (12 شهراً)" else "اشتراك $m أشهر"

@Composable
private fun SmPlanCell(p: SubPlan, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier.pressable(0.95f, onClick)
            .then(if (on) Modifier.cssShadow(0f, 16f, 4f, Color(0x73DC2626), 20f) else Modifier)
            .background(if (on) Color(0xFFFEF2F2) else Color.White, shape)
            .border(2.dp, if (on) SM_RED else SM_RED_LINE, shape)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // red badge with a soft ring, instead of the gem
            Box(Modifier.size(52.dp).background(Color(0x1ADC2626), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(40.dp).background(cssGrad(GDir.BR, Color(0xFFEF4444), Color(0xFFBE123C)), CircleShape).border(1.5.dp, Color(0x66FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                    Lucide(p.icon, 20.dp, Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))
            T(p.name, 13f, 900, if (on) SM_RED else SM_INK, align = TextAlign.Center, lh = 1.25f, maxLines = 2)
            if (p.note.isNotEmpty()) T(p.note, 10f, 500, Color(0xFF6B7280), Modifier.padding(top = 2.dp), align = TextAlign.Center, lh = 1.3f, maxLines = 2)
            Spacer(Modifier.height(8.dp))
            T(if (p.months <= 0) "باقة" else if (p.months == 1) "شهر" else if (p.months == 12) "سنة" else if (p.months == 24) "سنتان" else "${p.months} أشهر", 10f, 700, SM_RED_DARK,
                Modifier.background(Color(0xFFFEE2E2), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp))
            Spacer(Modifier.height(6.dp))
            if (p.price <= 0.0) T("حسب الطلب", 15f, 900, SM_RED, lh = 1.1f)
            else {
                T("$" + fmtMoney(p.price), 20f, 900, SM_RED, lh = 1.1f)
                T("USD", 9f, 700, Color(0xFF9CA3AF))
            }
        }
        if (p.best) T("الأكثر طلباً", 9f, 900, Color.White, Modifier.align(AbsoluteAlignment.TopRight).padding(8.dp)
            .background(cssGrad(GDir.R, Color(0xFFEF4444), Color(0xFFBE185D)), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
