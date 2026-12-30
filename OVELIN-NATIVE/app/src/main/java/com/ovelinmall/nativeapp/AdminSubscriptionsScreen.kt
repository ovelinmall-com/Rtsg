package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val r12 = RoundedCornerShape(12.dp)
private val r16 = RoundedCornerShape(16.dp)
private fun Modifier.line(bg: Color, border: Long, shape: androidx.compose.ui.graphics.Shape, w: Int = 1) = background(bg, shape).border(w.dp, c(border), shape)

/** pages/admin/subscriptions.tsx (locked on the site by APP_SUBSCRIPTIONS_ENABLED = false). UI only. */
@Composable
fun AdminSubscriptionsScreen(onNavigate: (String) -> Unit) {
    var tab by remember { mutableStateOf("plans") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().line(Color.White, 0xFCE7F3, RoundedCornerShape(0.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable { onNavigate("/admin") }.padding(6.dp)) { Lucide("arrow-left", 20.dp, c(0xEC4899)) }
            T("🔁 اشتراكات التطبيقات", 16f, 800, c(0x9D174D), Modifier.padding(start = 8.dp).weight(1f))
            if (tab == "plans") Row(Modifier.pressable { showForm = !showForm; editing = false }.background(c(0xEC4899), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide(if (showForm) "x" else "plus", 14.dp, Color.White)
                T(if (showForm) "إلغاء" else "خطة جديدة", 12f, 700, Color.White)
            }
        }
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((id, label) in listOf("plans" to "الخطط (${if (ADMIN_PREVIEW) 1 else 0})", "customers" to "اشتراكات العملاء")) {
                val on = tab == id
                Box(Modifier.weight(1f).clickable { tab = id }.line(if (on) c(0xEC4899) else Color.White, if (on) 0xEC4899 else 0xFBCFE8, r16).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    T(label, 12f, 700, if (on) Color.White else c(0xBE185D))
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tab == "plans") {
                if (showForm) PlanForm(editing)
                if (ADMIN_PREVIEW) {
                    Section("check-circle-2", "الخطط المفعّلة (1)", 0x047857)
                    PlanCard { editing = true; showForm = true }
                } else Empty("package", "لا توجد خطط اشتراك", "اضغط \"خطة جديدة\" لإضافة أول خطة")
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stat("0", "نشط", 0x059669, 0xD1FAE5, 24f, Modifier.weight(1f))
                    Stat("0", "ملغي", 0xEF4444, 0xFEE2E2, 24f, Modifier.weight(1f))
                    Stat("0", "إيراد نشط (USD)", 0xDB2777, 0xE4E4E7, 18f, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for ((v, label) in listOf("all" to "الكل", "active" to "نشط", "cancelled" to "ملغي", "expired" to "منتهي")) {
                        val on = filter == v
                        Box(Modifier.clickable { filter = v }.line(if (on) c(0xEC4899) else Color.White, if (on) 0xEC4899 else 0xFBCFE8, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
                            T(label, 12f, 700, if (on) Color.White else c(0xBE185D))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.line(Color.White, 0xFBCFE8, CircleShape).padding(6.dp)) { Lucide("refresh-cw", 14.dp, c(0xEC4899)) }
                }
                if (ADMIN_PREVIEW) AdminCustomerSubCard() else
                Empty("users", "لا توجد اشتراكات", null)
            }
        }
    }
}

@Composable
private fun Section(icon: String, label: String, color: Long) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Lucide(icon, 14.dp, c(color))
        T(label, 11f, 700, c(color))
    }

@Composable
private fun Empty(icon: String, title: String, sub: String?) =
    Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Lucide(icon, 48.dp, c(0xF472B6), Modifier.alpha(0.3f).padding(bottom = 12.dp))
        T(title, 16f, 700, c(0xF472B6))
        if (sub != null) T(sub, 12f, 400, c(0xF472B6).copy(alpha = 0.7f), Modifier.padding(top = 4.dp), align = TextAlign.Center)
    }

@Composable
private fun Stat(value: String, label: String, color: Long, border: Long, size: Float, modifier: Modifier) =
    Column(modifier.line(Color.White, border, r16).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(value, size, 900, c(color))
        T(label, 10f, 400, c(0x71717A), Modifier.padding(top = 2.dp))
    }

@Composable
private fun PlanCard(onEdit: () -> Unit) {
    var active by remember { mutableStateOf(true) }
    Row(Modifier.fillMaxWidth().alpha(if (active) 1f else 0.7f).line(Color.White, if (active) 0xFCE7F3 else 0xE4E4E7, r16).padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        T("📦", 24f, 400, Color.Black, lh = 1f)
        Column(Modifier.weight(1f)) {
            T("—", 14f, 800, c(0x831843), lh = 1.25f)
            T("—", 11f, 500, c(0xDB2777))
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((t, fg, line) in listOf(Triple("$— USD", 0xBE185DL, 0xFBCFE8L), Triple("كل — يوم", 0xBE123CL, 0xFECDD3L))) {
                    T(t, 10f, 700, c(fg), Modifier.line(Color.White, line, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.clickable { active = !active }) { Lucide(if (active) "toggle-right" else "toggle-left", 24.dp, c(if (active) 0x10B981 else 0xA1A1AA)) }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(28.dp).clickable(onClick = onEdit).line(Color.White, 0xFBCFE8, CircleShape), contentAlignment = Alignment.Center) { Lucide("edit-3", 14.dp, c(0xDB2777)) }
                Box(Modifier.size(28.dp).line(c(0xFEF2F2), 0xFECACA, CircleShape), contentAlignment = Alignment.Center) { Lucide("trash-2", 14.dp, c(0xEF4444)) }
            }
        }
    }
}

@Composable
private fun PlanForm(editing: Boolean) {
    val v = remember { mutableStateMapOf<String, String>() }
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().line(Color.White, 0xFBCFE8, r16).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T(if (editing) "✏️ تعديل الخطة" else "➕ إضافة خطة جديدة", 14f, 700, c(0x9D174D))
        Box {
            Row(Modifier.fillMaxWidth().clickable { menu = true }.line(Color.White, 0xFBCFE8, r12).padding(horizontal = 12.dp, vertical = 8.dp)) {
                T("اختر منتج الاشتراك", 14f, 400, c(0x111827), Modifier.weight(1f))
                Lucide("chevron-down", 16.dp, c(0x6B7280))
            }
            if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                T("اختر منتج الاشتراك", 14f, 400, c(0x111827), Modifier.width(240.dp).line(Color.White, 0xFBCFE8, r12).clickable { menu = false }.padding(12.dp))
            }
        }
        Field(v, "name", null, "اسم الخطة (مثال: شهر واحد)")
        Field(v, "desc", null, "وصف (اختياري)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field(v, "price", "السعر (USD)", "9.99") }
            Box(Modifier.weight(1f)) { Field(v, "days", "المدة (يوم)", "30") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field(v, "off", "خصم %", "0") }
            Box(Modifier.weight(1f)) { Field(v, "order", "الترتيب", "0") }
        }
        Box(Modifier.fillMaxWidth().background(cssGrad(GDir.L, c(0xEC4899), c(0xE11D48)), r12).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            T(if (editing) "💾 حفظ التعديلات" else "✅ إضافة الخطة", 14f, 700, Color.White)
        }
    }
}

@Composable
private fun Field(values: MutableMap<String, String>, key: String, label: String?, hint: String) {
    val value = values[key] ?: ""
    Column {
        if (label != null) T(label, 10f, 700, c(0xBE185D), Modifier.padding(bottom = 2.dp))
        BasicTextField(value, { values[key] = it }, Modifier.fillMaxWidth(), singleLine = true,
            textStyle = tstyle(14f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Box(Modifier.line(Color.White, 0xFBCFE8, r12).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                    f()
                }
            })
    }
}
