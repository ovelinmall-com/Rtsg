package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** pages/lounge.tsx */
private fun c(v: Long) = Color(0xFF000000 or v)
private val P200 = c(0xFCCEE8); private val P500 = c(0xF6339A); private val P600 = c(0xE60076)
private val P700 = c(0xC6005C); private val P800 = c(0xA3004C); private val P900 = c(0x861043)
private val Gold = c(0xFFD230); private val GoldInk = c(0x461901)
private val GoldGrad = cssGrad(GDir.BR, c(0xFFB900), c(0xE17100))
private val PinkGrad = cssGrad(GDir.BR, c(0xF6339A), c(0xEC003F))
private val R16 = RoundedCornerShape(16.dp)
private val R24 = RoundedCornerShape(24.dp)
private fun Modifier.fancyCard() = fillMaxWidth().background(Color.White, R24).border(2.dp, Color(0x8CC8C8C8), R24).padding(16.dp)

@Composable
private fun Title(icon: String, text: String, m: Modifier = Modifier) = Row(m, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    Lucide(icon, 16.dp, P500); T(text, 16f, 700, P900)
}

@Composable
private fun Empty(text: String, pad: Int) = T(text, 12f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth().padding(vertical = pad.dp), align = TextAlign.Center)

@Composable
private fun Banner(text: String, fill: Color) =
    T(text, 12f, 400, P800, Modifier.fillMaxWidth().background(fill, R16).border(1.dp, P200, R16).padding(12.dp), lh = 1.3333f)

@Composable
fun LoungeScreen(go: (String) -> Unit) {
    var tab by remember { mutableStateOf("rewards") }
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp)) {
            Box {
                Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0xC70036), P600, P600)).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 80.dp)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Box(Modifier.pressable(0.95f) { go("/account") }.background(Color.White.copy(alpha = 0.15f), R16).padding(8.dp)) { Lucide("chevron-left", 20.dp, Color.White) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            T("OVELIN MALL", 10f, 400, Color.White.copy(alpha = 0.8f), spacing = 0.1f)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Lucide("crown", 16.dp, Gold); T("صالة الفخامة", 16f, 900, Color.White)
                            }
                        }
                        Spacer(Modifier.width(36.dp))
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            T("رصيد ولائك", 12f, 400, Color.White.copy(alpha = 0.9f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Lucide("sparkles", 24.dp, Gold); T("0", 30f, 900, Color.White)
                            }
                            T("نقطة • تُكسب من كل طلب", 10f, 400, Color.White.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
                        }
                        Row(Modifier.pressable(0.95f) {}.background(GoldGrad, R16).padding(12.dp, 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                            Lucide("crown", 14.dp, GoldInk); T("اشترك PRIME ${Sdg.withUnit(9.99)}", 12f, 800, GoldInk)
                        }
                    }
                }
            }
            // tabs overlap the header by 48dp
            Column(Modifier.offset(y = (-48).dp)) {
                Row(Modifier.padding(horizontal = 12.dp).cssShadow(15f, 40f, -10f, c(0xBE185D).copy(alpha = 0.4f), 16f).fillMaxWidth()
                    .background(Color.White, R16).border(2.dp, Color(0x8CC8C8C8), R16).horizontalScroll(rememberScrollState()).padding(6.dp), Arrangement.spacedBy(6.dp)) {
                    for ((id, icon, label) in listOf(Triple("rewards", "sparkles", "المكافآت"), Triple("draws", "gift", "السحوبات"),
                        Triple("achievements", "award", "الإنجازات"), Triple("leaderboard", "trophy", "الترتيب"), Triple("travel", "plane", "السفر"))) {
                        val on = tab == id
                        Column(Modifier.clip(RoundedCornerShape(12.dp)).then(if (on) Modifier.background(PinkGrad) else Modifier)
                            .clickable { tab = id }.padding(12.dp, 8.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
                            Lucide(icon, 16.dp, if (on) Color.White else P700); T(label, 10f, 700, if (on) Color.White else P700)
                        }
                    }
                }
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (tab) {
                        "rewards" -> Rewards()
                        "draws" -> {
                            Banner("💎 كل ${Sdg.withUnit(100.0)} من المشتريات = تذكرة سحب واحدة. أعضاء PRIME يحصلون على ضعف التذاكر!", Color.White.copy(alpha = 0.6f))
                            Empty("لا توجد سحوبات نشطة حالياً", 48)
                        }
                        "leaderboard" -> Column(Modifier.fancyCard()) { Title("users", "أعلى المتسوقين", Modifier.padding(bottom = 12.dp)) }
                        "travel" -> Banner("🌍 استبدل نقاط الولاء برحلات سياحية فاخرة!", Color.White)
                    }
                }
            }
        }
        BottomNav("", go, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Rewards() {
    var editing by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf("100") }
    Column(Modifier.fancyCard()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Title("target", "هدفي الشهري")
            T(if (editing) "إلغاء" else "إضافة", 10f, 700, P600, Modifier.clickable { editing = !editing })
        }
        if (editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(value, { value = it }, Modifier.weight(1f).border(1.dp, P200, R16).padding(12.dp, 8.dp), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = tstyle(14f, 400, P900, 1.4f, TextAlign.Start, 0f, false, null, null))
            T("حفظ", 14f, 700, Color.White, Modifier.clip(R16).background(PinkGrad).clickable { if ((value.toDoubleOrNull() ?: 0.0) >= 10) editing = false }.padding(16.dp, 8.dp))
        } else T("ضع هدف إنفاق شهري واحصل على نقاط ولاء إضافية عند تحقيقه!", 12f, 400, P700.copy(alpha = 0.8f))
    }
    Column(Modifier.fancyCard()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Title("trending-up", "حركة النقاط"); T("آخر 0", 10f, 400, Th.OnSurfaceMuted)
        }
        Empty("لا توجد حركات بعد. اطلب أي خدمة لتبدأ بكسب النقاط!", 24)
    }
    Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0xFFFBEB), Color.White, Color.White), R24).border(1.dp, c(0xFEE685), R24).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Lucide("crown", 16.dp, c(0x973C00)); T("OVELIN MALL — مزايا حصرية", 16f, 800, c(0x973C00))
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in listOf("نقاط ولاء مضاعفة (×2) على كل طلب", "أولوية في الدعم الفني (رد خلال دقائق)", "تذاكر سحوبات إضافية لرحلات دبي والجوائز", "شارة ذهبية مميزة في كل مكان"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Lucide("check", 14.dp, c(0x009966), Modifier.padding(top = 2.dp)); T(s, 12f, 400, P900) }
        }
        T("فعّل PRIME الآن ${Sdg.withUnit(9.99)}/شهر", 16f, 700, GoldInk, Modifier.padding(top = 12.dp).fillMaxWidth().pressable(0.95f) {}
            .background(cssGrad(GDir.R, c(0xFFB900), c(0xE17100)), R16).padding(vertical = 10.dp), align = TextAlign.Center)
    }
}
