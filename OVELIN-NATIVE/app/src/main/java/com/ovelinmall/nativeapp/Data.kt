package com.ovelinmall.nativeapp

import androidx.compose.ui.graphics.Color

data class HeroSlide(
    val image: String, val badge: String, val title: String, val sub: String,
    val thanks: String, val icon: String, val href: String, val cta: String
)

val HERO_SLIDES = listOf(
    HeroSlide("hero/featured.webp", "العروض المميزة", "أرقى الخدمات الرقمية", "بأفضل الأسعار وأسرع تسليم", "شكراً لاختيارك OVELIN MALL", "star", "/categories", "تسوّق الآن"),
    HeroSlide("hero/popular.webp", "الأكثر طلباً", "خدمات أحبّها العملاء", "آلاف الطلبات المكتملة", "شكراً لثقتك بنا", "trending-up", "/categories", "اكتشف"),
    HeroSlide("hero/new.webp", "وصل حديثاً", "خدمات جديدة فاخرة", "تجربة لا تُنسى تنتظرك", "نسعد بخدمتك دائماً", "sparkles", "/categories", "جرّب الآن"),
    HeroSlide("hero/deal.webp", "عرض اليوم", "خصومات حصرية", "وفّر حتى 60% لفترة محدودة", "هدية خاصة لعملائنا", "flame", "/flash", "احجز الآن")
)

/** ServiceItem of home.tsx (social cards only: GAME_SERVICES_ENABLED / APP_SUBSCRIPTIONS_ENABLED are false on the site). */
data class ServiceItem(
    val name: String, val hint: String, val slug: String, val href: String,
    val logo: String?, val iconName: String?, val brandColor: Color?
)

val SMM2_ORIGINAL_SLUGS = listOf("facebook", "instagram", "tiktok", "youtube", "telegram", "twitter", "snapchat")
val SMM2_PRIORITY_SLUGS = listOf("ok-ru", "podcast", "rednote", "reverbnation", "rumble")

/** SOCIAL_FEATURED */
val SOCIAL_FEATURED: List<ServiceItem> = StoreData.socialFollowers.map { p ->
    val iconOnly = p.platform == "amazon" || p.platform == "yelp"
    ServiceItem(
        name = p.name, hint = p.hint, slug = p.slug, href = "/game/${p.slug}",
        logo = if (iconOnly) null else "social2/logos/${p.platform}.png",
        iconName = if (p.platform == "amazon") "shopping-bag" else if (p.platform == "yelp") "star" else null,
        brandColor = p.brandColor
    )
}

/** SMM1_ONLY_PROVIDER_SLUGS */
val SMM1_ONLY_PROVIDER_SLUGS: Set<String> =
    StoreData.socialFollowers.map { it.platform }.filter { it !in SMM2_ORIGINAL_SLUGS }.toSet()
