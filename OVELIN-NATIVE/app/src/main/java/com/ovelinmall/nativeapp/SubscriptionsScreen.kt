package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

class Plan(val name: String, val product: String, val days: Int, val price: Double, val image: String, val description: String, val id: Int = 0)

/** pages/subscriptions.tsx ("my subscriptions" needs sign-in, so it stays empty) */
@Composable
fun SubscriptionsScreen(onNavigate: (String) -> Unit) {
    var chosen by remember { mutableStateOf<Plan?>(null) }
    chosen?.let { SubscribeDialog(it, { chosen = null }, onNavigate) }
    val plans by produceState(emptyList<Plan>()) { runCatching { Api.plans() }.onSuccess { value = it } }
    var mine by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Th.Surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                T("🔁 الاشتراكات الدورية", 20f, 700, Color(0xFFBE185D))
                T("رجوع", 14f, 400, Color(0xFFEC4899), Modifier.clickable { onNavigate("/") })
            }
            Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((isMine, label) in listOf(false to "الخطط", true to "اشتراكاتي (0)")) {
                    Box(Modifier.weight(1f).background(if (mine == isMine) Color(0xFFEC4899) else Color.White, CircleShape).clickable { mine = isMine }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        T(label, 14f, 400, if (mine == isMine) Color.White else Color(0xFF1F2937))
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (mine) MySubscriptionsList()
                else if (plans.isEmpty()) T(if (mine) "لا توجد اشتراكات" else "لا توجد خطط متاحة حالياً", 16f, 400, Color(0xFF71717A), Modifier.fillMaxWidth().padding(vertical = 32.dp), align = TextAlign.Center)
                else for (p in plans) Column(Modifier.fillMaxWidth().fancyCard(16f).padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val pic = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                        if (p.image.isNotEmpty()) AsyncImage(p.image, p.product, pic, contentScale = ContentScale.Crop)
                        else Box(pic.background(Color(0xFFFCE7F3)), contentAlignment = Alignment.Center) { T("📦", 24f) }
                        Column(Modifier.weight(1f)) {
                            T(p.name, 16f, 700, Th.OnSurface)
                            T(p.product, 12f, 400, Color(0xFF71717A))
                            T("كل ${p.days} يوم", 12f, 400, Color(0xFFDB2777))
                        }
                        T("$" + String.format(java.util.Locale.US, "%.2f", p.price) + " USD", 16f, 700, Color(0xFFDB2777))
                    }
                    if (p.description.isNotEmpty()) T(p.description, 12f, 400, Color(0xFF52525B), Modifier.padding(top = 8.dp))
                    BasicTextField(target, { target = it }, Modifier.padding(top = 12.dp).fillMaxWidth(), singleLine = true,
                        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null),
                        decorationBox = { inner ->
                            Box(Modifier.background(Color.White, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (target.isEmpty()) T("رابط/معرّف الهدف", 14f, 400, Color(0xFF9CA3AF))
                                inner()
                            }
                        })
                    // the site sends signed-out visitors to /login
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().background(Color(0xFFEC4899), CircleShape).clickable { if (Session.user == null) onNavigate("/login") else chosen = p }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        T("اشترك الآن", 14f, 700, Color.White)
                    }
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
    }
}
