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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val Muted = Color(0xFF8A5C73)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Primary = Color(0xFFFF0066)
private val Danger = Color(0xFFEF4444)

private fun Modifier.fancy() = fillMaxWidth().background(Color.White, R16).border(2.dp, Color(0x8CC8C8C8), R16).padding(12.dp)

@Composable
private fun Btn(icon: String, tint: Long = 0xBE185D, onClick: () -> Unit = {}) =
    Box(Modifier.clickable(onClick = onClick).background(Color.White, R12).padding(8.dp)) { Lucide(icon, 14.dp, c(tint)) }

/** StatusTab component row (preview values) */
@Composable
fun AdminStatusRow() {
    var status by remember { mutableStateOf("operational") }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fancy(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            T("—", 12f, 700, c(0x831843))
            T("—", 10f, 400, Muted)
        }
        Box {
            T("$status ▾", 11f, 400, c(0x111827), Modifier.clickable { menu = true }.border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 8.dp, vertical = 4.dp))
            if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                Column(Modifier.width(150.dp).background(Color.White, R12).border(1.dp, c(0xFBCFE8), R12)) {
                    for (s in listOf("operational", "degraded", "outage", "maintenance"))
                        T(s, 12f, 400, c(0x111827), Modifier.fillMaxWidth().clickable { status = s; menu = false }.padding(10.dp))
                }
            }
        }
        Btn("trash-2")
    }
}

/** GiftCardsTab row (preview values) */
@Composable
fun AdminGiftRow() = Row(Modifier.fancy(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Column(Modifier.weight(1f)) {
        T("\u2066—\u2069", 12f, 700, c(0x831843), maxLines = 1)
        T("$— • غير مستخدم", 10f, 400, Muted, Modifier.padding(top = 2.dp))
    }
    Btn("trash-2")
}

/** PostsTab row (preview values) */
@Composable
fun AdminPostRow() = Column(Modifier.fancy()) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Row(Modifier.padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Lucide("pin", 12.dp, c(0xDB2777))
                T("—", 14f, 800, c(0x831843), maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (icon in listOf("tag", "eye")) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Lucide(icon, 10.dp, Muted); T("—", 10f, 400, Muted)
                }
                T("✓ منشور", 10f, 700, c(0x059669))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn("edit-3"); Btn("trash-2", 0xE11D48) }
    }
    T("—", 11f, 400, Muted, Modifier.padding(top = 4.dp), maxLines = 1)
}

/** limited-admins.tsx row and revoke dialog (preview values) */
@Composable
fun AdminLimitedRow() {
    var confirm by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(Primary.copy(alpha = 0.1f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { T("—", 16f, 700, Primary) }
        Column(Modifier.weight(1f)) {
            T("—", 16f, 600, c(0x111827), maxLines = 1)
            T("—", 12f, 400, Muted, maxLines = 1)
        }
        Box(Modifier.clickable { confirm = true }.border(1.dp, Danger.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) { Lucide("trash-2", 16.dp, Danger) }
    }
    if (confirm) Dialog(onDismissRequest = { confirm = false }) {
        Column(Modifier.fillMaxWidth().background(Color.White, R16).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row {
                T("سحب صلاحية المشرف المحدود", 18f, 700, c(0x111827), Modifier.weight(1f))
                Box(Modifier.clickable { confirm = false }.padding(4.dp)) { Lucide("x", 20.dp, c(0x111827)) }
            }
            T("سيفقد — (—) الوصول إلى الدعم وطلبات شحن المحفظة فورًا، ويختفي مدخل الإشراف من صفحة حسابي. يبقى حسابه كعميل عادي.", 14f, 400, c(0x111827), lh = 1.625f)
            Box(Modifier.fillMaxWidth().background(Danger, R12).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T("تأكيد السحب", 14f, 600, Color.White) }
            Box(Modifier.fillMaxWidth().clickable { confirm = false }.border(1.dp, c(0xE4E4E7), R12).padding(vertical = 12.dp), contentAlignment = Alignment.Center) { T("إلغاء", 14f, 500, c(0x111827)) }
        }
    }
}
