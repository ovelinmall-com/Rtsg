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
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val R24 = RoundedCornerShape(24.dp)
private val Muted = Color(0xFF8A5C73)

val BATCH7_TABS = listOf("users", "products", "support", "notify")

/** UsersTab, ProductsTab, admin-support.tsx, NotifyTab. UI only */
@Composable
fun AdminBatchTab7(id: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (id) {
            "users" -> Users()
            "products" -> Products()
            "support" -> Support()
            else -> Notify()
        }
    }
}

@Composable
private fun Box24(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(Color.White, R24).border(2.dp, Color(0x8CC8C8C8), R24).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp), content = content
)

@Composable
private fun Entry(hint: String, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1) {
    var value by remember { mutableStateOf("") }
    BasicTextField(value, { value = it }, modifier, singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.background(Color.White, R16).border(1.dp, c(0xFBCFE8), R16).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Go(label: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit = {}) =
    Box(modifier.clickable(onClick = onClick).background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), R16).padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        T(label, 14f, 700, Color.White, align = TextAlign.Center)
    }

@Composable
private fun Title(text: String) = T(text, 14f, 800, c(0x831843))

@Composable
private fun Note(text: String) = T(text, 11f, 400, Muted)

@Composable
private fun Chips(labels: List<String>) {
    var on by remember { mutableStateOf(0) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            T(label, 11f, 700, if (i == on) Color.White else c(0xBE185D),
                Modifier.clickable { on = i }.background(if (i == on) c(0xEC4899) else Color.White, R12).border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun Users() {
    Box24 {
        Title("⚡ شحن رصيد بالـ ID")
        Entry("ID المستخدم (8 أرقام)"); Entry("المبلغ ج.س"); Entry("ملاحظة (اختياري)")
        Go("شحن الرصيد")
    }
    Box24 { T("مستخدم نشط الآن — 0", 14f, 700, c(0x15803D)) }
    Entry("بحث بالاسم أو الإيميل أو الـ ID...")
    if (ADMIN_PREVIEW) AdminUserCard()
}

@Composable
private fun Products() {
    var form by remember { mutableStateOf(false) }
    Box24 {
        Title("خدمات السوشيال ميديا (SMM)")
        Note("متصل بالمورد الخارجي morethanpanel.com")
        Note("إجمالي الخدمات: 0 خدمة حقيقية")
        Note("فيسبوك: 0 • انستغرام: 0 • تيك توك: 0")
        Note("⚡ الطلبات تُرسل مباشرةً للمورد — ارتباط حقيقي 100%")
        Go("🔌 اختبر الاتصال بالمورد"); Go("بذر SMM")
    }
    Box24 {
        Title("💎 فري فاير — بطاقات الماس")
        Go("💎 إنشاء منتجات فري فاير (110 و 220 ماسة)")
    }
    Chips(listOf("الكل (0)"))
    Go(if (form) "إخفاء النموذج" else "➕ إضافة منتج جديد") { form = !form }
    if (form) Box24 {
        Entry("مثال: instagram أو pubg"); Entry("مثال: نتفليكس بريميوم - شهر"); Entry("مثال: اشتراك نتفليكس مشاركة عائلية", lines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Entry("السعر (ج.س)", Modifier.weight(1f)); Entry("السعر القديم", Modifier.weight(1f))
        }
        Entry("مثال: 1000"); Entry("مثال: 1-2 ساعة"); Entry("شارة تظهر على الكرت")
        Go("إنشاء المنتج")
    }
    if (ADMIN_PREVIEW) AdminProductCard()
}

@Composable
private fun Support() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        T("الدعم", 18f, 900, c(0x831843), Modifier.weight(1f))
    }
    Chips(listOf("إحصائيات", "القوالب"))
    Box24 {
        Note("الحالة:"); Chips(listOf("الكل", "مفتوحة", "بانتظار العميل", "محلولة", "مغلقة"))
        Note("الأولوية:"); Chips(listOf("الكل", "منخفضة", "عادية", "عالية", "عاجلة"))
        Entry("ابحث بالموضوع أو اسم المستخدم...")
    }
    if (ADMIN_PREVIEW) AdminSupportPreview() else
    T("لا توجد تذاكر تطابق الفلاتر", 14f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 40.dp), align = TextAlign.Center)
}

@Composable
private fun Notify() {
    Box24 {
        Title("إرسال إشعار"); Note("فردي أو عام")
        Entry("رقم المستخدم (فارغ = الجميع)"); Entry("العنوان"); Entry("نص الإشعار", lines = 3); Entry("رابط (اختياري) مثل /wallet")
        Go("إرسال")
    }
    Box24 {
        Title("تتبع الإشعارات"); Note("تشخيص كل قناة + إرسال فعلي")
        Title("📱 حالة هذا الجهاز")
        Go("🔍 فحص حالة الجهاز")
        Go("🔬 إرسال تتبع شامل (كل القنوات)")
        if (ADMIN_PREVIEW) AdminTraceResult()
    }
    Box24 {
        Title("🧪 اختبار فوري — إشعار طلب شحن")
        Note("يُرسل إشعار حقيقي الآن لهاتف الأدمن (skandar) — نفس الإشعار الذي يصل عند طلب شحن فعلي")
        Go("📲 إرسال اختبار الآن")
    }
    Box24 {
        Title("🔑 ربط الجهاز بالحساب (External ID)")
        Go("🔗 ربط هذا الجهاز بحسابي الآن")
        Title("🧪 اختبار External ID")
        Note("يختبر قناة APK عبر معرّف الحساب لدى OneSignal؛ يلزم اشتراك هاتف مفعّل بتوكن صالح")
        Go("📲 إرسال اختبار عبر External ID")
    }
}
