package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val IN_RED = Color(0xFFDC2626)
private val IN_INK = Color(0xFF1F2937)
private val IN_MUTED = Color(0xFF6B7280)
private val IN_STAR = Color(0xFFF59E0B)

class SubReview(val id: Long, val userId: Int, val userName: String, val rating: Int, val text: String, val time: Long = System.currentTimeMillis())

/** Service descriptions (first line + "عرض المزيد") and customer ratings. SERVER: GET/POST /api/subs-market/:slug/reviews — local for now. */
object SubInfo {
    val reviews = mutableStateListOf<Pair<String, SubReview>>()
    private var seq = 1L

    fun of(slug: String): List<SubReview> = reviews.filter { it.first == slug }.map { it.second }.sortedByDescending { it.time }
    fun average(list: List<SubReview>): Double = if (list.isEmpty()) 0.0 else list.sumOf { it.rating }.toDouble() / list.size

    /** one review per customer per platform: a new one replaces the old one */
    fun add(slug: String, userId: Int, name: String, rating: Int, text: String) {
        reviews.removeAll { it.first == slug && it.second.userId == userId }
        reviews.add(slug to SubReview(seq++, userId, name, rating, text.trim()))
    }

    /** admin-editable later (SERVER); until then a generated text per platform */
    val custom = mutableStateMapOf<String, String>()

    private val TAGS = mapOf(
        "netflix" to "أفلام ومسلسلات ووثائقيات بلا حدود على شاشتك.",
        "spotify" to "ملايين الأغاني والبودكاست بدون إعلانات ومع تشغيل أوفلاين.",
        "youtube-premium" to "يوتيوب بدون إعلانات مع التشغيل في الخلفية والتحميل.",
        "chatgpt-plus" to "أقوى نماذج الذكاء الاصطناعي من OpenAI للكتابة والبرمجة والتحليل.",
        "claude" to "مساعد الذكاء الاصطناعي من Anthropic للكتابة والتحليل والبرمجة.",
        "shahid-vip" to "مسلسلات وأفلام عربية وعالمية مع بث مباشر بدون إعلانات.",
        "disney-plus" to "عالم ديزني وبيكسار ومارفل وستار وورز في مكان واحد.",
        "canva-pro" to "تصميم احترافي بقوالب وأدوات ذكاء اصطناعي بلا علامة مائية.",
        "nordvpn" to "حماية واتصال آمن وخصوصية كاملة على كل أجهزتك.",
        "playstation-plus" to "لعب أونلاين وألعاب شهرية ومكتبة ألعاب ضخمة.",
        "xbox-game-pass" to "مئات الألعاب على الجهاز والحاسوب بسعر اشتراك واحد.",
        "telegram-premium" to "مزايا تيليجرام المدفوعة: رفع أكبر وسرعة أعلى ومزايا حصرية."
    )

    fun describe(pl: SubPlatform): String {
        custom[pl.slug]?.let { if (it.isNotBlank()) return it }
        val tag = TAGS[pl.slug] ?: "اشتراك رسمي بأسعار المنصة المعتمدة وتفعيل سريع عبر الدعم الفني."
        val plans = pl.plans.take(8).joinToString("، ") { it.label } + if (pl.plans.size > 8) " وغيرها" else ""
        return "${pl.name}: $tag\n" +
            "مع أوفلين مول تحصل على اشتراك ${pl.name} الرسمي دون الحاجة لبطاقة ائتمانية أو حساب بنكي دولي، وتدفع من محفظتك بالجنيه السوداني.\n" +
            "الخطط المتاحة: $plans. الأسعار المعروضة مطابقة لصفحة المنصة الرسمية وقت إضافتها وقد تتغير بتغيّرها.\n" +
            "طريقة الاشتراك: اختر الخطة المناسبة ثم اضغط «اشتراك الآن»، فتُفتح محادثة مع الدعم الفني لاستلام بياناتك وتفعيل خطتك المختارة خطوة بخطوة.\n" +
            "الدعم: في حال حدوث أي مشكلة أثناء التفعيل أو خلال مدة الاشتراك يتابع معك فريق الدعم الفني حتى تُحل.\n" +
            "ملاحظة: قد تختلف بعض تفاصيل الخطط حسب بلد الحساب، وسيوضح لك الدعم ذلك قبل التأكيد."
    }
}

