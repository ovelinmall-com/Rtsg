package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

private val Red200 = Color(0xFFFECACA)
private val Red100 = Color(0xFFFEE2E2)
private val Red700 = Color(0xFFB91C1C)
private val Gray900 = Color(0xFF111827)
private val Gray500 = Color(0xFF6B7280)

private class Method(val label: String, val subtitle: String, val icon: String, val badge: String, val accent: Color, val shadow: Color, val tag: Color)

/** wallet.tsx — معالج الشحن، الخطوة 1 */
@Composable
fun DepositStepOne() {
    var step by rememberSaveable { mutableStateOf(1) }
    var picked by rememberSaveable { mutableStateOf("bankak") }
    var amount by rememberSaveable { mutableStateOf("") }
    fun pick(icon: String) { if (icon != picked) amount = ""; picked = icon; step = 2 }
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Red200, shape)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Lucide("arrow-down-circle", 20.dp, Color(0xFFDB2777))
                        T("شحن المحفظة", 16f, 900, Color(0xFFBE185D))
                    }
                    T(listOf("اختر طريقة الدفع المناسبة", "أدخل المبلغ المُحوَّل", "أرسل صورة الإيصال")[step - 1], 11f, 400, Color(0xFFF87171))
                }
                Box(Modifier.border(1.dp, Red200, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    T("\u2066$step / 3\u2069", 11f, 900, Color(0xFFDB2777))
                }
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("الطريقة", "المبلغ", "الإيصال").forEachIndexed { i, label ->
                    val active = i == step - 1
                    val done = i < step - 1
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val circle = if (active || done)
                            Modifier.cssShadow(0f, 18f, 4f, Color(0x40B4232E), 100f)
                                .background(cssGrad(GDir.BR, Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFF991B1B)), CircleShape)
                                .border(1.dp, Color(0xFFF87171), CircleShape)
                        else Modifier.background(Color.White, CircleShape).border(1.dp, Color(0xFFE2E8F0), CircleShape)
                        Box(Modifier.size(36.dp).then(circle), contentAlignment = Alignment.Center) {
                            T(if (done) "✓" else "${i + 1}", 12f, 900, if (active || done) Color.White else Color(0xFF94A3B8))
                        }
                        T(label, 10f, 700, if (active || done) Red700 else Color(0xFF94A3B8))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Red100)) {
                            if (active || done) Box(Modifier.fillMaxSize().background(cssGrad(GDir.L, Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFF991B1B))))
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Red200))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step == 1) {
            T("اختر طريقة الدفع", 11f, 700, Color(0xFFEF4444), Modifier.fillMaxWidth(), align = TextAlign.Center, spacing = 0.1f)
            for (m in listOf(
                Method("بنكك", "تحويل عبر بنك الخرطوم", "bankak", "بنك الخرطوم", Color(0xFFB4232E), Color(0x57B4232E), Color(0x1AB4232E)),
                Method("ماي كاشي", "دفع إلكتروني سريع", "cashi", "دفع إلكتروني", Color(0xFFA855F7), Color(0x8CA855F7), Color(0x1AA855F7)),
                Method("أوكاش", "لكل الناس", "ocash", "لكل الناس", Color(0xFF00B488), Color(0x8C00B488), Color(0x1A00B488))
            )) MethodCard(m) { pick(m.icon) }
            Crypto { pick("binance") }
            CryptoAutoDeposit()
            } else {
                val (name, badge, grad) = when (picked) {
                    "cashi" -> Triple("ماي كاشي", "دفع إلكتروني", listOf(Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFFC084FC)))
                    "ocash" -> Triple("أوكاش", "لكل الناس", listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF34D399)))
                    "binance" -> Triple("Binance Pay", "دفع دولي", listOf(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFFBBF24)))
                    else -> Triple("بنكك", "بنك الخرطوم", listOf(Color(0xFF8F1D25), Color(0xFFB4232E), Color(0xFFD3444F)))
                }
                if (step == 2) DepositStepTwo(name, picked, badge, grad, amount, { amount = it }, { step = 1 }) { step = 3 }
                else DepositStepThree(name, picked, amount) { step = 2 }
            }
        }
    }
}

@Composable
private fun Logo(name: String) {
    val s = RoundedCornerShape(12.dp)
    AsyncImage("file:///android_asset/payment/$name.jpg", null, Modifier.size(56.dp).clip(s).border(1.dp, Color(0xFFF3F4F6), s), contentScale = ContentScale.Crop)
}

@Composable
private fun MethodCard(m: Method, onClick: () -> Unit) {
    val s = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth().pressable(0.97f, onClick).cssShadow(4f, 16f, 0f, m.shadow, 16f).clip(s).background(Color.White)
        // border-left: 4px (physical left)
        .drawBehind { drawRect(m.accent, size = Size(4.dp.toPx(), size.height)) }) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Logo(m.icon)
            Column(Modifier.weight(1f)) {
                T(m.label, 18f, 900, Gray900, lh = 1.25f)
                T(m.subtitle, 12f, 400, Gray500)
            }
            Box(Modifier.background(m.tag, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp)) { T(m.badge, 10f, 700, m.accent) }
            // ChevronLeft rotated 180deg
            Lucide("chevron-down", 16.dp, Color(0xFFD1D5DB), Modifier.rotate(-90f))
        }
    }
}

@Composable
private fun Crypto(onBinance: () -> Unit) {
    val s = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(s).background(Color.White).border(1.dp, Red100, s)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp)).border(1.dp, Red100, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Lucide("bitcoin", 24.dp, Red700)
            }
            Column {
                T("العملات الرقمية", 16f, 900, Gray900)
                T("اختر Binance Pay أو إحدى العملات المتاحة", 11f, 400, Gray500)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Red100))
        val b = RoundedCornerShape(16.dp)
        Row(Modifier.padding(12.dp).fillMaxWidth().pressable(0.97f, onBinance).background(Color.White, b).border(1.dp, Red100, b).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Logo("binance")
            Column(Modifier.weight(1f)) {
                T("Binance Pay", 18f, 900, Gray900)
                T("دفع رقمي دولي", 12f, 400, Gray500)
            }
            Box(Modifier.background(Color(0xFFFFFBEB), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) { T("أول طريقة رقمية", 10f, 700, Color(0xFFB45309)) }
        }
    }
}
