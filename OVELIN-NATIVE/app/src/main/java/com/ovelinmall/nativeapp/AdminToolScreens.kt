package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// Tailwind values taken from the page sources
private val Pink500 = Color(0xFFEC4899)
private val Pink700 = Color(0xFFBE185D)
private val Zinc500 = Color(0xFF71717A)
private val Ink = Color(0xFF18181B)
private val Full = RoundedCornerShape(50)

@Composable
private fun Page(title: String, onNavigate: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(bottom = 80.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            T(title, 18f, 700, Pink700, Modifier.weight(1f), lh = 1.55f)
            T("رجوع", 14f, 400, Pink500, Modifier.clickable { onNavigate("/admin") })
        }
        content()
    }
}

/** mx-4 bg-white rounded-2xl p-3 mb-3 space-y-2 */
@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp), content = content
)

/** px-3 py-2 rounded-lg bg-white text-sm */
@Composable
private fun Input(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier.fillMaxWidth(), number: Boolean = false) {
    BasicTextField(value, onChange, modifier, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        textStyle = tstyle(14f, 400, Ink, 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { field ->
            Box(Modifier.background(Color.White, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF), lh = 1.43f)
                field()
            }
        })
}

/** w-full py-2 rounded-full bg-pink-500 text-white font-bold text-sm */
@Composable
private fun Submit(label: String) = Box(Modifier.fillMaxWidth().background(Pink500, Full).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
    T(label, 14f, 700, Color.White, lh = 1.43f)
}

/** pages/admin/fraud.tsx — empty state */
@Composable
fun AdminFraudScreen(onNavigate: (String) -> Unit) = Page("🛡️ كشف الاحتيال", onNavigate) {
    if (ADMIN_PREVIEW) AdminFraudRow() else
    T("لا توجد إنذارات", 16f, 400, Zinc500, Modifier.fillMaxWidth().padding(vertical = 32.dp), align = TextAlign.Center)
}

/** pages/admin/flash-sales.tsx */
@Composable
fun AdminFlashSalesScreen(onNavigate: (String) -> Unit) = Page("⚡ العروض السريعة", onNavigate) {
    var discount by remember { mutableStateOf("20") }
    var duration by remember { mutableStateOf("60") }
    FormCard {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            T("اختر منتج", 14f, 400, Ink, Modifier.weight(1f), lh = 1.43f)
            Lucide("chevron-down", 16.dp, Zinc500)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Input(discount, { discount = it }, "الخصم %", Modifier.weight(1f), number = true)
            Input(duration, { duration = it }, "المدة (د)", Modifier.weight(1f), number = true)
        }
        Submit("إنشاء")
    }
    if (ADMIN_PREVIEW) AdminFlashRow()
}

/** pages/admin/abtests.tsx */
@Composable
fun AdminAbTestsScreen(onNavigate: (String) -> Unit) = Page("🧪 اختبارات A/B", onNavigate) {
    var key by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var variants by remember { mutableStateOf("A,B") }
    FormCard {
        Input(key, { key = it }, "مفتاح الاختبار (مثل: hero_cta)")
        Input(description, { description = it }, "الوصف")
        Input(variants, { variants = it }, "المتغيرات (مفصولة بفاصلة)")
        Submit("إنشاء اختبار")
    }
    if (ADMIN_PREVIEW) AdminAbRow()
}

private val SPIN_COLORS = listOf(0xFFEC4899, 0xFFEC4899, 0xFFEC4899, 0xFF8B5CF6, 0xFF06B6D4, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444)
private val SPIN_TYPES = listOf("balance" to "رصيد محفظة", "cashback" to "كاش باك", "points" to "نقاط ولاء", "coupon" to "كوبون خصم", "empty" to "حظاً أوفر")

/** pages/admin/spin.tsx */
@Composable
fun AdminSpinScreen(onNavigate: (String) -> Unit) = Page("🎡 جوائز عجلة الحظ", onNavigate) {
    var label by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("balance") }
    var value by remember { mutableStateOf("1") }
    var weight by remember { mutableStateOf("10") }
    var coupon by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    FormCard {
        Input(label, { label = it }, "اسم الجائزة")
        Box {
            Row(Modifier.fillMaxWidth().clickable { menu = true }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                T(SPIN_TYPES.first { it.first == type }.second, 14f, 400, Ink, Modifier.weight(1f), lh = 1.43f)
                Lucide("chevron-down", 16.dp, Zinc500)
            }
            if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                Column(Modifier.width(200.dp).background(Color.White, RoundedCornerShape(8.dp)).border(1.dp, Color(0xFFE4E4E7), RoundedCornerShape(8.dp))) {
                    for ((id, name) in SPIN_TYPES) T(name, 14f, 400, Ink, Modifier.fillMaxWidth().clickable { type = id; menu = false }.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Input(value, { value = it }, "القيمة", Modifier.weight(1f))
            Input(weight, { weight = it }, "الوزن", Modifier.weight(1f), number = true)
        }
        // placeholder of the coupon field
        if (type == "coupon") Input(coupon, { coupon = it }, "كود الكوبون")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SPIN_COLORS.forEachIndexed { i, swatch ->
                Box(Modifier.size(28.dp).clickable { color = i }.background(Color(swatch), CircleShape)
                    .border(2.dp, if (SPIN_COLORS[color] == swatch) Ink else Color.Transparent, CircleShape))
            }
        }
        Submit("إضافة")
    }
    if (ADMIN_PREVIEW) AdminSpinRow()
}

/** pages/admin/analytics.tsx — funnel and lists appear only with data */
@Composable
fun AdminAnalyticsScreen(onNavigate: (String) -> Unit) = Page("📊 التحليلات", onNavigate) {
    val stats = listOf(
        Triple("أحداث 24س", "0", 0xFFF472B6 to 0xFFDB2777), Triple("جلسات 24س", "0", 0xFFF472B6 to 0xFFDB2777),
        Triple("مستخدمين جدد", "0", 0xFFF472B6 to 0xFFDB2777), Triple("طلبات 24س", "0", 0xFFFB7185 to 0xFFE11D48),
        Triple("إيرادات 24س", "0 ج.س", 0xFFEC4899 to 0xFFEC4899), Triple("طلبات معلقة", "0", 0xFFFACC15 to 0xFFF97316),
        Triple("إيداعات معلقة", "0", 0xFF60A5FA to 0xFF06B6D4), Triple("تذاكر مفتوحة", "0", 0xFF4ADE80 to 0xFF10B981)
    )
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in stats.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((label, v, g) in row) Column(Modifier.weight(1f).background(cssGrad(GDir.BR, Color(g.first), Color(g.second)), RoundedCornerShape(16.dp)).padding(12.dp)) {
                T(label, 12f, 400, Color.White.copy(alpha = 0.9f))
                T(v, 24f, 700, Color.White, Modifier.padding(top = 4.dp), lh = 1.33f)
            }
        }
    }
    if (ADMIN_PREVIEW) AdminFunnelPreview()
}
