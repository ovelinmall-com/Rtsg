package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val Pink = Color(0xFFDB2777)
private val Deep = Color(0xFF831843)
private val Gray = Color(0xFF71717A)
private val Grad = cssGrad(GDir.R, Color(0xFFEC4899), Color(0xFFE11D48))
private val Panel = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))

@Composable
private fun Tool(title: String, sub: String, onNavigate: (String) -> Unit, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp)) {
            PageHeader(title, sub, onBack)
            Column(Modifier.padding(20.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun Section(icon: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Panel.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Lucide(icon, 16.dp, Pink); T(title, 14f, 700, Deep) }
        content()
    }
}

@Composable
private fun Input(hint: String, modifier: Modifier = Modifier.fillMaxWidth(), secret: Boolean = false, eye: Boolean = false) {
    var v by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    BasicTextField(v, { v = it }, modifier, singleLine = true,
        visualTransformation = if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { inner ->
            Row(Modifier.background(Color(0x66FFFFFF), RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp)).padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (v.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF))
                    inner()
                }
                if (eye) Box(Modifier.clickable { show = !show }) { Lucide(if (show) "eye-off" else "eye", 16.dp, Color(0xFFF472B6)) }
            }
        })
}

@Composable
private fun Btn(text: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    T(text, 14f, 700, Color.White, modifier.clip(RoundedCornerShape(16.dp)).background(Grad).clickable(onClick = onClick).padding(16.dp, 10.dp), align = TextAlign.Center)
}

@Composable
private fun None(text: String) = T(text, 12f, 400, Gray, Modifier.fillMaxWidth().padding(vertical = 16.dp), align = TextAlign.Center)

@Composable
private fun Tabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Panel.padding(6.dp), Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { i, label ->
            T(label, 12f, 700, if (i == selected) Color.White else Pink,
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).then(if (i == selected) Modifier.background(Grad) else Modifier).clickable { onSelect(i) }.padding(vertical = 8.dp), align = TextAlign.Center)
        }
    }
}

/** pages/security.tsx, empty */
@Composable
fun SecurityScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Tool("الأمان", "حماية حسابك", onNavigate, onBack) {
    val login = { onNavigate("/login") }
    Section("lock", "تغيير كلمة المرور") {
        Input("كلمة المرور الحالية", secret = true, eye = true); Input("كلمة المرور الجديدة", secret = true, eye = true); Input("تأكيد كلمة المرور الجديدة", secret = true)
        Btn("حفظ كلمة المرور", onClick = login)
    }
    Section("key-round", "رقم PIN للسحب") {
        T("يطلب منك تأكيد PIN عند كل سحب", 11f, 400, Gray)
        Input("أدخل 4-6 أرقام", secret = true); Btn("حفظ", onClick = login)
    }
    Section("alert-triangle", "حدود الإنفاق") {
        T("يومياً ($)", 12f, 600, Deep); Input("بدون")
        T("شهرياً ($)", 12f, 600, Deep); Input("بدون")
        Btn("حفظ الحدود", onClick = login)
    }
    Section("bell", "الإشعارات") {
        for (label in listOf("تحديثات الطلبات", "العروض والترويجات", "حركة المحفظة")) Row(verticalAlignment = Alignment.CenterVertically) {
            var on by remember { mutableStateOf(true) }
            T(label, 13f, 400, Deep, Modifier.weight(1f))
            Box(Modifier.width(40.dp).height(22.dp).clip(RoundedCornerShape(11.dp)).background(if (on) Pink else Color(0xFFD1D5DB)).clickable { on = !on }.padding(2.dp),
                contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.size(18.dp).background(Color.White, RoundedCornerShape(9.dp))) }
        }
    }
    Section("smartphone", "الجلسات النشطة") {}
    Section("activity", "سجل الدخول") { None("لا يوجد سجل") }
}

