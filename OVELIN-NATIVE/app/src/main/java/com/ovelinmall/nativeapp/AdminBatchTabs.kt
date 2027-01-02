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
private val r16 = RoundedCornerShape(16.dp)

val BATCH_TABS = listOf("faq", "status", "giftcards", "prizes")

/** FaqTab, StatusTab, GiftCardsTab, PrizesTab of dashboard.tsx. UI only: lists are empty until wired. */
@Composable
fun AdminBatchTab(id: String) {
    when (id) {
        "faq" -> Panel("circle-help", "الأسئلة الشائعة", "0 سؤال") {
            var active by remember { mutableStateOf(true) }
            In("السؤال"); In("الجواب", 3)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                In("الفئة", modifier = Modifier.weight(1f)); In("ترتيب", modifier = Modifier.weight(1f))
                Box(Modifier.weight(1f).clickable { active = !active }.background(Color.White, r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    T((if (active) "☑" else "☐") + " نشط", 12f, 700, c(0xBE185D))
                }
            }
            Primary("إضافة سؤال")
        }
        "status" -> Panel("activity", "حالة النظام", "0 مكون") {
            var status by remember { mutableStateOf("operational") }
            var menu by remember { mutableStateOf(false) }
            In("اسم المكون (مثل API)"); In("الوصف")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().clickable { menu = true }.border(1.dp, c(0xFBCFE8), r16).padding(horizontal = 12.dp, vertical = 10.dp)) { T("$status ▾", 14f, 400, c(0x111827)) }
                    if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                        Column(Modifier.width(180.dp).background(Color.White, r16).border(1.dp, c(0xFBCFE8), r16)) {
                            for (s in listOf("operational", "degraded", "outage", "maintenance"))
                                T(s, 14f, 400, c(0x111827), Modifier.fillMaxWidth().clickable { status = s; menu = false }.padding(12.dp))
                        }
                    }
                }
                In("ترتيب", modifier = Modifier.weight(1f))
            }
            Primary("إضافة مكون")
        }
        "giftcards" -> Panel("gift", "بطاقات الهدايا", "0 بطاقة") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                In("المبلغ ج.س", modifier = Modifier.weight(1f)); In("تنتهي خلال (يوم)", modifier = Modifier.weight(1f))
            }
            In("رسالة (اختياري)"); In("رقم المستخدم المستلم (اختياري)"); Primary("إصدار بطاقة جديدة")
        }
        else -> Panel("trophy", "سحوبات الجوائز", "0 سحب") {
            In("عنوان السحب"); In("الوصف"); In("اسم الجائزة")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                In("قيمة الجائزة (ج.س)", modifier = Modifier.weight(1f)); In("ج.س لكل تذكرة", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                In("yyyy-mm-dd --:--", modifier = Modifier.weight(1f)); In("yyyy-mm-dd --:--", modifier = Modifier.weight(1f))
            }
            In("تدرج اللون (Tailwind)"); Primary("إنشاء سحب")
        }
    }
}

@Composable
private fun Panel(icon: String, title: String, sub: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), r16).padding(8.dp)) { Lucide(icon, 16.dp, Color.White) }
            Column {
                T(title, 14f, 800, Th.OnSurface)
                T(sub, 10f, 400, Th.OnSurfaceMuted)
            }
        }
        val card = RoundedCornerShape(24.dp)
        Column(Modifier.fillMaxWidth().background(Color.White, card).border(2.dp, Color(0x8CC8C8C8), card).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun In(hint: String, lines: Int = 1, modifier: Modifier = Modifier.fillMaxWidth()) {
    var value by remember { mutableStateOf("") }
    BasicTextField(value, { value = it }, modifier, singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), r16).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Primary(label: String) =
    Box(Modifier.fillMaxWidth().background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), r16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        T(label, 14f, 700, Color.White)
    }
