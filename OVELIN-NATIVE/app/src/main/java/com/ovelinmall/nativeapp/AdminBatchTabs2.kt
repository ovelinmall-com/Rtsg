package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)

val SERVICE_GROUPS: List<Pair<String, List<String>>> = listOf(
    "🎮 خدمات الألعاب" to listOf("PUBG Mobile", "Free Fire", "Call of Duty", "Clash of Clans", "Clash Royale", "Mobile Legends", "Genshin Impact", "EA FC Mobile", "Roblox", "Fortnite", "Valorant", "Brawl Stars", "Honor of Kings", "Stumble Guys"),
    "📱 خدمات السوشيل ميديا" to listOf("فيسبوك", "انستغرام", "سناب شات", "تويتر / X", "تيك توك"),
    "📺 اشتراكات التطبيقات" to listOf("Netflix", "Shahid VIP", "Spotify", "YouTube Premium", "ChatGPT Plus", "Disney+", "Apple Music", "Telegram Premium", "Canva Pro", "Amazon Prime", "Microsoft 365", "Anghami", "OSN+")
)

/** OrdersTab, TransactionsTab, ServiceMaintenanceTab, AchievementsTab of dashboard.tsx. UI only. */
@Composable
fun AdminBatchTab2(id: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (id) {
            "orders" -> if (ADMIN_PREVIEW) Record("—", "الهدف: —", "$— USD", listOf("pending", "processing", "completed", "cancelled"))
            "transactions" -> if (ADMIN_PREVIEW) Record("— • @—", "مرجع: —", "+$— USD", listOf("pending", "completed", "rejected"))
            "service-maintenance" -> Maintenance()
            else -> { Achievements(); if (ADMIN_PREVIEW) AdminSavedRow("achievements") }
        }
    }
}

private fun Modifier.fancy(r: Int) = fillMaxWidth().background(Color.White, RoundedCornerShape(r.dp)).border(2.dp, Color(0x8CC8C8C8), RoundedCornerShape(r.dp)).padding(12.dp)

@Composable
private fun Record(title: String, line: String, amount: String, statuses: List<String>) {
    var status by remember { mutableStateOf("pending") }
    Column(Modifier.fancy(16)) {
        Row {
            Column(Modifier.weight(1f)) {
                T(title, 14f, 700, c(0x831843))
                T("—", 10f, 400, c(0x8A5C73))
                T(line, 11f, 400, c(0xBE185D), Modifier.padding(top = 6.dp))
            }
            T(amount, 14f, 800, c(0xDB2777))
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (s in statuses) {
                val shape = RoundedCornerShape(50)
                val m = Modifier.clickable { status = s }
                Box((if (s == status) m.background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), shape) else m.background(Color.White, shape)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    T(s, 10f, 700, if (s == status) Color.White else c(0xBE185D))
                }
            }
        }
    }
}

@Composable
private fun Head(icon: String, title: String, sub: String) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), RoundedCornerShape(16.dp)).padding(8.dp)) { Lucide(icon, 16.dp, Color.White) }
        Column(Modifier.weight(1f)) {
            T(title, 14f, 800, Th.OnSurface)
            T(sub, 10f, 400, Th.OnSurfaceMuted)
        }
    }

@Composable
private fun Maintenance() {
    val on = remember { mutableStateMapOf<String, Boolean>() }
    Head("wrench", "صيانة الخدمات", "تفعيل وضع الصيانة يُخفي الكرت عن المستخدمين ويمنع الدخول للخدمة")
    val count = on.values.count { it }
    if (count > 0) Row(Modifier.fillMaxWidth().background(c(0xFFFBEB), RoundedCornerShape(16.dp)).border(1.dp, c(0xFDE68A), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Lucide("wrench", 16.dp, c(0xD97706))
        T("$count خدمة تحت الصيانة حالياً", 14f, 700, c(0x92400E))
    }
    for ((group, services) in SERVICE_GROUPS) {
        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth().background(Color.White, shape).border(1.dp, c(0xFCE7F3), shape).padding(vertical = 4.dp)) {
            T(group, 14f, 800, c(0x831843), Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            for (name in services) {
                val off = on["$group/$name"] == true
                Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xF3F4F6)))
                Row(Modifier.fillMaxWidth().background(if (off) c(0xFEF2F2) else Color.White).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (off) Lucide("wrench", 14.dp, c(0xEF4444), Modifier.padding(end = 10.dp))
                    Column(Modifier.weight(1f)) {
                        T(name, 14f, 700, c(if (off) 0x991B1B else 0x831843))
                        T(if (off) "🔴 تحت الصيانة — مخفية عن المستخدمين" else "🟢 تعمل بشكل طبيعي", 10.5f, if (off) 600 else 400, c(if (off) 0xEF4444 else 0x8A5C73))
                    }
                    Box(Modifier.size(48.dp, 24.dp).clickable { on["$group/$name"] = !off }.background(c(if (off) 0xEF4444 else 0xD1D5DB), RoundedCornerShape(50)).padding(2.dp),
                        contentAlignment = if (off) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft) {
                        // right-0.5 when on, right-6 when off
                        Box(Modifier.size(20.dp).background(Color.White, RoundedCornerShape(50)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Achievements() {
    var active by remember { mutableStateOf(true) }
    Head("award", "الإنجازات والشارات", "0 إنجاز")
    Column(Modifier.fancy(24), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Two("الكود", "الأيقونة (إيموجي)")
        Entry("العنوان"); Entry("الوصف")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Entry("النقاط", Modifier.weight(1f))
            Box(Modifier.weight(1f).clickable { active = !active }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T((if (active) "☑" else "☐") + " نشط", 12f, 700, c(0xBE185D)) }
        }
        Go("إضافة إنجاز")
    }
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).border(1.dp, c(0xFCE7F3), RoundedCornerShape(24.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("🏆 منح إنجاز يدوياً", 12f, 700, c(0x831843))
        Two("رقم الإنجاز", "رقم المستخدم")
        Go("منح للمستخدم")
    }
}

@Composable
private fun Two(a: String, b: String) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Entry(a, Modifier.weight(1f)); Entry(b, Modifier.weight(1f))
}

@Composable
private fun Entry(hint: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    var value by remember { mutableStateOf("") }
    BasicTextField(value, { value = it }, modifier, singleLine = true,
        textStyle = tstyle(14f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Go(label: String) =
    Box(Modifier.fillMaxWidth().background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), RoundedCornerShape(16.dp)).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T(label, 14f, 700, Color.White) }
