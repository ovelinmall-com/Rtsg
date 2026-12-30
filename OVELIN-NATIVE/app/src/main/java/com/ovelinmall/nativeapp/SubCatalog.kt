package com.ovelinmall.nativeapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Plans of every subscription platform in the app, taken from each platform's official pricing page
 * (card-payment plans, USD, checked 2026-12-30). The selling price is editable per plan from the admin panel.
 * SERVER: GET /api/subs-market/plans, PUT /api/admin/subs-market/plans (prices are kept locally until then).
 */
class SubPlan(val id: String, val name: String, val months: Int, officialPrice: Double, val icon: String, val note: String = "", val best: Boolean = false) {
    /** the price charged to the customer (starts at the official price; the admin edits it) */
    var price by mutableStateOf(officialPrice)
    val official = officialPrice
}

class SubPlatform(val slug: String, val name: String, val image: String?, val officialUrl: String, val plans: List<SubPlan>)

object SubCatalog {
    val platforms: List<SubPlatform> = listOf(
        SubPlatform("netflix", "Netflix", "subs/netflix.jpg", "https://www.netflix.com/signup", listOf(
            SubPlan("ads", "Standard مع إعلانات", 1, 8.99, "zap", "1080p • شاشتان"),
            SubPlan("std", "Standard", 1, 19.99, "star", "بدون إعلانات • 1080p", best = true),
            SubPlan("prem", "Premium", 1, 26.99, "crown", "4K • 4 شاشات"))),
        SubPlatform("shahid-vip", "Shahid VIP", "subs/shahid.jpg", "https://shahid.mbc.net/subscribe", listOf(
            SubPlan("vip", "VIP شهري", 1, 10.99, "crown", "بدون إعلانات • 3 شاشات", best = true))),
        SubPlatform("spotify", "Spotify", "subs/spotify.jpg", "https://www.spotify.com/premium/", listOf(
            SubPlan("student", "Student", 1, 6.99, "award", "للطلاب"),
            SubPlan("ind", "Individual", 1, 12.99, "user", "حساب واحد", best = true),
            SubPlan("duo", "Duo", 1, 18.99, "users", "حسابان"),
            SubPlan("fam", "Family", 1, 21.99, "users", "حتى 6 حسابات"))),
        SubPlatform("youtube-premium", "YouTube Premium", "subs/youtube.jpg", "https://www.youtube.com/premium", listOf(
            SubPlan("lite", "Premium Lite", 1, 8.99, "zap", "أغلب الفيديوهات بلا إعلانات"),
            SubPlan("stu", "Student", 1, 8.99, "award", "للطلاب"),
            SubPlan("ind", "Individual", 1, 15.99, "user", "مع YouTube Music", best = true),
            SubPlan("fam", "Family", 1, 26.99, "users", "حتى 5 أفراد"),
            SubPlan("year", "Individual سنوي", 12, 159.99, "calendar", "دفع مقدّم 12 شهراً"))),
        SubPlatform("chatgpt-plus", "ChatGPT", "subs/chatgpt.jpg", "https://chatgpt.com/pricing", listOf(
            SubPlan("go", "Go", 1, 8.0, "zap", "للاستخدام الخفيف"),
            SubPlan("plus", "Plus", 1, 20.0, "sparkles", "النماذج المتقدمة", best = true),
            SubPlan("pro100", "Pro 100", 1, 100.0, "crown", "حدود أعلى 5x"),
            SubPlan("pro200", "Pro 200", 1, 200.0, "crown", "حدود أعلى 20x"))),
        SubPlatform("disney-plus", "Disney+", "subs/disney.jpg", "https://www.disneyplus.com/", listOf(
            SubPlan("ads", "Disney+ مع إعلانات", 1, 12.49, "zap", ""),
            SubPlan("prem", "Disney+ Premium", 1, 21.49, "crown", "بدون إعلانات", best = true),
            SubPlan("year", "Premium سنوي", 12, 214.99, "calendar", "12 شهراً"),
            SubPlan("hulu", "Disney+ و Hulu", 1, 12.99, "star", "باقة مدمجة"))),
        SubPlatform("apple-music", "Apple Music", null, "https://www.apple.com/apple-music/", listOf(
            SubPlan("stu", "Student", 1, 6.99, "award", "للطلاب"),
            SubPlan("ind", "Individual", 1, 11.99, "user", "حساب واحد", best = true),
            SubPlan("fam", "Family", 1, 19.99, "users", "حتى 6 أفراد"))),
        SubPlatform("telegram-premium", "Telegram Premium", "subs/telegram.jpg", "https://telegram.org/faq_premium", listOf(
            SubPlan("m1", "Premium شهري", 1, 4.99, "sparkles", "ملفات 4GB • بلا إعلانات", best = true))),
        SubPlatform("canva-pro", "Canva Pro", "subs/canva.jpg", "https://www.canva.com/pricing/", listOf(
            SubPlan("pro", "Pro سنوي", 12, 180.0, "crown", "قوالب وذكاء اصطناعي", best = true),
            SubPlan("biz", "Business سنوي", 12, 250.0, "star", "للفرق والأعمال"))),
        SubPlatform("amazon-prime", "Amazon Prime", "subs/amazon.jpg", "https://www.amazon.com/prime", listOf(
            SubPlan("access", "Prime Access", 1, 6.99, "award", "شهري مخفّض"),
            SubPlan("stu", "Prime Student", 1, 7.49, "award", "للطلاب"),
            SubPlan("m", "Prime شهري", 1, 14.99, "user", "", best = true),
            SubPlan("y", "Prime سنوي", 12, 139.0, "calendar", "12 شهراً"))),
        SubPlatform("microsoft-365", "Microsoft 365", "subs/microsoft.jpg", "https://www.microsoft.com/microsoft-365/buy/compare-all-microsoft-365-products", listOf(
            SubPlan("pm", "Personal شهري", 1, 9.99, "user", "مستخدم واحد • 1TB"),
            SubPlan("py", "Personal سنوي", 12, 99.99, "calendar", "12 شهراً", best = true),
            SubPlan("fm", "Family شهري", 1, 12.99, "users", "حتى 6 أشخاص"),
            SubPlan("fy", "Family سنوي", 12, 129.99, "calendar", "12 شهراً"),
            SubPlan("pre", "Premium شهري", 1, 19.99, "crown", "Copilot أعلى"))),
        SubPlatform("anghami", "Anghami", "subs/anghami.jpg", "https://www.anghami.com/plus", listOf(
            SubPlan("plus", "Plus شهري", 1, 4.99, "star", "بلا إعلانات • أوفلاين", best = true),
            SubPlan("fam", "Plus Family", 1, 7.49, "users", "عائلي"),
            SubPlan("gold", "Gold", 1, 9.99, "crown", "ميزات إضافية"),
            SubPlan("year", "Plus سنوي", 12, 49.9, "calendar", "12 شهراً"))),
        SubPlatform("osn-plus", "OSN+", "subs/osn.jpg", "https://osnplus.com/", listOf(
            SubPlan("std", "Standard شهري", 1, 13.34, "star", "أسعار تقريبية (AED 48.99)"),
            SubPlan("prem", "Premium شهري", 1, 17.70, "crown", "4K • Dolby Atmos (AED 64.99)", best = true),
            SubPlan("ystd", "Standard سنوي", 12, 133.4, "calendar", "شهران مجاناً"),
            SubPlan("yprem", "Premium سنوي", 12, 177.0, "calendar", "شهران مجاناً")))
    )

    fun get(slug: String): SubPlatform? = platforms.firstOrNull { it.slug == slug }
    fun name(slug: String): String? = get(slug)?.name
}
