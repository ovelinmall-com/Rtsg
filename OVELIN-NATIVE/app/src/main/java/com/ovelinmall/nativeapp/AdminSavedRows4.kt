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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val Muted = Color(0xFF8A5C73)
private val Ink = Color(0xFF18181B)
private val R8 = RoundedCornerShape(8.dp)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Full = RoundedCornerShape(50)

private fun Modifier.fancy(r: Int = 16) = fillMaxWidth().background(Color.White, RoundedCornerShape(r.dp)).border(2.dp, Color(0x8CC8C8C8), RoundedCornerShape(r.dp))

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().background(Color.White, R16).padding(16.dp)) {
    T(title, 16f, 700, c(0xBE185D), Modifier.padding(bottom = 12.dp))
    content()
}

/** analytics.tsx funnel, event types and top products (preview values) */
@Composable
fun AdminFunnelPreview() {
    Panel("قمع التحويل (آخر 7 أيام)") {
        for (label in listOf("زوار الصفحة الرئيسية", "شاهدوا منتجاً", "أضافوا للسلة", "أكملوا الشراء")) Column(Modifier.padding(bottom = 8.dp)) {
            Row(Modifier.padding(bottom = 4.dp)) { T(label, 12f, 400, Ink, Modifier.weight(1f)); T("0", 12f, 700, Ink) }
            Box(Modifier.fillMaxWidth().height(12.dp).background(c(0xF4F4F5), Full))
        }
    }
    Panel("أنواع الأحداث الأكثر شيوعاً") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T("—", 12f, 400, Ink, Modifier.width(128.dp), maxLines = 1)
            Box(Modifier.weight(1f).height(20.dp).background(c(0xF4F4F5), Full))
            T("0", 12f, 700, Ink, Modifier.width(40.dp))
        }
    }
    Panel("أكثر المنتجات مشاهدة") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T("—", 12f, 400, Ink, Modifier.weight(1f), maxLines = 1)
            T("0 👁", 12f, 700, c(0xDB2777)); T("0 🛒", 12f, 400, c(0xA1A1AA))
        }
    }
}

/** ActiveUsersTab row (preview values) */
@Composable
fun AdminActiveRow() = Row(Modifier.fancy().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(Modifier.size(36.dp)) {
        Box(Modifier.fillMaxSize().background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), R12), contentAlignment = Alignment.Center) { T("—", 14f, 900, Color.White) }
        Box(Modifier.align(Alignment.BottomEnd).size(12.dp).background(c(0x4ADE80), Full).border(2.dp, Color.White, Full))
    }
    Column(Modifier.weight(1f)) {
        T("@—", 14f, 700, c(0x831843))
        T("—", 10f, 400, Muted)
    }
    Row(Modifier.background(c(0xF3E8FF), Full).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Lucide("monitor", 12.dp, c(0x9333EA)); T("متصفح", 10f, 700, c(0x9333EA))
    }
    Box(Modifier.size(8.dp).background(c(0x4ADE80), Full))
}

/** StatsTab recent order row (preview values) */
@Composable
fun AdminRecentOrderRow() = Row(Modifier.fillMaxWidth().padding(top = 12.dp).background(Color.White.copy(alpha = 0.5f), R16).border(1.dp, c(0xFCE7F3), R16).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        T("—", 12f, 700, c(0x831843), maxLines = 1)
        T("@— • #—", 10f, 400, Muted)
    }
    Column(horizontalAlignment = Alignment.End) {
        T("$—", 14f, 800, c(0xDB2777))
        T("PENDING", 9f, 700, c(0xEC4899))
    }
}

/** TravelTab booking row (preview values) */
@Composable
fun AdminBookingRow() {
    var status by remember { mutableStateOf("pending") }
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fancy().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("حجز #—", 12f, 700, c(0x831843), Modifier.weight(1f))
            Box {
                T("$status ▾", 11f, 400, Ink, Modifier.clickable { menu = true }.border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 8.dp, vertical = 4.dp))
                if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                    Column(Modifier.width(140.dp).background(Color.White, R12).border(1.dp, c(0xFBCFE8), R12)) {
                        for (s in listOf("pending", "confirmed", "completed", "cancelled"))
                            T(s, 12f, 400, Ink, Modifier.fillMaxWidth().clickable { status = s; menu = false }.padding(10.dp))
                    }
                }
            }
        }
        T("المستخدم #— • الوجهة #— • —", 11f, 400, Muted, Modifier.padding(top = 4.dp))
        T("$— USD • —", 10f, 400, c(0xDB2777), Modifier.padding(top = 4.dp))
    }
}

/** SystemTab service row (preview, configured state) */
@Composable
fun AdminServiceRow() = Column(Modifier.fillMaxWidth().background(Color.White, R16).border(1.dp, c(0xFCE7F3), R16).padding(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).background(c(0x10B981), Full))
        Column(Modifier.weight(1f)) {
            T("—", 12f, 700, c(0x831843))
            T("—", 10f, 400, Muted, maxLines = 1)
        }
        T("متصل", 10f, 700, c(0x047857), Modifier.background(c(0xD1FAE5), Full).padding(horizontal = 8.dp, vertical = 4.dp))
    }
    T("\u2066—\u2069", 10f, 700, c(0xBE185D), Modifier.padding(top = 8.dp).border(1.dp, c(0xFCE7F3), R8).padding(horizontal = 8.dp, vertical = 2.dp))
}
