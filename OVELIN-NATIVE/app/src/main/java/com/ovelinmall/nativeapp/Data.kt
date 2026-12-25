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

data class Category(val slug: String, val name: String, val description: String, val productCount: Int)

/** ServiceItem of home.tsx (games / app subscriptions). */
data class ServiceItem(
    val name: String, val hint: String, val slug: String, val href: String,
    val bgImage: String?, val gradient: List<Color>,
    val brandIconPath: String? = null, val brandColor: Color? = null
)
