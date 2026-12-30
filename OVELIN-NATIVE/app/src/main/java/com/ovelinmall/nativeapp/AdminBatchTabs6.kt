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
private val Muted = Color(0xFF8A5C73)

val BATCH6_TABS = listOf("posts", "db-usage", "system-alerts", "analytics")

/** UI only: zero / empty values until wired */
@Composable
fun AdminBatchTab6(id: String) {
    Column(Modifier.fillMaxWidth().background(Color.White, R16).padding(8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (id) {
            "posts" -> Posts()
            "db-usage" -> DbUsage()
            "system-alerts" -> Alerts()
            else -> Analytics()
        }
    }
}

private fun Modifier.card(border: Long, r: RoundedCornerShape = R24) = fillMaxWidth().background(Color.White, r).border(1.dp, c(border), r).padding(16.dp)

@Composable
private fun Entry(hint: String, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1) {
    var value by remember { mutableStateOf("") }
    BasicTextField(value, { value = it }, modifier, singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), R16).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Tick(label: String, initial: Boolean) {
    var on by remember { mutableStateOf(initial) }
    T((if (on) "☑ " else "☐ ") + label, 14f, 700, c(0x9D174D), Modifier.clickable { on = !on })
}

@Composable
private fun Wide(label: String) = Box(Modifier.fillMaxWidth().background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), R16).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
    T(label, 14f, 700, Color.White)
}

@Composable
private fun Posts() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.background(cssGrad(GDir.BR, c(0xEC4899), c(0xE11D48)), R16).padding(8.dp)) { Lucide("newspaper", 16.dp, Color.White) }
        Column {
            T("إدارة المنشورات", 14f, 800, c(0x831843))
            T("0 منشور", 10f, 400, Muted)
        }
    }
    Column(Modifier.card(0xE4E4E7), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("➕ منشور جديد", 14f, 800, c(0x831843))
        Entry("عنوان المنشور *"); Entry("ملخص قصير"); Entry("نص المنشور الكامل", lines = 4)
        Column(Modifier.fillMaxWidth().border(2.dp, c(0xFBCFE8), R16).padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(40.dp).background(c(0xFCE7F3), RoundedCornerShape(50)), contentAlignment = Alignment.Center) { Lucide("newspaper", 20.dp, c(0xEC4899)) }
            T("اضغط لرفع صورة المنشور", 14f, 700, c(0xBE185D))
            T("PNG، JPG، WEBP", 11f, 400, c(0xF472B6))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Entry("القسم (مثل: تحديثات)", Modifier.weight(1f)); Entry("وسوم: tag1, tag2", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Tick("منشور (مرئي للعملاء)", true); Tick("مثبّت", false) }
        Wide("نشر")
    }
    if (ADMIN_PREVIEW) AdminPostRow() else
    T("لا توجد منشورات بعد", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 48.dp), align = TextAlign.Center)
}

@Composable
private fun DbUsage() {
    T("🗄️ مساحة قاعدة البيانات", 18f, 900, c(0x18181B))
    Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0x18181B), c(0x27272A), c(0x000000)), R24).padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(Modifier.size(128.dp).border(10.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("0%", 24f, 900, Color.White)
                    T("مستخدم", 10f, 700, c(0xA1A1AA))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, color) in listOf("المستخدم" to 0xA1A1AAL, "حد المتابعة الثابت" to 0xA1A1AAL, "المتبقي من حد المتابعة" to 0x34D399L)) Column {
                    T(label, 12f, 700, c(color))
                    T("—", 18f, 900, Color.White)
                }
            }
        }
        T("حد المتابعة المعروض ثابت عند 5GB، ولا يغيّر حصة مزود قاعدة البيانات.", 10f, 400, c(0xA1A1AA), Modifier.padding(top = 12.dp))
    }
    Column(Modifier.fillMaxWidth().border(2.dp, c(0xFFE4E6), R24).padding(20.dp)) {
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            T("🧹 تفريغ الطلبات يدوياً", 14f, 900, c(0x18181B), Modifier.weight(1f))
            T("تفريغ الآن", 11f, 700, Color.White, Modifier.background(c(0xE11D48), R12).padding(horizontal = 16.dp, vertical = 8.dp))
        }
        T("لا تُحذف الطلبات تلقائياً. التفريغ اليدوي يحذف الطلبات العادية فقط، ويحفظ الطلبات المعلقة والجارية وكل طلبات الخدمة المتكررة مرتين أو أكثر لكل عميل.", 11f, 400, Muted, lh = 1.82f)
        if (ADMIN_PREVIEW) AdminPurgeResult()
    }
}

