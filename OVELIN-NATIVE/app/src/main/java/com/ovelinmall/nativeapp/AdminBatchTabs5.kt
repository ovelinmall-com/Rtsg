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

private fun c(v: Long) = Color(0xFF000000 or v)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val R24 = RoundedCornerShape(24.dp)
private val Primary = Color(0xFFFF0066) // hsl(336 100% 50%)
private val Muted = Color(0xFF8A5C73)

val BATCH5_TABS = listOf("limited-admins", "deposit-requests", "travel", "system")

/** UI only: empty states until wired */
@Composable
fun AdminBatchTab5(id: String) {
    Column(Modifier.fillMaxWidth().background(Color.White, R16).padding(8.dp), verticalArrangement = Arrangement.spacedBy(if (id == "limited-admins") 24.dp else 12.dp)) {
        when (id) {
            "limited-admins" -> LimitedAdmins()
            "deposit-requests" -> AdminDepositsLive()
            "deposit-requests-old" -> {
                Title("wallet", "طلبات الشحن", "0 بانتظار المراجعة")
                if (ADMIN_PREVIEW) AdminDepositCard() else
                Box(Modifier.fillMaxWidth().background(Color.White, R16).border(2.dp, c(0xE4E4E7), R16).padding(24.dp)) {
                    T("لا توجد طلبات شحن بانتظار المراجعة 🎉", 14f, 400, c(0xF472B6), Modifier.fillMaxWidth(), align = TextAlign.Center)
                }
            }
            "travel" -> Travel()
            else -> SystemInfo()
        }
    }
}

@Composable
private fun Title(icon: String, title: String, sub: String) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), R16).padding(8.dp)) { Lucide(icon, 16.dp, Color.White) }
        Column {
            T(title, 14f, 800, c(0x831843))
            T(sub, 10f, 400, Muted)
        }
    }

@Composable
private fun Entry(hint: String, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1) {
    var value by remember { mutableStateOf("") }
    BasicTextField(value, { value = it }, modifier, singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.background(Color.White, R12).border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().border(1.dp, c(0xE4E4E7), R16).padding(16.dp), content = content)

@Composable
private fun LimitedAdmins() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).background(Primary.copy(alpha = 0.1f), R12), contentAlignment = Alignment.Center) { Lucide("shield-check", 24.dp, Primary) }
        Column(Modifier.weight(1f)) {
            T("المشرفون المحدودون", 20f, 700, c(0x111827))
            T("فوّض الدعم وشحن المحفظة لحسابات موثوقة، دون منحها مفاتيح المتجر.", 14f, 400, Muted, Modifier.padding(top = 4.dp))
        }
    }
    Section {
        T("ما الذي يحصل عليه المشرف المحدود؟", 16f, 600, c(0x111827), Modifier.padding(bottom = 12.dp))
        Bullet("life-buoy", "صلاحية الدعم وطلبات شحن المحفظة فقط.")
        Bullet("user-circle", "يظهر له مدخل لوحة الإشراف داخل صفحة حسابي.")
        Bullet("bell", "يتلقى الإشعارات الخاصة بهذين القسمين فقط.")
        Bullet("lock", "لا يملك أي صلاحيات إدارية أخرى: لا منتجات، لا طلبات، لا مستخدمين، لا إعدادات.")
        Bullet("wallet", "الترقية متاحة لحساب مسجّل وغير محظور فقط، ولا يمكن دعوة حسابات جديدة أو تعديل الصلاحيات يدويًا.")
    }
    Section {
        T("البريد الإلكتروني للحساب المراد ترقيته", 14f, 600, c(0x111827), Modifier.padding(bottom = 12.dp))
        Entry("name@example.com")
        Row(Modifier.padding(top = 8.dp).fillMaxWidth().height(44.dp).background(Primary, R12), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Lucide("user-plus", 16.dp, Color.White)
            T("ترقية إلى مشرف محدود", 14f, 600, Color.White)
        }
    }
    Column(Modifier.fillMaxWidth().border(1.dp, c(0xE4E4E7), R16)) {
        T("الحسابات الحالية (0)", 16f, 600, c(0x111827), Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xE4E4E7)))
        if (ADMIN_PREVIEW) AdminLimitedRow() else
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Lucide("shield-check", 40.dp, Muted.copy(alpha = 0.5f), Modifier.padding(bottom = 8.dp))
            T("لا يوجد مشرفون محدودون بعد", 16f, 500, c(0x111827), align = TextAlign.Center)
            T("رقِّ حسابًا موثوقًا بالبريد الإلكتروني ليتولى الدعم وطلبات الشحن.", 14f, 400, Muted, Modifier.padding(top = 4.dp), align = TextAlign.Center)
        }
    }
}

@Composable
private fun Travel() {
    Title("plane", "السفر والوجهات", "0 وجهة • 0 حجز")
    Column(Modifier.fillMaxWidth().background(Color.White, R24).border(2.dp, c(0xE4E4E7), R24).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Entry("اسم الوجهة", Modifier.weight(1f)); Entry("الدولة", Modifier.weight(1f))
        }
        Entry("الوصف", lines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (h in listOf("السعر ج.س", "نقاط VIP", "أيام")) Entry(h, Modifier.weight(1f))
        }
        Entry("رابط صورة"); Entry("أبرز المعالم (مفصول بفواصل)")
        Box(Modifier.fillMaxWidth().background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), R16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { T("إضافة وجهة", 14f, 700, Color.White) }
    }
    if (ADMIN_PREVIEW) AdminSavedRow("travel")
    Title("plane", "الحجوزات", "0")
    if (ADMIN_PREVIEW) AdminBookingRow() else
    T("لا توجد حجوزات", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 16.dp), align = TextAlign.Center)
}

@Composable
private fun SystemInfo() {
    Title("settings", "الاتصالات الخارجية", "القيم تُدار من خارج الكود")
    Row(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), R24).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.background(Color.White.copy(alpha = 0.2f), R16).padding(8.dp)) { Lucide("lock", 20.dp, Color.White) }
        Column(Modifier.weight(1f)) {
            T("الإدخال خارج الموقع", 14f, 800, Color.White)
            T("مفيش مكان جوّا الموقع تكتب فيه أرقام أو مفاتيح. كل القيم بتتدخل من خزنة Replit الآمنة (Secrets) برّا، والموقع بيقرأها مباشرة. الجدول التالي بيوريك حالة كل خدمة.", 11f, 400, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 4.dp), lh = 1.625f)
        }
    }
    if (ADMIN_PREVIEW) AdminServiceRow() else
    T("لا توجد خدمات", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 24.dp), align = TextAlign.Center)
    T("💡 لتعديل أي قيمة: افتح Secrets في شريط Replit الجانبي، أضف أو عدّل المفتاح، ثم أعد تشغيل سيرفر API.", 11f, 400, c(0x9D174D),
        Modifier.fillMaxWidth().border(1.dp, c(0xFCE7F3), R16).padding(12.dp), lh = 1.625f)
}

@Composable
private fun Bullet(icon: String, text: String) = Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Lucide(icon, 16.dp, Primary, Modifier.padding(top = 2.dp))
    T(text, 14f, 400, c(0x111827), Modifier.weight(1f))
}
