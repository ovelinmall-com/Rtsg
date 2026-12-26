package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val CATEGORIES = listOf(
    "general" to "استفسار عام",
    "order" to "طلب أو متابعة",
    "wallet" to "محفظة / إيداع / سحب",
    "technical" to "مشكلة تقنية",
    "complaint" to "شكوى",
    "other" to "أخرى"
)

/** pages/support-new.tsx — الواجهة فقط (onCreate يتوصل بالسيرفر لاحقاً) */
@Composable
fun SupportNewScreen(
    onNavigate: (String) -> Unit,
    pending: Boolean = false,
    serverError: String? = null,
    onCreate: (subject: String, category: String, message: String) -> Unit = { _, _, _ -> }
) {
    var subject by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("general") }
    var message by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        error = null
        if (subject.trim().length < 3) { error = "الموضوع قصير جداً"; return }
        if (message.trim().length < 2) { error = "اكتب رسالة على الأقل"; return }
        onCreate(subject.trim(), category, message.trim())
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            SupportHero {
                Row(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 32.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BackSquare { onNavigate("/support") }
                    Column {
                        T("تذكرة دعم جديدة", 12f, 400, Color.White.copy(alpha = 0.8f), lh = 1.3333f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Lucide("life-buoy", 20.dp, Color.White)
                            T("راسل فريق OVELIN MALL", 20f, 800, Color.White, lh = 1.4f)
                        }
                    }
                }
            }
            Column(
                Modifier.pullUp(16).fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.fillMaxWidth().supportCard().padding(18.dp)) {
                    FieldLabel("الموضوع")
                    SupportField(subject, { subject = it.take(200) }, "مثال: استفسار عن حالة الطلب #123", Tw.pink100)

                    FieldLabel("القسم", top = 12)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in CATEGORIES.chunked(2)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for ((id, label) in row) CategoryButton(label, category == id, Modifier.weight(1f)) { category = id }
                            }
                        }
                    }

                    FieldLabel("الرسالة", top = 12)
                    SupportField(message, { message = it.take(4000) }, "اشرح المشكلة أو الاستفسار بالتفصيل...", Tw.pink100, minLines = 6)
                    T("${message.length}/4000", 10f, 400, Color(0xFF8A5C73), Modifier.fillMaxWidth().padding(top = 4.dp), align = TextAlign.Right)

                    (error ?: serverError)?.let {
                        T(
                            it, 12f, 700, Tw.pink600,
                            Modifier.fillMaxWidth().padding(top = 8.dp).background(Color.White, RoundedCornerShape(20.dp)).padding(8.dp)
                        )
                    }

                    val s = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.padding(top = 12.dp).fillMaxWidth().pressable(0.99f) { if (!pending) submit() }
                            .alpha(if (pending) 0.6f else 1f)
                            .background(cssGrad(GDir.R, Tw.pink500, Tw.rose600), s)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Lucide("send", 16.dp, Color.White)
                        T(if (pending) "جارٍ الإرسال..." else "إرسال التذكرة", 16f, 800, Color.White)
                    }
                }

                val tip = RoundedCornerShape(24.dp)
                Row(
                    Modifier.fillMaxWidth().background(Color.White, tip).border(1.dp, Tw.pink100, tip).padding(17.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Lucide("sparkles", 16.dp, Tw.pink500, Modifier.padding(top = 2.dp))
                    T(
                        "ضع رقم الطلب أو رقم المعاملة في رسالتك لتسريع الرد. سنتواصل معك خلال دقائق وستصلك إشعارات بكل رد.",
                        12f, 400, Tw.pink900, Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FooterBlock()
        }
        BottomNav("/support", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun FieldLabel(text: String, top: Int = 0) {
    T(text, 12f, 700, Tw.pink900, Modifier.padding(top = top.dp, bottom = 6.dp))
}

@Composable
private fun CategoryButton(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val s = RoundedCornerShape(16.dp)
    val m = if (active)
        Modifier.cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 16f).background(Tw.pink600, s).border(1.dp, Tw.pink600, s)
    else Modifier.background(Color.White, s).border(1.dp, Tw.pink100, s)
    Box(
        modifier.pressable(1f, onClick).then(m).padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { T(label, 11f, 700, if (active) Color.White else Tw.pink800, align = TextAlign.Center) }
}
