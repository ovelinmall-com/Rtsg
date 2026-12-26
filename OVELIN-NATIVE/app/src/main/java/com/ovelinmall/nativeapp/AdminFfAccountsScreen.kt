package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val PRIMARY = Color(0xFFFF0066) // --color-primary: hsl(336 100% 50%)
private val r12 = RoundedCornerShape(12.dp)

/** pages/admin/freefire-accounts.tsx (locked on the site by GAME_SERVICES_ENABLED = false). UI only. */
@Composable
fun AdminFfAccountsScreen(onNavigate: (String) -> Unit) {
    var form by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c(0xF9FAFB))) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.R, PRIMARY, c(0xEC4899))).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 20.dp)) {
            Row(Modifier.clickable { onNavigate("/admin") }.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.8f))
                T("لوحة التحكم", 14f, 400, Color.White.copy(alpha = 0.8f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("حسابات Free Fire", 20f, 900, Color.White, Modifier.weight(1f))
                Box(Modifier.pressable { form = true }.background(Color.White, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    T("+ إضافة حساب", 14f, 700, PRIMARY)
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (form) AccountForm { form = false }
            else if (ADMIN_PREVIEW) AccountRow { form = true }
            else Column(Modifier.fillMaxWidth().padding(vertical = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Lucide("image-plus", 48.dp, c(0x9CA3AF), Modifier.alpha(0.3f).padding(bottom = 12.dp))
                T("لا توجد حسابات — اضغط «إضافة حساب»", 14f, 400, c(0x9CA3AF), align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun AccountRow(onEdit: () -> Unit) {
    val r16 = RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().background(Color.White, r16).border(1.dp, c(0xF3F4F6), r16).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp).background(c(0xFDF2F8), r12), contentAlignment = Alignment.Center) { Lucide("image-plus", 24.dp, PRIMARY.copy(alpha = 0.4f)) }
        Column(Modifier.weight(1f)) {
            T("—", 16f, 700, c(0x111827), maxLines = 1)
            T("$— USD", 14f, 600, PRIMARY)
            T("متوفر", 12f, 700, c(0x15803D), Modifier.padding(top = 2.dp).background(c(0xDCFCE7), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Box(Modifier.clickable(onClick = onEdit).background(c(0xEFF6FF), r12).padding(8.dp)) { Lucide("edit-3", 16.dp, c(0x2563EB)) }
        Box(Modifier.background(c(0xFEF2F2), r12).padding(8.dp)) { Lucide("trash-2", 16.dp, c(0xEF4444)) }
    }
}

@Composable
private fun AccountForm(onClose: () -> Unit) {
    val v = remember { mutableStateMapOf<String, String>() }
    var status by remember { mutableStateOf("متوفر") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            T("إضافة حساب جديد", 18f, 900, c(0x111827), Modifier.weight(1f))
            Box(Modifier.clickable(onClick = onClose).padding(4.dp)) { Lucide("x", 20.dp, c(0x6B7280)) }
        }
        Section("📸 صور الحساب")
        Row(
            Modifier.fillMaxWidth().background(c(0xFDF2F8).copy(alpha = 0.5f), r12).drawBehind {
                drawRoundRect(c(0xFBCFE8), cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
            }.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
        ) {
            Lucide("camera", 20.dp, PRIMARY)
            T("أضف صور الحساب", 14f, 700, PRIMARY)
        }
        Section("📋 المعلومات الأساسية")
        Field("اسم الحساب *", v, "مثال: حساب ماسي نادر")
        Field("السعر (USD) *", v, number = true)
        T("الحالة", 12f, 700, c(0x6B7280))
        var menu by remember { mutableStateOf(false) }
        Box {
            Row(Modifier.fillMaxWidth().clickable { menu = true }.background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                T(status, 14f, 400, c(0x111827), Modifier.weight(1f))
                Lucide("chevron-down", 16.dp, c(0x6B7280))
            }
            if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                Column(Modifier.width(220.dp).background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12)) {
                    for (s in listOf("متوفر", "محجوز", "مباع")) T(s, 14f, 400, c(0x111827), Modifier.fillMaxWidth().clickable { status = s; menu = false }.padding(12.dp))
                }
            }
        }
        Section("🏆 إحصائيات الحساب")
        for ((a, b) in listOf("المستوى" to "أسلحة Evo", "عدد السكنات" to "عدد الشخصيات", "الرتبة" to "السيرفر")) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val numeric = a != "الرتبة"
                Box(Modifier.weight(1f)) { Field(a, v, number = numeric) }
                Box(Modifier.weight(1f)) { Field(b, v, number = numeric) }
            }
        }
        Section("📝 وصف ومميزات")
        Field("وصف الحساب", v, "وصف مختصر عن الحساب...", lines = 3)
        Field("المميزات (كل ميزة في سطر)", v, "بدون قفل جهاز\nحساب قديم وموثوق\nتسليم فوري", lines = 4)
        Field("الترتيب (رقم أقل = يظهر أولاً)", v, number = true)
        Box(Modifier.fillMaxWidth().background(PRIMARY, r12).padding(vertical = 14.dp), contentAlignment = Alignment.Center) { T("إضافة الحساب", 14f, 900, Color.White) }
    }
}

@Composable
private fun Section(title: String) = T(title, 14f, 900, c(0x1F2937), Modifier.padding(top = 8.dp))

@Composable
private fun Field(label: String, values: MutableMap<String, String>, hint: String = "", number: Boolean = false, lines: Int = 1) {
    val value = values[label] ?: ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(label, 12f, 700, c(0x6B7280))
        BasicTextField(value, { values[label] = it }, Modifier.fillMaxWidth(), singleLine = lines == 1, minLines = lines,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            textStyle = tstyle(14f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Box(Modifier.background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                    f()
                }
            })
    }
}
