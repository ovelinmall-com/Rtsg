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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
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
    Box(modifier.bounceFixed(41f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.widthIn(max = 448.dp).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            val barShape = RoundedCornerShape(28.dp)
            Box(
                Modifier.fillMaxWidth().height(70.dp)
                    .cssShadow(8f, 24f, -4f, Th.Pink.copy(alpha = 0.25f), 28f)
                    .background(Th.Surface, barShape)
                    // border drawn BEHIND the children so it never crosses the raised home button
                    .drawBehind { drawRoundRect(Th.SurfaceLine, cornerRadius = CornerRadius(28.dp.toPx()), style = Stroke(1.dp.toPx())) }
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
                Modifier.cssShadow(6f, 14f, -4f, Th.Ruby.copy(alpha = 0.6f), 16f)
                    .background(Th.Pink, shape)
            else Modifier
            Box(boxMod.padding(8.dp)) {
                Lucide(item.icon, 20.dp, if (active) Color.White else Th.OnSurfaceMuted)
            }
            T(item.label, 9.5f, 700, if (active) Th.Pink else Th.OnSurfaceMuted, Modifier.alpha(if (active) 1f else 0.9f))
        }
        if (active) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).background(Th.Pink, CircleShape))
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
                Modifier.fillMaxSize()
                    .shadow(if (active) 10.dp else 6.dp, CircleShape, clip = false, ambientColor = Th.Ruby.copy(alpha = 0.5f), spotColor = Th.Ruby)
                    .background(Th.Surface, CircleShape)
                    .padding(2.5.dp)
            ) {
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(rubyBrush(GDir.BR)).gloss(),
                    contentAlignment = Alignment.Center
                ) { Lucide("house", 28.dp, Color.White) }
            }
        }
        T(
            "الرئيسية", 9.5f, 700,
            if (active) Th.Pink else Th.OnSurfaceMuted,
            Modifier.align(Alignment.BottomCenter).absoluteOffset(y = 2.dp).alpha(if (active) 1f else 0.8f)
        )
    }
}

@Composable
private fun SupportPill(active: Boolean, onNavigate: (String) -> Unit, modifier: Modifier) {
    val shape = CircleShape
    val m = if (active)
        Modifier.cssShadow(8f, 20f, -4f, Th.Pink.copy(alpha = 0.5f), 100f)
            .background(Th.Pink, shape)
    else
        Modifier.cssShadow(6f, 16f, -6f, Color.Black.copy(alpha = 0.25f), 100f)
            .background(Th.Surface, shape)
            .border(1.dp, Th.Pink, shape)
    Row(
        modifier.pressable(0.95f) { onNavigate("/support") }.then(m).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Lucide("life-buoy", 14.dp, if (active) Color.White else Th.Pink)
        T("الدعم", 10.5f, 800, if (active) Color.White else Th.Pink)
    }
}

/** components/layout/Footer.tsx */
@Composable
fun FooterBlock() {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 88.dp, bottom = 96.dp)) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth()
                .cssShadow(20f, 60f, -20f, Color(0x99BE185D), 24f)
                .background(cssGradDeg(135f, listOf(0f to Color(0xFFDB2777), 0.5f to Color(0xFFE11D48), 1f to Color(0xFFBE185D))), shape)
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
        T("OVELIN MALL © 2026", 11f, 400, Color(0x80831843), Modifier.fillMaxWidth(), align = TextAlign.Center, spacing = 0.025f)
    }
}

/** components/Chatbot.tsx: floating WhatsApp button (fixed bottom-20 left-4, 64x64, shown on every page) */
@Composable
fun Chatbot(modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    // in RTL, "end" is the physical left side
    Box(modifier.bounceFixed(72f).padding(bottom = 80.dp, end = 16.dp)) {
        Box(
            Modifier.size(64.dp)
                .pressable(0.95f) { uri.openUri("https://wa.me/249902288265") }
                .cssShadow(0f, 20f, 4f, Th.Ruby.copy(alpha = 0.7f), 32f)
                .drawBehind {
                    drawCircle(Th.RubyLight, radius = size.width / 2f + 1.5.dp.toPx(), style = Stroke(3.dp.toPx()))
                }
        ) {
            Box(
                Modifier.fillMaxSize().padding(2.dp).background(Th.Pink, CircleShape),
                contentAlignment = Alignment.Center
            ) { BrandIcon(ChatbotPath, 28.dp, Color.White) }
        }
    }
}
