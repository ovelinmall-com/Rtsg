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
    /** display name: the voucher plans ("$5") show their face value in ج.س */
    val label: String get() = if (name.startsWith("$")) Sdg.withUnit(official) else name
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
            SubPlan("vip", "VIP شهري", 1, 13.9, "crown", "بدون إعلانات", best = true),
            SubPlan("big", "VIP BigTime شهري", 1, 17.11, "star", "ميزات إضافية"))),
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
            SubPlan("year", "Individual سنوي", 12, 159.99, "calendar", "دفع مقدّم 12 شهراً"),
            SubPlan("music", "Music Premium", 1, 11.99, "headphones", "YouTube Music فقط"))),
        SubPlatform("chatgpt-plus", "ChatGPT", "subs/chatgpt.jpg", "https://chatgpt.com/pricing", listOf(
            SubPlan("go", "Go", 1, 8.0, "zap", "للاستخدام الخفيف"),
            SubPlan("plus", "Plus", 1, 20.0, "sparkles", "النماذج المتقدمة", best = true),
            SubPlan("pro100", "Pro 100", 1, 100.0, "crown", "حدود أعلى 5x"),
            SubPlan("pro200", "Pro 200", 1, 200.0, "crown", "حدود أعلى 20x"),
            SubPlan("pro500", "Pro 500", 1, 500.0, "gem", "أعلى حدود استخدام"))),
        SubPlatform("disney-plus", "Disney+", "subs/disney.jpg", "https://www.disneyplus.com/", listOf(
            SubPlan("ads", "Disney+ مع إعلانات", 1, 12.49, "zap", ""),
            SubPlan("prem", "Disney+ Premium", 1, 21.49, "crown", "بدون إعلانات", best = true),
            SubPlan("year", "Premium سنوي", 12, 214.99, "calendar", "12 شهراً"),
            SubPlan("hulu", "Disney+ و Hulu", 1, 12.99, "star", "باقة مدمجة"),
            SubPlan("hulup", "Disney+ و Hulu Premium", 1, 21.99, "crown", "بدون إعلانات"),
            SubPlan("hbo", "Disney+ Hulu HBO Max", 1, 21.99, "star", "مع إعلانات"),
            SubPlan("hbop", "Disney+ Hulu HBO Max بلا إعلانات", 1, 34.99, "crown", "بدون إعلانات"),
            SubPlan("espn", "Disney+ Hulu ESPN Select", 1, 21.99, "play", "باقة رياضية"))),
        SubPlatform("apple-music", "Apple Music", null, "https://www.apple.com/apple-music/", listOf(
            SubPlan("stu", "Student", 1, 6.99, "award", "للطلاب"),
            SubPlan("ind", "Individual", 1, 11.99, "user", "حساب واحد", best = true),
            SubPlan("fam", "Family", 1, 19.99, "users", "حتى 6 أفراد"))),
        SubPlatform("telegram-premium", "Telegram Premium", "subs/telegram.jpg", "https://telegram.org/faq_premium", listOf(
            SubPlan("m1", "Premium شهري", 1, 4.99, "sparkles", "ملفات 4GB • بلا إعلانات", best = true),
            SubPlan("y1", "Premium سنوي", 12, 35.99, "calendar", "12 شهراً"))),
        SubPlatform("canva-pro", "Canva Pro", "subs/canva.jpg", "https://www.canva.com/pricing/", listOf(
            SubPlan("prom", "Pro", 1, 18.0, "crown", "لشخص واحد", best = true),
            SubPlan("bizm", "Business", 1, 25.0, "star", "لكل شخص"))),
        SubPlatform("amazon-prime", "Amazon Prime", "subs/amazon.jpg", "https://www.amazon.com/prime", listOf(
            SubPlan("access", "Prime Access", 1, 6.99, "award", "شهري مخفّض"),
            SubPlan("stu", "Prime للشباب والطلاب", 1, 7.49, "award", "18-24 سنة أو طلاب"),
            SubPlan("stuy", "Prime للشباب سنوي", 12, 69.0, "calendar", "12 شهراً"),
            SubPlan("pv", "Prime Video فقط", 1, 8.99, "play", "بدون خدمات الشحن"),
            SubPlan("pvu", "Prime Video Ultra", 1, 4.99, "star", "إضافة بدون إعلانات • 4K"),
            SubPlan("m", "Prime شهري", 1, 14.99, "user", "", best = true),
            SubPlan("y", "Prime سنوي", 12, 139.0, "calendar", "12 شهراً"))),
        SubPlatform("microsoft-365", "Microsoft 365", "subs/microsoft.jpg", "https://www.microsoft.com/microsoft-365/buy/compare-all-microsoft-365-products", listOf(
            SubPlan("bas", "Basic شهري", 1, 1.99, "zap", "5GB • تطبيقات الويب والهاتف"),
            SubPlan("pm", "Personal شهري", 1, 9.99, "user", "مستخدم واحد • 1TB"),
            SubPlan("py", "Personal سنوي", 12, 99.99, "calendar", "12 شهراً", best = true),
            SubPlan("fm", "Family شهري", 1, 12.99, "users", "حتى 6 أشخاص"),
            SubPlan("fy", "Family سنوي", 12, 129.99, "calendar", "12 شهراً"),
            SubPlan("pre", "Premium شهري", 1, 19.99, "crown", "Copilot أعلى"),
            SubPlan("prey", "Premium سنوي", 12, 199.99, "calendar", "12 شهراً"))),
        SubPlatform("anghami", "Anghami", "subs/anghami.jpg", "https://www.anghami.com/plus", listOf(
            SubPlan("plus", "Plus شهري", 1, 4.99, "star", "بلا إعلانات • أوفلاين", best = true),
            SubPlan("year", "Plus سنوي", 12, 49.9, "calendar", "12 شهراً"),
            SubPlan("fam", "Plus Family", 1, 7.49, "users", "حتى 6 حسابات"),
            SubPlan("gold", "Gold", 1, 7.99, "crown", "عرض محدود"),
            SubPlan("goldy", "Gold سنوي", 12, 87.99, "calendar", "12 شهراً"),
            SubPlan("goldf", "Gold Family", 1, 10.99, "users", "عرض محدود"))),
        SubPlatform("osn-plus", "OSN+", "subs/osn.jpg", "https://osnplus.com/", listOf(
            SubPlan("std", "Standard شهري", 1, 13.34, "star", "أسعار تقريبية (AED 48.99)"),
            SubPlan("prem", "Premium شهري", 1, 17.70, "crown", "4K • Dolby Atmos (AED 64.99)", best = true),
            SubPlan("ystd", "Standard سنوي", 12, 133.4, "calendar", "شهران مجاناً"),
            SubPlan("yprem", "Premium سنوي", 12, 177.0, "calendar", "شهران مجاناً"))),
        SubPlatform("playstation-plus", "PlayStation Plus", null, "https://www.playstation.com/ps-plus/", listOf(
            SubPlan("ess", "Essential شهري", 1, 10.99, "zap", "لعب أونلاين + ألعاب شهرية"),
            SubPlan("ext", "Extra شهري", 1, 16.99, "star", "مكتبة ألعاب كبيرة", best = true),
            SubPlan("pre", "Premium شهري", 1, 19.99, "crown", "ألعاب كلاسيكية + بث سحابي"),
            SubPlan("ess3", "Essential 3 أشهر", 3, 27.99, "calendar", "3 أشهر"),
            SubPlan("ext3", "Extra 3 أشهر", 3, 43.99, "calendar", "3 أشهر"),
            SubPlan("pre3", "Premium 3 أشهر", 3, 54.99, "calendar", "3 أشهر"),
            SubPlan("ess12", "Essential 12 شهراً", 12, 79.99, "calendar", "12 شهراً"),
            SubPlan("ext12", "Extra 12 شهراً", 12, 134.99, "calendar", "12 شهراً"),
            SubPlan("pre12", "Premium 12 شهراً", 12, 159.99, "calendar", "12 شهراً"))),
        SubPlatform("xbox-game-pass", "Xbox Game Pass", "subs/xbox.jpg", "https://www.xbox.com/xbox-game-pass", listOf(
            SubPlan("ess", "Essential", 1, 9.99, "zap", "لعب أونلاين + ألعاب"),
            SubPlan("pre", "Premium", 1, 14.99, "star", "مكتبة أكبر", best = true),
            SubPlan("pc", "PC Game Pass", 1, 13.99, "play", "ألعاب الكمبيوتر"),
            SubPlan("ult", "Ultimate", 1, 22.99, "crown", "ألعاب من أول يوم + سحابي"),
            SubPlan("ess3", "Essential 3 أشهر", 3, 24.99, "calendar", "3 أشهر"))),
        SubPlatform("discord-nitro", "Discord Nitro", "subs/discord.jpg", "https://discord.com/nitro", listOf(
            SubPlan("basic", "Nitro Basic شهري", 1, 2.99, "zap", "إيموجي ورفع ملفات أكبر"),
            SubPlan("nitro", "Nitro شهري", 1, 9.99, "sparkles", "كل المزايا + بث HD", best = true),
            SubPlan("basicy", "Nitro Basic سنوي", 12, 29.99, "calendar", "12 شهراً"),
            SubPlan("nitroy", "Nitro سنوي", 12, 99.99, "calendar", "12 شهراً"))),
        SubPlatform("duolingo", "Duolingo", "subs/duolingo.jpg", "https://www.duolingo.com/super", listOf(
            SubPlan("sm", "Super شهري", 1, 13.99, "zap", "بدون إعلانات"),
            SubPlan("sy", "Super سنوي", 12, 95.99, "calendar", "12 شهراً", best = true),
            SubPlan("fam", "Super Family سنوي", 12, 119.99, "users", "حتى 6 أشخاص"),
            SubPlan("maxm", "Max شهري", 1, 29.99, "crown", "ميزات الذكاء الاصطناعي"),
            SubPlan("max", "Max سنوي", 12, 167.99, "crown", "ميزات الذكاء الاصطناعي"),
            SubPlan("maxf", "Max Family سنوي", 12, 239.99, "users", "حتى 6 أشخاص"))),
        SubPlatform("crunchyroll", "Crunchyroll", "subs/crunchyroll.jpg", "https://www.crunchyroll.com/welcome", listOf(
            SubPlan("fan", "Fan", 1, 9.99, "zap", "أنمي بلا إعلانات"),
            SubPlan("fany", "Fan سنوي", 12, 99.99, "calendar", "12 شهراً"),
            SubPlan("mega", "Mega Fan", 1, 13.99, "star", "أوفلاين • 4 شاشات", best = true),
            SubPlan("megay", "Mega Fan سنوي", 12, 139.99, "calendar", "12 شهراً"),
            SubPlan("ult", "Ultimate Fan", 1, 17.99, "crown", "6 شاشات + مزايا"),
            SubPlan("ulty", "Ultimate Fan سنوي", 12, 179.99, "calendar", "12 شهراً"))),
        SubPlatform("apple-tv", "Apple TV", "subs/appletv.jpg", "https://tv.apple.com/", listOf(
            SubPlan("m", "Apple TV شهري", 1, 14.99, "star", "بدون إعلانات • 4K", best = true))),
        SubPlatform("google-ai", "Gemini (Google AI)", "subs/gemini.jpg", "https://gemini.google/subscriptions/", listOf(
            SubPlan("plus", "AI Plus", 1, 4.99, "zap", "وصول أكبر لـ Gemini • 200GB"),
            SubPlan("pro", "AI Pro", 1, 19.99, "star", "5TB • YouTube Premium Lite", best = true),
            SubPlan("proy", "AI Pro سنوي", 12, 199.99, "calendar", "12 شهراً"),
            SubPlan("u100", "AI Ultra 5x", 1, 99.99, "sparkles", "5 أضعاف حدود Pro"),
            SubPlan("u200", "AI Ultra 20x", 1, 199.99, "crown", "20 ضعف حدود Pro"))),
        SubPlatform("starzplay", "STARZPLAY", "subs/starz.jpg", "https://starzplay.com/", listOf(
            SubPlan("m", "STARZPLAY شهري", 1, 8.17, "play", "سعر الإمارات", best = true),
            SubPlan("m2", "STARZPLAY شهري (أعلى)", 1, 10.89, "play", "سعر الإمارات"),
            SubPlan("plus", "STARZPLAY PLUS", 1, 9.53, "star", "سعر الإمارات"),
            SubPlan("max", "STARZPLAY MAX", 1, 13.61, "crown", "سعر الإمارات"),
            SubPlan("sp", "STARZPLAY Sports", 1, 12.25, "play", "سعر الإمارات"),
            SubPlan("sp2", "STARZPLAY Sports (أعلى)", 1, 13.61, "play", "سعر الإمارات"),
            SubPlan("ad", "AD Sports", 1, 4.08, "play", "سعر الإمارات"),
            SubPlan("cri", "Cricket", 1, 11.98, "play", "سعر الإمارات"))),
        SubPlatform("claude", "Claude", "subs/claude.jpg", "https://claude.com/pricing", listOf(
            SubPlan("pro", "Pro شهري", 1, 20.0, "zap", "استخدام أكثر من المجاني"),
            SubPlan("proy", "Pro سنوي", 12, 200.0, "calendar", "12 شهراً • أوفر"),
            SubPlan("max5", "Max", 1, 100.0, "sparkles", "استخدام أعلى من Pro", best = true),
            SubPlan("max20", "Ultra", 1, 200.0, "crown", "أعلى استخدام"))),
        SubPlatform("adobe-cc", "Adobe Creative Cloud", "subs/adobe.jpg", "https://www.adobe.com/creativecloud/plans.html", listOf(
            SubPlan("ps", "Photoshop", 1, 22.99, "star", "تطبيق واحد • سنوي يُدفع شهرياً"),
            SubPlan("photo", "Photography", 1, 19.99, "award", "Lightroom + Photoshop"),
            SubPlan("acro", "Acrobat Pro", 1, 19.99, "badge-check", "PDF احترافي"),
            SubPlan("pro", "Creative Cloud Pro", 1, 69.99, "crown", "أكثر من 20 تطبيقاً", best = true))),
        SubPlatform("nordvpn", "NordVPN", "subs/nord.jpg", "https://nordvpn.com/pricing/", listOf(
            SubPlan("bm", "Basic شهري", 1, 12.77, "shield-check", "حماية VPN"),
            SubPlan("b1", "Basic سنة", 12, 64.4, "calendar", "12 شهراً + 3 أشهر إضافية", best = true),
            SubPlan("b2", "Basic سنتان", 24, 68.7, "calendar", "24 شهراً + 3 أشهر إضافية"),
            SubPlan("cm", "Complete شهري", 1, 17.07, "lock", "VPN + مدير كلمات مرور"),
            SubPlan("c1", "Complete سنة", 12, 77.31, "calendar", "12 شهراً + 3 أشهر إضافية"),
            SubPlan("c2", "Complete سنتان", 24, 91.65, "calendar", "24 شهراً + 3 أشهر إضافية"),
            SubPlan("um", "Ultra شهري", 1, 19.94, "crown", "كل المزايا"),
            SubPlan("u1", "Ultra سنة", 12, 101.69, "calendar", "12 شهراً + 3 أشهر إضافية"),
            SubPlan("u2", "Ultra سنتان", 24, 137.55, "calendar", "24 شهراً + 3 أشهر إضافية"))),
        SubPlatform("tarteel-premium", "Tarteel Premium", "subs/tarteel.jpg", "https://www.tarteel.ai/pricing", listOf(
            SubPlan("m", "Premium شهري", 1, 19.99, "zap", "حفظ القرآن بالذكاء الاصطناعي"),
            SubPlan("y", "Premium سنوي", 12, 239.99, "calendar", "12 شهراً", best = true),
            SubPlan("fam", "Family سنوي", 12, 156.0, "users", "حتى 5 حسابات"))),
        SubPlatform("itqan-pos", "إتقان ITQAN POS", "subs/itqan.jpg", "", listOf(
            SubPlan("m1", "شهر", 1, 0.0, "zap", "السعر عبر الدعم"),
            SubPlan("m3", "3 شهور", 3, 0.0, "calendar", "السعر عبر الدعم"),
            SubPlan("m6", "6 شهور", 6, 0.0, "calendar", "السعر عبر الدعم"),
            SubPlan("y1", "سنة", 12, 0.0, "star", "السعر عبر الدعم", best = true),
            SubPlan("y2", "سنتان", 24, 0.0, "crown", "السعر عبر الدعم"))),
        SubPlatform("scientific-papers", "الدفع للأوراق العلمية", "subs/papers.jpg", "", listOf(
            SubPlan("apc", "رسوم نشر بحث", 0, 0.0, "award", "السعر عبر الدعم"),
            SubPlan("dl", "شراء/تحميل ورقة", 0, 0.0, "upload", "السعر عبر الدعم"),
            SubPlan("sub", "رسوم تقديم بحث", 0, 0.0, "badge-check", "السعر عبر الدعم"),
            SubPlan("jr", "اشتراك مجلة علمية", 0, 0.0, "star", "السعر عبر الدعم"))),
        SubPlatform("telegram-stars", "نجوم Telegram", "subs/tgstars.jpg", "https://telegram.org/blog/telegram-stars", listOf(
            SubPlan("s50", "50 نجمة", 0, 0.99, "star", ""),
            SubPlan("s75", "75 نجمة", 0, 1.49, "star", ""),
            SubPlan("s100", "100 نجمة", 0, 1.99, "star", ""),
            SubPlan("s150", "150 نجمة", 0, 2.99, "star", ""),
            SubPlan("s250", "250 نجمة", 0, 4.99, "star", ""),
            SubPlan("s350", "350 نجمة", 0, 6.99, "star", ""),
            SubPlan("s500", "500 نجمة", 0, 9.99, "star", "", best = true),
            SubPlan("s750", "750 نجمة", 0, 14.99, "star", ""),
            SubPlan("s1000", "1000 نجمة", 0, 19.99, "star", ""),
            SubPlan("s1500", "1500 نجمة", 0, 29.99, "star", ""),
            SubPlan("s2500", "2500 نجمة", 0, 49.99, "star", ""),
            SubPlan("s5000", "5000 نجمة", 0, 99.99, "star", ""))),
        SubPlatform("freepik", "Freepik", null, "https://www.freepik.com/pricing", listOf(
            SubPlan("py", "Premium سنوي", 12, 154.08, "calendar", "12 شهراً", best = true),
            SubPlan("ly", "Plus سنوي", 12, 346.68, "calendar", "12 شهراً"),
            SubPlan("pry", "Pro سنوي", 12, 847.44, "calendar", "12 شهراً"))),
        SubPlatform("capcut-pro", "CapCut Pro", null, "https://www.capcut.com/pricing", listOf(
            SubPlan("pm", "Pro شهري", 1, 35.71, "zap", "حساب جاهز", best = true),
            SubPlan("um", "Ultra شهري", 1, 73.15, "crown", "رصيد ذكاء اصطناعي أعلى"))),
        SubPlatform("perplexity-pro", "Perplexity", null, "https://www.perplexity.ai/pro", listOf(
            SubPlan("pm", "Pro شهري", 1, 20.0, "zap", "بحث بالذكاء الاصطناعي"),
            SubPlan("py", "Pro سنوي", 12, 200.0, "calendar", "12 شهراً", best = true),
            SubPlan("mm", "Max شهري", 1, 200.0, "crown", "أعلى حدود"),
            SubPlan("my", "Max سنوي", 12, 2000.0, "calendar", "12 شهراً"))),
        SubPlatform("manus-pro", "Manus", null, "https://manus.im/pricing", listOf(
            SubPlan("st", "Pro", 1, 20.0, "zap", "تبدأ من 20 دولاراً"),
            SubPlan("pl", "Max", 1, 40.0, "star", "تبدأ من 40 دولاراً", best = true),
            SubPlan("team", "Team لكل مقعد", 1, 20.0, "users", "حد أدنى مقعدين"))),
        SubPlatform("envato-elements", "Envato Elements", null, "https://elements.envato.com/pricing", listOf(
            SubPlan("cm", "Core شهري", 1, 31.03, "zap", "تحميل غير محدود"),
            SubPlan("cy", "Core سنوي", 12, 186.18, "calendar", "12 شهراً", best = true),
            SubPlan("pm", "Plus شهري", 1, 52.43, "star", "رصيد AI أكبر"),
            SubPlan("py", "Plus سنوي", 12, 423.72, "calendar", "12 شهراً"),
            SubPlan("um", "Ultimate شهري", 1, 240.75, "crown", "أعلى رصيد"),
            SubPlan("uy", "Ultimate سنوي", 12, 1861.8, "calendar", "12 شهراً"))),
        SubPlatform("zoom-pro", "Zoom", null, "https://www.zoom.com/en/pricing", listOf(
            SubPlan("py", "Pro سنوي", 12, 169.92, "calendar", "14.16 للمستخدم شهرياً", best = true),
            SubPlan("bm", "Business شهري", 1, 21.99, "star", "300 مشارك"),
            SubPlan("by", "Business سنوي", 12, 219.96, "calendar", "12 شهراً"))),
        SubPlatform("linkedin-premium", "LinkedIn Premium", null, "https://www.linkedin.com/premium/products/", listOf(
            SubPlan("cm", "Career شهري", 1, 39.99, "zap", "للباحثين عن عمل"),
            SubPlan("cq", "Career ربع سنوي", 3, 89.97, "calendar", "3 أشهر"),
            SubPlan("cy", "Career سنوي", 12, 239.88, "calendar", "12 شهراً", best = true),
            SubPlan("bm", "Business شهري", 1, 69.99, "star", "للأعمال"),
            SubPlan("bq", "Business ربع سنوي", 3, 179.97, "calendar", "3 أشهر"),
            SubPlan("by", "Business سنوي", 12, 539.88, "calendar", "12 شهراً"),
            SubPlan("am", "All-in-One شهري", 1, 89.99, "crown", "متاح لمجموعة محدودة"),
            SubPlan("ay", "All-in-One سنوي", 12, 719.88, "calendar", "12 شهراً"),
            SubPlan("pm", "Company Page شهري", 1, 99.99, "users", "صفحة الشركة"),
            SubPlan("pq", "Company Page ربع سنوي", 3, 257.97, "calendar", "3 أشهر"),
            SubPlan("py", "Company Page سنوي", 12, 839.88, "calendar", "12 شهراً"),
            SubPlan("snm", "Sales Navigator Core", 1, 119.99, "users", "للمبيعات"),
            SubPlan("sny", "Sales Navigator Core سنوي", 12, 1079.88, "calendar", "12 شهراً"),
            SubPlan("sam", "Sales Navigator Advanced", 1, 159.99, "users", "للفرق"),
            SubPlan("say", "Sales Navigator Advanced سنوي", 12, 1799.88, "calendar", "12 شهراً"))),
        SubPlatform("autodesk", "Autodesk", null, "https://www.autodesk.com/products", listOf(
            SubPlan("lt", "AutoCAD LT سنوي", 12, 410.0, "zap", "رسم ثنائي الأبعاد"),
            SubPlan("acad", "AutoCAD سنوي", 12, 1575.0, "star", "رسم 2D و3D", best = true),
            SubPlan("aec", "AEC Collection سنوي", 12, 2260.0, "crown", "حزمة العمارة والإنشاء"))),
        SubPlatform("notion", "Notion", null, "https://www.notion.com/pricing", listOf(
            SubPlan("plus", "Plus", 1, 10.0, "zap", "لكل مقعد • السعر المعروض في الصفحة الرسمية"),
            SubPlan("biz", "Business", 1, 20.0, "star", "لكل مقعد • السعر المعروض في الصفحة الرسمية", best = true))),
        SubPlatform("camscanner", "CamScanner", null, "https://www.camscanner.com/premium", listOf(
            SubPlan("m", "Premium شهري", 1, 9.99, "zap", "مسح بلا علامة مائية"),
            SubPlan("y", "Premium سنوي", 12, 59.99, "calendar", "12 شهراً", best = true))),
        SubPlatform("ilovepdf", "iLovePDF", null, "https://www.ilovepdf.com/pricing", listOf(
            SubPlan("y", "Premium سنوي", 12, 64.2, "calendar", "12 شهراً", best = true),
            SubPlan("m", "Premium شهري", 1, 5.35, "zap", "عند الدفع السنوي"))),
        SubPlatform("starlink-bills", "سداد فواتير Starlink", null, "https://www.starlink.com/plans", listOf(
            SubPlan("r100", "Residential 100 Mbps", 1, 50.0, "zap", "فاتورة شهرية"),
            SubPlan("r200", "Residential 200 Mbps", 1, 80.0, "star", "فاتورة شهرية", best = true),
            SubPlan("rmax", "Residential Max", 1, 120.0, "crown", "فاتورة شهرية"),
            SubPlan("roam", "Roam إقليمي", 1, 150.0, "sparkles", "فاتورة شهرية"))),
        SubPlatform("visa-payments", "الدفع عبر Visa", null, "", listOf(
            SubPlan("v5", "$5", 0, 5.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v10", "$10", 0, 10.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v15", "$15", 0, 15.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v20", "$20", 0, 20.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v25", "$25", 0, 25.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v30", "$30", 0, 30.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v50", "$50", 0, 50.0, "tag", "رصيد للدفع على المواقع", best = true),
            SubPlan("v75", "$75", 0, 75.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v100", "$100", 0, 100.0, "tag", "رصيد للدفع على المواقع"),
            SubPlan("v200", "$200", 0, 200.0, "tag", "رصيد للدفع على المواقع"))),
        SubPlatform("telegram-fee", "رسوم دخول Telegram", null, "", listOf(
            SubPlan("fee", "سداد رسوم دخول", 0, 0.0, "badge-check", "السعر عبر الدعم", best = true))),
        SubPlatform("canva-edu", "Canva Edu Pro", null, "https://www.canva.com/education/", listOf(
            SubPlan("m6", "6 شهور", 6, 0.0, "calendar", "السعر عبر الدعم"),
            SubPlan("y1", "سنة", 12, 0.0, "star", "السعر عبر الدعم", best = true),
            SubPlan("y2", "سنتان", 24, 0.0, "crown", "السعر عبر الدعم")))
    )

    fun get(slug: String): SubPlatform? = platforms.firstOrNull { it.slug == slug }
    fun name(slug: String): String? = get(slug)?.name
}