/** pages/referrals.tsx, empty */
@Composable
fun ReferralsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Tool("نظام الإحالات", "ادعُ أصدقاءك واربح", onNavigate, onBack) {
    var withdraw by remember { mutableStateOf(false) }
    Section("gift", "كود الإحالة الخاص بك") {
        T("—", 24f, 900, Pink)
        T("رابط الدعوة", 11f, 400, Gray)
        Btn("نسخ رابط الدعوة") { onNavigate("/login") }
    }
    Section("bar-chart-3", "أرباحي") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (label in listOf("هذا الشهر", "الشهر الماضي", "إجمالي")) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                T(label, 10f, 400, Gray); T("0 ج.س", 13f, 800, Deep)
            }
        }
        Btn(if (withdraw) "إخفاء نموذج السحب" else "سحب الأرباح إلى محفظتي") { withdraw = !withdraw }
        if (withdraw) {
            T("أرباح الإحالة تُضاف فوراً إلى رصيد محفظتك ويمكنك سحبها أو استخدامها لشراء أي خدمة.", 12f, 400, Gray)
            Btn("افتح المحفظة لتقديم طلب سحب") { onNavigate("/wallet") }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((label, v) in listOf("إجمالي الإحالات" to "0", "إجمالي الأرباح" to "0 ج.س"))
            Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(24.dp)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { T(v, 20f, 900, Pink); T(label, 11f, 400, Gray) }
    }
    Section("history", "آخر العمولات") { None("لم تربح أي عمولة بعد. شارك رابطك لتبدأ الربح فوراً!") }
    Section("users", "أصدقائي") { None("لم يسجل أي صديق بعد. شارك رابطك الآن!") }
    Section("trophy", "أفضل المُحيلين") { None("كن أول من يدخل قائمة الشرف") }
}

/** pages/transfers.tsx, empty */
@Composable
fun TransfersScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Tool("التحويلات والهدايا", "أرسل لأصدقائك", onNavigate, onBack) {
    var tab by remember { mutableStateOf(0) }
    val login = { onNavigate("/login") }
    Tabs(listOf("تحويل", "السجل", "بطاقة هدية"), tab) { tab = it }
    when (tab) {
        0 -> Section("send", "تحويل لمستخدم") {
            T("اسم المستخدم المستلم", 12f, 600, Deep); Input("username")
            T("المبلغ (ج.س)", 12f, 600, Deep); Input("10.00")
            T("رسالة (اختياري)", 12f, 600, Deep); Input("هدية لك ❤️")
            Btn("إرسال", onClick = login)
        }
        1 -> Section("history", "سجل التحويلات") { None("لا توجد تحويلات بعد") }
        else -> {
            Section("sparkles", "استرد كود هدية") { Input("OVELIN-XXXX-XXXX"); Btn("استرد", onClick = login) }
            Section("gift", "أنشئ بطاقة هدية") { Input("المبلغ ($)"); Input("رسالة لطيفة (اختياري)"); Btn("إنشاء البطاقة", onClick = login) }
            Section("gift", "بطاقاتي") { None("لم تنشئ أي بطاقة بعد") }
        }
    }
}

/** pages/gift-cards.tsx, empty */
@Composable
fun GiftCardsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) = Tool("بطاقات الهدايا", "أرسل و استرد رصيداً", onNavigate, onBack) {
    var tab by remember { mutableStateOf(0) }
    var amount by remember { mutableStateOf("") }
    val login = { onNavigate("/login") }
    Column(Modifier.fillMaxWidth().background(Grad, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("OVELIN MALL", 18f, 900, Color.White)
        T("اشترِ رصيد هدية لصديق أو استخدم كود هدية أُرسل إليك", 12f, 400, Color.White)
    }
    Tabs(listOf("إرسال هدية", "استرداد كود"), tab) { tab = it }
    if (tab == 0) Section("gift", "إنشاء بطاقة هدية") {
        T("المبلغ (ج.س)", 12f, 600, Deep)
        BasicTextField(amount, { amount = it }, Modifier.fillMaxWidth().border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(16.dp)).padding(16.dp, 12.dp), singleLine = true,
            textStyle = tstyle(14f, 400, Color(0xFF1F2937), 1.4f, TextAlign.Start, 0f, false, null, null))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (a in listOf(5000, 10000, 25000, 50000, 100000)) Btn("$a", Modifier.weight(1f)) { amount = a.toString() } }
        T("رسالة (اختياري)", 12f, 600, Deep); Input("هدية حلوة منك")
        Btn("+ إنشاء البطاقة", onClick = login)
        T("سيُخصم المبلغ من رصيدك. يمكن للمستلم استرداد الكود من نفس الصفحة.", 11f, 400, Gray)
    } else Section("sparkles", "استرداد كود هدية") {
        T("الكود", 12f, 600, Deep); Input("OVL-XXXXXXXX"); Btn("استرداد", onClick = login)
    }
    Section("gift", "بطاقاتي") { None("لا توجد بطاقات بعد") }
}
