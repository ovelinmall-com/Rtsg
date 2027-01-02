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
private val R24 = RoundedCornerShape(24.dp)
private val Muted = Color(0xFF8A5C73)

private fun Modifier.fancy(r: RoundedCornerShape) = fillMaxWidth().background(Color.White, r).border(2.dp, Color(0x8CC8C8C8), r)

@Composable
private fun Pill(text: String, fg: Long, bg: Long = 0xFFFFFF, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) =
    T(text, 10f, 700, c(fg), modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .background(c(bg), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 4.dp))

@Composable
private fun Input(hint: String, lines: Int = 1, modifier: Modifier = Modifier.fillMaxWidth()) {
    var v by remember { mutableStateOf("") }
    BasicTextField(v, { v = it }, modifier, singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), R12).padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (v.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Go(text: String, modifier: Modifier = Modifier.fillMaxWidth()) =
    Box(modifier.background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), R12).padding(10.dp), contentAlignment = Alignment.Center) { T(text, 12f, 700, Color.White) }

/** ProductsTab row (preview values) */
@Composable
fun AdminProductCard() {
    var edit by remember { mutableStateOf<String?>(null) }
    var active by remember { mutableStateOf(true) }
    Column(Modifier.fancy(RoundedCornerShape(16.dp)).padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                T("—", 14f, 700, c(0x831843), lh = 1.25f)
                T("—", 10f, 400, Muted, maxLines = 2)
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { Pill("—", 0xBE185D); Pill(if (active) "نشط" else "موقوف", 0xBE185D) }
            }
            T("— ج.س", 14f, 800, c(0xDB2777))
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Pill("✎ السعر (ج.س)", 0xBE185D) { edit = if (edit == "p") null else "p" }
            Pill("✎ الوصف", 0x6D28D9, 0xF5F3FF) { edit = if (edit == "d") null else "d" }
            Pill(if (active) "إيقاف" else "تفعيل", 0xBE123C) { active = !active }
            Pill("حذف", 0xDC2626, 0xFEF2F2)
        }
        if (edit != null) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Input(if (edit == "p") "السعر بالدولار" else "الوصف", if (edit == "p") 1 else 3, Modifier.weight(1f))
            Go("حفظ", Modifier.width(64.dp))
        }
    }
}

/** admin-support.tsx: ticket row, ticket view, templates, statistics (preview values) */
@Composable
fun AdminSupportPreview() {
    var view by remember { mutableStateOf("list") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((id, label) in listOf("list" to "الدعم", "stats" to "إحصائيات", "templates" to "القوالب"))
            Pill(label, if (view == id) 0xFFFFFF else 0xBE185D, if (view == id) 0xEC4899 else 0xFCE7F3) { view = id }
    }
    when (view) {
        "list" -> Column(Modifier.fancy(R24).clickable { view = "ticket" }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            T("—", 14f, 700, c(0x831843), maxLines = 1)
            T("#— • @— • —", 10f, 400, Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Pill("غير معيّن", 0xB45309, 0xFEF3C7); Pill("مفتوحة", 0xBE185D, 0xFCE7F3) }
        }
        "ticket" -> Ticket { view = "list" }
        "templates" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var form by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("قوالب الردود السريعة", 14f, 800, c(0x831843), Modifier.weight(1f))
                Pill("جديد", 0xFFFFFF, 0xEC4899) { form = !form }
            }
            if (form) Column(Modifier.fancy(R24).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("قالب جديد", 14f, 800, c(0x831843))
                Input("العنوان (مثل: تأكيد الطلب)"); Input("", 4); Go("حفظ")
            }
            T("لا توجد قوالب — أضف قوالب لتسريع الرد على الأسئلة المتكررة", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 32.dp), align = TextAlign.Center)
        }
        else -> Stats()
    }
}

@Composable
private fun Ticket(onBack: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("← العودة", 12f, 700, c(0xDB2777), Modifier.clickable(onClick = onBack))
        Column(Modifier.fancy(R24).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("—", 14f, 800, c(0x831843))
            T("رصيد العميل: — ج.س • أُنشئت: —", 10f, 400, Muted)
            for (label in listOf("الحالة", "الأولوية", "تعيين موظف", "الوسوم")) Row {
                T(label, 12f, 700, c(0x9D174D), Modifier.weight(1f)); T("— ▾", 12f, 400, c(0x111827))
            }
        }
        Column(Modifier.fancy(R24).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("ملخّص الذكاء الاصطناعي", 12f, 800, c(0x831843))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Pill("🤖 ردّ آلي للعميل", 0xBE185D, 0xFCE7F3); Pill("🧠 لخّص", 0xBE185D, 0xFCE7F3) }
            T("لا يوجد ملخّص — اضغط لخّص لتوليد ملخّص ذكي للمحادثة.", 11f, 400, Muted)
        }
        if (ADMIN_PREVIEW) AdminSupportMessages() else
        T("لا توجد رسائل", 12f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 24.dp), align = TextAlign.Center)
        Column(Modifier.fancy(R24).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("ملاحظات داخلية (0)", 12f, 800, c(0x831843))
            Input("ملاحظة داخلية (لا يراها العميل)..."); Go("إضافة")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Pill("اقتراح ذكي", 0x6D28D9, 0xF5F3FF); Pill("قوالب (0)", 0xBE185D, 0xFCE7F3) }
        Input("اكتب رد الدعم الفني...", 3)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Go("رد + حلّها", Modifier.weight(1f)); Go("+ حلّها", Modifier.width(90.dp)) }
    }
}

@Composable
private fun Stats() {
    var days by remember { mutableStateOf(7) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        T("إحصائيات الدعم — آخر $days يوم", 14f, 800, c(0x831843), Modifier.weight(1f))
        for (d in listOf(7, 30, 90)) Pill("${d}ي", if (d == days) 0xFFFFFF else 0xBE185D, if (d == days) 0xEC4899 else 0xFCE7F3) { days = d }
    }
    for (row in listOf("إجمالي" to "أول رد", "حلّ" to "رضا")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (label in listOf(row.first, row.second)) Column(Modifier.weight(1f).background(Color.White, R12).border(1.dp, c(0xFCE7F3), R12).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("—", 20f, 900, c(0x831843)); T(label, 10f, 400, Muted)
        }
    }
    for (title in listOf("تذاكر يومية", "حسب الحالة", "حسب الفئة")) Column(Modifier.fancy(R24).padding(12.dp)) {
        T(title, 12f, 800, c(0x831843))
        Box(Modifier.fillMaxWidth().height(120.dp))
    }
}