@Composable
private fun Alerts() {
    Column(Modifier.card(0xFFE4E6)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide("bell-ring", 16.dp, c(0xBE123C))
            T("مركز التنبيهات", 12f, 900, c(0xBE123C), Modifier.weight(1f))
            Box(Modifier.size(44.dp).border(1.dp, c(0xFFE4E6), R16), contentAlignment = Alignment.Center) { Lucide("refresh-cw", 16.dp, c(0xE11D48)) }
        }
        T("تنبيهات النظام", 24f, 900, c(0x0F172A))
        T("تأكيدات شحن العملات الرقمية، تسجيل الأعضاء الجدد، وتنبيهات أرصدة الموردين في سجل واحد.", 14f, 400, c(0x475569), Modifier.padding(top = 4.dp), lh = 1.71f)
        T("يسجل النظام التنبيه هنا، ويحاول إرساله أيضاً إلى أجهزة الإدارة المسجلة للإشعارات.", 12f, 400, c(0x64748B), Modifier.padding(top = 16.dp), lh = 1.66f)
    }
    Column(Modifier.card(0xFFE4E6), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide("dollar-sign", 20.dp, c(0xE11D48))
            Column {
                T("حدود الرصيد والشحن", 16f, 900, c(0x0F172A))
                T("تنبيهات الموردين بالدولار، وحد الشحن العادي بالجنيه السوداني.", 12f, 400, c(0x64748B))
            }
        }
        Amount("تنبيه رصيد المورد 1", "USD", "تنبيه مرة عند وصول الرصيد إلى هذا الحد أو أقل. أدخل 0 لإيقافه؛ ويعاد التنبيه بعد ارتفاع الرصيد فوق الحد ثم انخفاضه مجدداً.")
        Amount("تنبيه رصيد المورد 2", "USD", "تنبيه مرة عند وصول الرصيد إلى هذا الحد أو أقل. أدخل 0 لإيقافه؛ ويعاد التنبيه بعد ارتفاع الرصيد فوق الحد ثم انخفاضه مجدداً.")
        Amount("الحد الأدنى للشحن العادي", "SDG · ج.س", "يطبق على طرق الشحن العادية، ولا يطبق على Binance Pay. أدخل 0 للسماح بأي مبلغ موجب.")
        T("فحص أرصدة الموردين يتم كل 5 دقائق عند تفعيل حد الرصيد.", 12f, 400, c(0x64748B))
        Wide("حفظ الإعدادات")
    }
    if (ADMIN_PREVIEW) AdminAlertRow() else Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Lucide("bell-ring", 28.dp, c(0xFDA4AF), Modifier.padding(bottom = 8.dp))
        T("لا توجد تنبيهات مسجلة حالياً", 16f, 700, c(0x334155))
        T("ستظهر هنا تأكيدات الدفع والتسجيل وتنبيهات الموردين الجديدة.", 12f, 400, c(0x64748B), Modifier.padding(top = 4.dp), align = TextAlign.Center)
    }
}

@Composable
private fun Amount(label: String, unit: String, help: String) {
    var value by remember { mutableStateOf("0") }
    Column(Modifier.card(0xFFE4E6, R16)) {
        T(label, 14f, 900, c(0x1E293B))
        Row(Modifier.padding(top = 8.dp).fillMaxWidth().background(c(0xF8FAFC), R12).border(1.dp, c(0xE2E8F0), R12).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            T(unit, 12f, 900, c(0xBE123C))
            BasicTextField(value, { value = it }, Modifier.weight(1f).padding(start = 8.dp), singleLine = true,
                textStyle = tstyle(18f, 900, c(0x0F172A), 1.4f, TextAlign.Left, 0f, false, null, null))
        }
        T(help, 12f, 400, c(0x64748B), Modifier.padding(top = 8.dp), lh = 1.66f)
    }
}

@Composable
private fun Analytics() {
    var days by remember { mutableStateOf(7) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T("التحليلات المتقدمة", 18f, 900, c(0x831843))
            T("إيرادات • طلبات • مستخدمون", 11f, 400, Muted)
        }
        for (d in listOf(7, 14, 30)) T("${d}ي", 12f, 700, if (d == days) Color.White else c(0xBE185D),
            Modifier.clickable { days = d }.background(if (d == days) c(0xEC4899) else Color.White, R12).padding(horizontal = 10.dp, vertical = 6.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((icon, label, colors) in listOf(Triple("dollar-sign", "الإيرادات", 0xEC4899L to 0xE11D48L), Triple("shopping-bag", "الطلبات", 0xA855F7L to 0x4F46E5L), Triple("users", "مستخدم جديد", 0x10B981L to 0x0D9488L))) {
            Column(Modifier.weight(1f).background(cssGrad(GDir.BR, c(colors.first), c(colors.second)), R16).padding(12.dp)) {
                Lucide(icon, 16.dp, Color.White)
                T(if (icon == "dollar-sign") "\$0 USD" else "0", 20f, 900, Color.White)
                T(label, 9f, 400, Color.White.copy(alpha = 0.8f))
            }
        }
    }
    for ((title, sub, h) in listOf(Triple("الإيرادات اليومية", "متوسط \$0 USD/يوم", 160), Triple("الطلبات اليومية", "0 طلب مكتمل", 144), Triple("المستخدمون الجدد", "0 تسجيل جديد", 144))) {
        Column(Modifier.card(0xE4E4E7)) {
            T(title, 14f, 900, c(0x831843))
            T(sub, 10f, 400, Muted)
            if (ADMIN_PREVIEW) AdminZeroBars(days, h)
            else Box(Modifier.fillMaxWidth().height(h.dp), contentAlignment = Alignment.Center) { T("جاري التحميل…", 14f, 400, c(0xF9A8D4)) }
        }
    }
}
