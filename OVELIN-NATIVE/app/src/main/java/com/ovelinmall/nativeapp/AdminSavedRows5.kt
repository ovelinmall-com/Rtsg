package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val Muted = Color(0xFF8A5C73)
private val R8 = RoundedCornerShape(8.dp)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Full = RoundedCornerShape(50)

/** codes.tsx single code row (preview, available) */
@Composable
fun AdminCodeRow() = Row(Modifier.fillMaxWidth().padding(16.dp).border(1.dp, c(0xFCE7F3), R12).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    T("\u2066—\u2069", 12f, 700, c(0x18181B), Modifier.weight(1f), maxLines = 1)
    T("متوفر", 10f, 700, c(0x047857), Modifier.background(c(0xD1FAE5), Full).padding(horizontal = 8.dp, vertical = 2.dp))
    Box(Modifier.background(c(0xF4F4F5), R8).padding(6.dp)) { Lucide("copy", 14.dp, c(0x71717A)) }
    Box(Modifier.background(c(0xFEF2F2), R8).padding(6.dp)) { Lucide("trash-2", 14.dp, c(0xEF4444)) }
}

/** subscriptions.tsx customer card (preview) */
@Composable
fun AdminCustomerSubCard() {
    Column(Modifier.fillMaxWidth().background(Color.White, R16).border(2.dp, Color(0x8CC8C8C8), R16)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            T("📦", 16f, 400, Color.Black)
            Column(Modifier.weight(1f)) {
                T("—", 12f, 800, c(0x831843))
                T("—", 10f, 400, c(0xDB2777))
            }
            T("$— USD", 12f, 900, c(0xBE185D))
            T("نشط", 10f, 700, c(0x047857), Modifier.background(c(0xD1FAE5), Full).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xFCE7F3)))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (label in listOf("العميل", "معلومات الهدف", "الفوترة القادمة", "تاريخ الاشتراك", "تجديد تلقائي")) Row {
                T(label, 11f, 400, c(0x71717A), Modifier.weight(1f))
                T("—", 11f, 700, c(0x27272A))
            }
        }
    }
}

/** StatsTab last 24 hours block */
@Composable
fun AdminDayStats() = Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).border(1.dp, c(0xFCE7F3), RoundedCornerShape(24.dp)).padding(16.dp)) {
    T("📊 آخر 24 ساعة", 11f, 900, c(0x831843), Modifier.padding(bottom = 12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((icon, label) in listOf("👤" to "مستخدم جديد", "🛒" to "طلب", "📱" to "جلسة", "⚡" to "حدث")) {
            Column(Modifier.weight(1f).background(Color.White.copy(alpha = 0.6f), R16).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T(icon, 16f, 400, Color.Black)
                T("0", 16f, 900, c(0x9D174D))
                T(label, 9f, 400, Muted)
            }
        }
    }
}

/** admin-support.tsx messages: customer, admin with image, AI with file (preview) */
@Composable
fun AdminSupportMessages() = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Bubble(admin = false, ai = false, attachment = null)
    Bubble(admin = true, ai = false, attachment = "image")
    Bubble(admin = true, ai = true, attachment = "file")
}

@Composable
private fun Bubble(admin: Boolean, ai: Boolean, attachment: String?) {
    val filled = admin && !ai
    val ink = if (filled) Color.White else c(if (ai) 0x881337 else 0x831843)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (admin) Arrangement.Start else Arrangement.End) {
        val bg = Modifier.fillMaxWidth(0.82f)
        val styled = if (filled) bg.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), R16)
            else bg.background(c(if (ai) 0xFFF1F2 else 0xFFFFFF), R16).border(1.dp, c(if (ai) 0xFECDD3 else 0xFCE7F3), R16)
        Column(styled.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(Modifier.padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (admin) Lucide(if (ai) "bot" else "crown", 12.dp, ink)
                T("—", 10f, 800, ink)
                if (ai) T("AI", 8f, 700, c(0x9F1239), Modifier.background(c(0xFECDD3), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp))
            }
            if (attachment == "image") Box(Modifier.padding(bottom = 6.dp).size(160.dp, 120.dp).background(Color.White.copy(alpha = 0.2f), R8), contentAlignment = Alignment.Center) { Lucide("image-plus", 24.dp, ink) }
            if (attachment == "file") T("📎 تنزيل المرفق", 11f, 400, ink, Modifier.padding(bottom = 6.dp))
            T("—", 14f, 400, ink, lh = 1.375f)
            T("—", 9f, 400, ink.copy(alpha = 0.7f), Modifier.padding(top = 2.dp))
        }
    }
}
