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

@Composable
private fun Card(title: String, sub: String? = null, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(Color.White, R24).border(2.dp, Color(0x8CC8C8C8), R24).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
) {
    T(title, 14f, 800, c(0x831843))
    if (sub != null) T(sub, 11f, 400, Muted)
    content()
}

@Composable
private fun Entry(label: String?, hint: String = "", lines: Int = 1) {
    var value by remember { mutableStateOf("") }
    if (label != null) T(label, 12f, 700, c(0x9D174D))
    BasicTextField(value, { value = it }, Modifier.fillMaxWidth(), singleLine = lines == 1, minLines = lines,
        textStyle = tstyle(14f, 400, c(0x111827), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { f ->
            Box(Modifier.border(1.dp, c(0xFBCFE8), R16).padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                f()
            }
        })
}

@Composable
private fun Toggle(on: String, off: String) {
    var checked by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { checked = !checked }.border(1.dp, c(0xFCE7F3), R16).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        T(if (checked) on else off, 12f, 700, c(0x831843), Modifier.weight(1f))
        Lucide(if (checked) "toggle-right" else "toggle-left", 28.dp, c(if (checked) 0x10B981 else 0xA1A1AA))
    }
}

@Composable
private fun Go(label: String) = Box(Modifier.fillMaxWidth().background(cssGrad(GDir.R, c(0xEC4899), c(0xE11D48)), R16).padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
    T(label, 14f, 700, Color.White)
}

/** SettingsTab of dashboard.tsx. UI only */
@Composable
fun AdminSettingsTab() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            T("إعدادات الموقع العامة", 16f, 900, c(0x831843))
            T("الإحالات، الكاش باك، الصيانة، الإعلانات", 11f, 400, Muted)
        }
        Card("🎁 نظام الإحالة") {
            Toggle("مُفعّل — مكافأة تنزل فوراً عند التسجيل", "موقوف — لا يحصل المُحيل على مكافأة")
            Entry("مكافأة تسجيل المُحال (USD)"); Entry("نسبة عمولة المشتريات (%)"); Entry("نص إشعار الإحالة", lines = 3)
        }
        Card("نسبة الكاش باك (%)") {
            Entry(null); Entry("الحد الأدنى للسحب المعتاد (USD)"); Entry("الحد الأدنى لسحب رصيد الإحالة (USD)")
        }
        Card("📞 رقم التحقق بالاتصال (CallVerify)", "الرقم الذي يتصل به المستخدم لإتمام التسجيل — يُعرض على شاشة التسجيل مباشرةً بعد الحفظ.") { Entry(null) }
        Card("سعر صرف الدولار", "السعر المعتمد لتحويل مبالغ الشحن والمحفظة إلى الجنيه السوداني.") { Entry("سعر الدولار بالجنيه السوداني") }
        Card("🛠️ وضع الصيانة") {
            Toggle("🔴 مُفعَّل — الموقع مغلق للزوار الآن", "🟢 موقوف — الموقع يعمل بشكل طبيعي")
            Entry("رسالة الصيانة المعروضة للزوار", "مثال: نحن نُحدِّث المنصة، نعود قريباً! 🚀", 2)
        }
        Card("شريط إعلاني (يظهر أعلى الصفحات — اتركه فارغاً للإخفاء)") { Entry(null, "مثال: 🎉 عرض حصري اليوم فقط!") }
        Card("💎 حدود VIP (إجمالي الإنفاق بالدولار)") { for (tier in listOf("برونزي", "فضي", "ذهبي", "ماسي")) Entry(tier) }
        Card("📲 شاشة تحميل التطبيق") {
            Toggle("🟢 مُفعَّل — تظهر عند كل دخول عبر المتصفح", "⚫ موقوف — لا تظهر شاشة التحميل")
            T("🔒 وضع الإجبار — لا يمكن التجاوز", 12f, 700, c(0x9D174D))
            Toggle("🔴 مُفعَّل — المستخدم لا يستطيع تخطّي الشاشة", "⚫ موقوف — يظهر زر «متابعة عبر المتصفح»")
            Entry("نص الوصف تحت زر التحميل", "مثال: حمّل التطبيق لسهولة الاستخدام، وستحصل على بعض المكافآت", 2)
        }
        Card("🔵 تسجيل الدخول بـ Google") {
            Toggle("🟢 مُفعَّل — زر Google يظهر في تسجيل الدخول وإنشاء حساب", "🔴 مُوقَف — زر Google مخفي تماماً ولا يظهر للمستخدمين")
        }
        Card("🔔 OneSignal — إشعارات APK (Median.co)") { Entry("App ID"); Entry("REST API Key") }
        Card("🔗 رابط التطبيق (للإشعارات)", "أدخل رابط التطبيق المنشور — يُستخدم في الإشعارات لفتح التطبيق مباشرةً بدلاً من المتصفح.") { Entry(null) }
        Card("🔬 تشخيص الإشعارات") { Go("🔍 فحص الإعدادات"); Go("🔔 إرسال إشعار تجريبي الآن") }
        Go("💾 حفظ كل الإعدادات")
    }
}

/** pages/admin/profits.tsx — cycle-ready state */
@Composable
fun AdminProfitsScreen(onNavigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("💰 أرباحي", 20f, 900, c(0x831843), Modifier.weight(1f))
            Box(Modifier.clickable { onNavigate("/admin") }.padding(6.dp)) { Lucide("arrow-left", 20.dp, c(0xEC4899)) }
        }
        Card("الدورة انتهت — جاهز لكشف الأرباح", "الدورة الجديدة تبدأ فور الضغط") { Go("📊 اكشف أرباحي") }
        if (ADMIN_PREVIEW) AdminProfitResult() else
        T("الدورة انتهت — اضغط «اكشف أرباحي» لعرض النتائج", 14f, 400, Muted, Modifier.fillMaxWidth().padding(vertical = 32.dp), align = TextAlign.Center)
    }
}
