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
import coil.compose.AsyncImage

private fun c(v: Long) = Color(0xFF000000 or v)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Card = Modifier.fillMaxWidth().background(Color.White, R16).border(1.dp, Color(0xFFFCE7F3), R16).padding(16.dp)

@Composable
private fun Check(on: Boolean) = Box(Modifier.size(20.dp).background(if (on) c(0xDB2777) else Color.White, RoundedCornerShape(4.dp)).border(1.dp, c(if (on) 0xDB2777 else 0x9CA3AF), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
    if (on) T("✓", 13f, 900, Color.White, lh = 1f)
}

/** pages/admin/payment-methods.tsx — UI only, everything disabled until wired */
@Composable
fun AdminPaymentMethodsTab() {
    val enabled = remember { mutableStateMapOf<String, Boolean>() }
    val values = remember { mutableStateMapOf<String, String>() }
    Column(Modifier.fillMaxWidth().background(Color.White, R16).padding(8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xBE185D), c(0xE11D48)), R16).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lucide("credit-card", 20.dp, Color.White)
                T("إدارة طرق الدفع", 16f, 900, Color.White)
            }
            T("أوقف الطريقة لإخفائها من المتجر. بنكك لا يظهر للعملاء حتى تضيف بيانات الحساب وتفعّله.", 12f, 400, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 4.dp), lh = 1.66f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("طرق الدفع العادية", 16f, 900, c(0x831843))
            for ((key, title, icon) in listOf(Triple("bankak", "بنكك — بنك الخرطوم", "bankak"), Triple("mycashi", "ماي كاشي", "cashi"), Triple("ocash", "أوكاش", "ocash"))) {
                val on = enabled[key] == true
                Column(Card, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage("file:///android_asset/payment/$icon.jpg", title, Modifier.size(44.dp).border(1.dp, c(0xF3F4F6), R12).padding(4.dp).clip(R12))
                        Column(Modifier.weight(1f)) {
                            T(title, 16f, 900, c(0x111827))
                            T(if (on) "مفعّلة للمتجر" else "موقوفة ومخفية عن العملاء", 12f, 700, c(if (on) 0x047857 else 0x6B7280))
                        }
                        Row(Modifier.clickable { enabled[key] = !on }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Check(on)
                            T("تفعيل", 12f, 700, c(0x374151))
                        }
                    }
                    for ((field, label) in listOf("number" to "رقم الحساب", "name" to "اسم صاحب الحساب")) {
                        T(label, 12f, 700, c(0x4B5563))
                        BasicTextField(values["$key$field"] ?: "", { values["$key$field"] = it }, Modifier.fillMaxWidth().border(1.dp, c(0xE5E7EB), R12).padding(horizontal = 12.dp, vertical = 8.dp), singleLine = true)
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("العملات الرقمية", 16f, 900, c(0x831843))
            for ((icon, title) in listOf("usdt" to "USDT · TRC20", "xrp" to "XRP Ledger", "usdc" to "USDC · Solana", "btc" to "بيتكوين · BTC", "eth" to "إيثريوم · ETH", "ltc" to "لايتكوين · LTC")) {
                val on = enabled[icon] == true
                Row(Card.clickable { enabled[icon] = !on }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage("file:///android_asset/payment/coins/$icon.png", title, Modifier.size(40.dp))
                    T(title, 14f, 700, c(0x1F2937), Modifier.weight(1f))
                    Check(on)
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White, R16).border(1.dp, c(0xFCE7F3), R16).padding(12.dp)) {
            Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xDB2777), c(0xE11D48)), R12).padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Lucide("save", 16.dp, Color.White)
                T("حفظ إعدادات طرق الدفع", 16f, 900, Color.White)
            }
        }
    }
}

/** pages/admin/admin-activity-feed.tsx — empty state */
@Composable
fun AdminActivityTab() {
    Column(Modifier.fillMaxWidth().background(Color.White, R16).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("سجل النشاط المباشر", 18f, 900, c(0x831843))
                T("يتحدّث كل 10 ثوانٍ", 11f, 400, c(0x8A5C73))
            }
            Box(Modifier.padding(8.dp)) { Lucide("refresh-cw", 16.dp, c(0xEC4899)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((icon, title, colors) in listOf(
                Triple("shopping-bag", "طلب جديد", 0xFAF5FFL to 0x9333EAL), Triple("wallet", "إيداع", 0xECFDF5L to 0x059669L), Triple("user-plus", "مستخدم جديد", 0xEFF6FFL to 0x2563EBL)
            )) Column(Modifier.weight(1f).background(c(colors.first), R16).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Lucide(icon, 16.dp, c(colors.second), Modifier.padding(bottom = 4.dp))
                T("0", 18f, 900, c(0x831843))
                T(title, 9f, 400, c(0x8A5C73))
            }
        }
        T("لا يوجد نشاط بعد", 14f, 400, c(0x8A5C73), Modifier.fillMaxWidth().padding(vertical = 48.dp), align = TextAlign.Center)
    }
}
