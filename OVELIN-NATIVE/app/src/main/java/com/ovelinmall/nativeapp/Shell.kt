package com.ovelinmall.nativeapp

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private class NavDef(val href: String, val icon: String, val label: String)

private val NAV_LEFT = listOf(NavDef("/posts", "newspaper", "المنشورات"), NavDef("/orders", "shopping-bag", "طلباتي"))
private val NAV_RIGHT = listOf(NavDef("/wallet", "wallet", "المحفظة"), NavDef("/account", "user", "حسابي"))

/** components/layout/BottomNav.tsx (badges need login → added with the Auth stage) */
@Composable
fun BottomNav(current: String, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.widthIn(max = 448.dp).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            val barShape = RoundedCornerShape(28.dp)
            Box(
                Modifier.fillMaxWidth().height(70.dp)
                    .cssShadow(8f, 24f, -8f, Color.Black.copy(alpha = 0.18f), 28f)
                    .background(Color.White, barShape)
                    .border(1.dp, Tw.gray200.copy(alpha = 0.8f), barShape)
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    for (n in NAV_LEFT) NavCell(n, current == n.href, Modifier.weight(1f).fillMaxHeight(), onNavigate)
                    HomeCell(current == "/", Modifier.weight(1f).fillMaxHeight(), onNavigate)
                    for (n in NAV_RIGHT) NavCell(n, current == n.href, Modifier.weight(1f).fillMaxHeight(), onNavigate)
                }
                SupportPill(current == "/support", onNavigate,
                    Modifier.align(Alignment.TopStart).padding(start = 16.dp).absoluteOffset(y = (-12).dp))
            }
        }
    }
}

@Composable
private fun NavCell(item: NavDef, active: Boolean, modifier: Modifier, onNavigate: (String) -> Unit) {
    Box(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onNavigate(item.href) },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val shape = RoundedCornerShape(16.dp)
            val boxMod = if (active)
                Modifier.cssShadow(6f, 14f, -4f, Tw.pink500.copy(alpha = 0.5f), 16f)
                    .background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), shape)
            else Modifier
            Box(boxMod.padding(8.dp)) {
                Lucide(item.icon, 20.dp, if (active) Color.White else Tw.pink500.copy(alpha = 0.8f))
            }
            T(item.label, 9.5f, 700, if (active) Tw.pink700 else Tw.pink500.copy(alpha = 0.7f), Modifier.alpha(if (active) 1f else 0.9f))
        }
        if (active) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).background(Tw.pink600, CircleShape))
        }
    }
}

