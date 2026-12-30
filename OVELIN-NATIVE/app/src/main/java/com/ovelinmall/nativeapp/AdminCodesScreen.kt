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

private fun c(v: Long) = Color(0xFF000000 or v)
private val r12 = RoundedCornerShape(12.dp)
private val r16 = RoundedCornerShape(16.dp)

/** pages/admin/codes.tsx (locked on the site by GAME_SERVICES_ENABLED = false). UI only. */
@Composable
fun AdminCodesScreen(pubg: Boolean, onNavigate: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp)) {
        T("‹ لوحة الأدمن", 14f, 400, c(0xDB2777), Modifier.clickable { onNavigate("/admin") }.padding(bottom = 16.dp))
        Row(Modifier.padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.background(cssGrad(GDir.BR, c(0xDB2777), c(0xBE123C)), r16).padding(12.dp)) { Lucide("key-round", 24.dp, Color.White) }
            Column {
                T(if (pubg) "أكواد PUBG Mobile" else "أكواد فري فاير", 24f, 900, c(0x831843))
                T(if (pubg) "إدارة أكواد شدادات PUBG الجاهزة" else "إدارة أكواد شحن جواهر فري فاير", 12f, 400, c(0xDB2777))
            }
        }
        Row(Modifier.padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Total("متوفر للبيع", "package", "عبر جميع المنتجات", 0x047857, 0xA7F3D0, Modifier.weight(1f))
            Total("تم بيعه", "trending-up", "إجمالي المبيعات", 0xBE185D, 0xFBCFE8, Modifier.weight(1f))
        }
        BasicTextField(query, { query = it }, Modifier.fillMaxWidth().padding(bottom = 16.dp), singleLine = true,
            textStyle = tstyle(14f, 400, c(0x831843), 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Row(Modifier.border(1.dp, c(0xFBCFE8), r12).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Lucide("search", 16.dp, c(0xF472B6))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) T("بحث في باقات جواهر فري فاير...", 14f, 400, c(0x9CA3AF))
                        f()
                    }
                }
            })
        if (ADMIN_PREVIEW) {
            Row(Modifier.fillMaxWidth().pressable(0.98f) { open = true }.border(1.dp, c(0xFBCFE8), r16).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), r12), contentAlignment = Alignment.Center) { T("—", 16f, 900, Color.White) }
                Column(Modifier.weight(1f)) {
                    T("—", 14f, 700, c(0x831843), maxLines = 1)
                    T("— • — • $— USD", 11f, 400, c(0xDB2777), maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Pill("0 متوفر", 0xD1FAE5, 0x047857)
                    Pill("0 مباع", 0xFCE7F3, 0xBE185D)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("📭", 30f, 400, Color.Black, Modifier.padding(bottom = 8.dp))
                T("لا توجد منتجات مطابقة", 14f, 400, c(0x71717A))
            }
        }
    }
    if (open) ManageCodes { open = false }
}

@Composable
private fun Pill(label: String, bg: Long, fg: Long) =
    T(label, 11f, 700, c(fg), Modifier.background(c(bg), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))

@Composable
private fun Total(label: String, icon: String, sub: String, fg: Long, line: Long, modifier: Modifier) {
    Column(modifier.border(1.dp, c(line), r16).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide(icon, 16.dp, c(fg))
            T(label, 12f, 700, c(fg))
        }
        T("0", 30f, 900, c(fg))
        T(sub, 10f, 400, c(0x71717A))
    }
}

@Composable
private fun ManageCodes(onClose: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("متوفر") }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))) {
            Column(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xDB2777), c(0xBE123C)), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).padding(20.dp)) {
                Row {
                    Column(Modifier.weight(1f)) {
                        T("إدارة الأكواد", 10f, 700, Color.White.copy(alpha = 0.8f))
                        T("—", 18f, 900, Color.White)
                    }
                    Box(Modifier.clickable(onClick = onClose).background(Color.White.copy(alpha = 0.15f), r12).padding(8.dp)) { Lucide("x", 16.dp, Color.White) }
                }
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().clickable { adding = !adding }.background(Color.White.copy(alpha = 0.2f), r12).border(1.dp, Color.White.copy(alpha = 0.3f), r12).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    T(if (adding) "إخفاء نموذج الإضافة" else "+ إضافة أكواد جديدة", 14f, 700, Color.White)
                }
            }
            if (adding) Column(Modifier.padding(16.dp)) {
                T("الصق الأكواد (كود في كل سطر، أو مفصولة بفاصلة)", 12f, 700, c(0x831843), Modifier.padding(bottom = 4.dp))
                BasicTextField(text, { text = it }, Modifier.fillMaxWidth().height(110.dp).border(1.dp, c(0xFBCFE8), r12).padding(12.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clickable { adding = false; text = "" }.border(1.dp, c(0xFBCFE8), r12).padding(horizontal = 16.dp, vertical = 8.dp)) { T("إلغاء", 14f, 700, c(0x9D174D)) }
                    Box(Modifier.weight(1f).background(cssGrad(GDir.L, c(0xDB2777), c(0xE11D48)), r12).padding(vertical = 8.dp), contentAlignment = Alignment.Center) { T("+ إضافة", 14f, 700, Color.White) }
                }
            }
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, fg, bg) in listOf(Triple("باقية", 0x047857L, 0xECFDF5L), Triple("مباعة", 0xBE185DL, 0xFDF2F8L), Triple("الإجمالي", 0x3F3F46L, 0xFAFAFAL))) {
                    Column(Modifier.weight(1f).background(c(bg), r12).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        T(label, 10f, 700, c(fg))
                        T("0", 20f, 900, c(fg))
                    }
                }
            }
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (t in listOf("متوفر", "مباع", "الكل")) T("$t (0)", 13f, 700, if (t == tab) c(0xDB2777) else c(0x71717A), Modifier.clickable { tab = t }.padding(vertical = 8.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xFCE7F3)))
            if (ADMIN_PREVIEW) AdminCodeRow() else
            T(when (tab) { "متوفر" -> "لا توجد أكواد متوفرة. أضف بعض الأكواد أعلاه."; "مباع" -> "لم يتم بيع أي كود من هذا المنتج بعد."; else -> "لا توجد أكواد لهذا المنتج." },
                14f, 400, c(0x71717A), Modifier.fillMaxWidth().padding(32.dp), align = TextAlign.Center)
        }
    }
}