@Composable
fun SubAbout(pl: SubPlatform) {
    val lines = SubInfo.describe(pl).split("\n").filter { it.isNotBlank() }
    var more by remember(pl.slug) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).border(1.dp, Color(0xFFFECACA), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(4.dp, 18.dp).background(IN_RED, CircleShape))
            T("عن ${pl.name}", 15f, 800, IN_INK)
        }
        T(lines.first(), 13.5f, 600, IN_INK, lh = 1.6f)
        if (more) for (l in lines.drop(1)) T(l, 13f, 400, Color(0xFF4B5563), lh = 1.7f)
        if (lines.size > 1) T(if (more) "عرض أقل" else "عرض المزيد", 13f, 800, IN_RED, Modifier.clickable { more = !more }.padding(vertical = 4.dp))
    }
}

@Composable
private fun Stars(value: Int, size: Int, onPick: ((Int) -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..5) {
            val c = if (i <= value) IN_STAR else Color(0xFFD1D5DB)
            Lucide("star", size.dp, c, (if (onPick != null) Modifier.clickable { onPick(i) } else Modifier), fill = c)
        }
    }
}

@Composable
fun SubReviewsSection(slug: String, onNavigate: (String) -> Unit) {
    val list = SubInfo.of(slug)
    val avg = SubInfo.average(list)
    var all by remember(slug) { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp).border(1.dp, Color(0xFFFECACA), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(4.dp, 18.dp).background(IN_RED, CircleShape))
            T("تقييمات العملاء", 15f, 800, IN_INK, Modifier.weight(1f))
            Row(
                Modifier.pressable(0.95f) { if (Session.user == null) onNavigate("/login") else adding = true }
                    .border(1.2.dp, IN_RED, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) { Lucide("star", 13.dp, IN_RED); T("أضف تقييم", 12f, 800, IN_RED) }
        }
        if (list.isEmpty()) T("لا توجد تقييمات بعد، كن أول من يقيّم.", 12.5f, 500, IN_MUTED)
        else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T(String.format(Locale.US, "%.1f", avg), 22f, 900, IN_INK)
                Stars(Math.round(avg).toInt(), 15)
                T("(${list.size} تقييم)", 12f, 600, IN_MUTED)
            }
            for (r in if (all) list else list.take(1)) ReviewRow(r)
            if (list.size > 1) T(if (all) "عرض أقل" else "عرض المزيد (${list.size - 1})", 13f, 800, IN_RED, Modifier.clickable { all = !all }.padding(vertical = 4.dp))
        }
    }
    if (adding) AddReviewDialog(slug) { adding = false }
}

@Composable
private fun ReviewRow(r: SubReview) {
    Column(Modifier.fillMaxWidth().background(Color(0xFFFEF7F7), RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(28.dp).background(Color(0xFFFEE2E2), CircleShape), contentAlignment = Alignment.Center) { T(r.userName.take(1).uppercase(), 12f, 800, IN_RED) }
            Column(Modifier.weight(1f)) {
                T(r.userName, 13f, 700, IN_INK, maxLines = 1)
                T(SimpleDateFormat("d/M/yyyy", Locale.US).format(Date(r.time)), 10f, 500, IN_MUTED)
            }
            Stars(r.rating, 12)
        }
        if (r.text.isNotEmpty()) T(r.text, 13f, 400, Color(0xFF374151), lh = 1.6f)
    }
}

@Composable
private fun AddReviewDialog(slug: String, onClose: () -> Unit) {
    var stars by remember { mutableStateOf(5) }
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            T("قيّم الخدمة", 17f, 900, IN_INK)
            Stars(stars, 32) { stars = it }
            BasicTextField(
                text, { if (it.length <= 300) text = it }, Modifier.fillMaxWidth().heightIn(min = 90.dp).background(Color(0xFFF3F4F6), RoundedCornerShape(16.dp)).padding(14.dp),
                textStyle = tstyle(14f, 400, IN_INK, 1.5f, TextAlign.Start, 0f, false, null, null), cursorBrush = SolidColor(IN_RED),
                decorationBox = { f -> Box { if (text.isEmpty()) T("اكتب رأيك (اختياري)…", 14f, 400, Color(0xFF9CA3AF)); f() } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                T("إلغاء", 14f, 700, IN_MUTED, Modifier.weight(1f).clickable { onClose() }.background(Color(0xFFF3F4F6), CircleShape).padding(vertical = 12.dp), align = TextAlign.Center)
                T("إرسال", 14f, 800, Color.White, Modifier.weight(1f).clickable {
                    SubInfo.add(slug, FFMarket.meId, FFMarket.meName, stars, text); onClose()
                }.background(IN_RED, CircleShape).padding(vertical = 12.dp), align = TextAlign.Center)
            }
        }
    }
}