@Composable
private fun HomeCell(active: Boolean, modifier: Modifier, onNavigate: (String) -> Unit) {
    val lift by animateDpAsState(if (active) (-22).dp else (-16).dp, tween(200), label = "lift")
    val press = remember { MutableInteractionSource() }
    Box(modifier) {
        Box(
            Modifier.align(Alignment.BottomCenter).size(64.dp)
                .absoluteOffset(y = lift)
                .clickable(interactionSource = press, indication = null) { onNavigate("/") }
        ) {
            Box(
                Modifier.fillMaxSize().alpha(if (active) 1f else 0.7f)
                    .cssShadow(0f, if (active) 22f else 14f, if (active) 8f else 4f,
                        Tw.pink500.copy(alpha = if (active) 0.55f else 0.3f), 32f)
            )
            Box(
                Modifier.fillMaxSize()
                    .cssShadow(10f, 25f, -8f, Tw.pink500.copy(alpha = 0.6f), 32f)
                    .background(cssGrad(GDir.TR, Tw.pink400, Tw.pink500, Tw.fuchsia500), CircleShape)
                    .padding(2.5.dp)
            ) {
                Box(
                    Modifier.fillMaxSize().background(cssGrad(GDir.BR, Tw.pink600, Tw.rose600, Tw.pink700), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Lucide("house", 28.dp, Color.White) }
            }
        }
        T(
            "الرئيسية", 9.5f, 700,
            if (active) Tw.pink700 else Tw.pink500,
            Modifier.align(Alignment.BottomCenter).absoluteOffset(y = 2.dp).alpha(if (active) 1f else 0.8f)
        )
    }
}

@Composable
private fun SupportPill(active: Boolean, onNavigate: (String) -> Unit, modifier: Modifier) {
    val shape = CircleShape
    val m = if (active)
        Modifier.cssShadow(8f, 20f, -6f, Tw.pink700.copy(alpha = 0.55f), 100f)
            .background(cssGrad(GDir.BR, Tw.pink600, Tw.rose700), shape)
            .border(1.dp, Color.White.copy(alpha = 0.4f), shape)
    else
        Modifier.cssShadow(6f, 16f, -6f, Color(0xFFBE185D).copy(alpha = 0.3f), 100f)
            .background(Color.White, shape)
            .border(1.dp, Tw.pink200, shape)
    Row(
        modifier.pressable(0.95f) { onNavigate("/support") }.then(m).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Lucide("life-buoy", 14.dp, if (active) Color.White else Tw.pink700)
        T("الدعم", 10.5f, 800, if (active) Color.White else Tw.pink700)
    }
}

/** components/layout/Footer.tsx */
@Composable
fun FooterBlock() {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 88.dp, bottom = 96.dp)) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth()
                .cssShadow(20f, 60f, -20f, Color(0xFFBE185D).copy(alpha = 0.6f), 24f)
                .background(cssGrad(GDir.BR, Tw.pink600, Tw.rose600, Tw.pink700), shape)
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lucide("sparkles", 20.dp, Color.White)
                T("متجرك الموثوق رقم 1", 14f, 600, Color.White.copy(alpha = 0.9f), lh = 1.4286f)
            }
            Spacer(Modifier.height(12.dp))
            T("OVELIN MALL", 24f, 800, Color.White, lh = 1.3333f, spacing = -0.025f)
            Spacer(Modifier.height(4.dp))
            T(
                "يثق بنا آلاف العملاء يومياً — ولسبب وجيه. آلاف الطلبات المكتملة بنجاح، ثقتك هي أهم ما نملك. خدمة موثوقة، تسليم مضمون، ورضاك خطنا الأحمر. لا نُقدّم وعوداً فارغة — أرقامنا تتكلم عن نفسها. كل طلب نُنفّذه أمانة — وكل عميل راضٍ شهادة نفخر بها.",
                14f, 400, Color.White.copy(alpha = 0.9f), lh = 1.625f
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((icon, t1, t2) in listOf(
                    Triple("shield-check", "دفع آمن", "رصيد محفوظ بالكامل"),
                    Triple("headphones", "دعم 24/7", "رد خلال دقائق")
                )) {
                    Column(
                        Modifier.weight(1f).background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(12.dp)
                    ) {
                        Lucide(icon, 20.dp, Color.White)
                        Spacer(Modifier.height(4.dp))
                        T(t1, 12f, 700, Color.White, lh = 1.3333f)
                        T(t2, 11f, 400, Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        T("OVELIN MALL © 2026", 11f, 400, Tw.pink400.copy(alpha = 0.6f), Modifier.fillMaxWidth(), align = TextAlign.Center, spacing = 0.025f)
    }
}

/** components/Chatbot.tsx: floating WhatsApp button (fixed bottom-20 left-4, 64x64, shown on every page) */
@Composable
fun Chatbot(modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    // in RTL, "end" is the physical left side
    Box(modifier.padding(bottom = 80.dp, end = 16.dp)) {
        Box(
            Modifier.size(64.dp)
                .pressable(0.95f) { uri.openUri("https://wa.me/249902288265") }
                .cssShadow(0f, 20f, 4f, Tw.pink500.copy(alpha = 0.55f), 32f)
                .drawBehind {
                    drawCircle(Tw.pink500, radius = size.width / 2f + 1.5.dp.toPx(), style = Stroke(3.dp.toPx()))
                }
        ) {
            Box(
                Modifier.fillMaxSize().padding(5.dp).background(Color.White.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) { BrandIcon(ChatbotPath, 28.dp, Tw.pink600) }
        }
    }
}
