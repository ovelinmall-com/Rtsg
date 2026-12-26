package com.ovelinmall.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

/** lib/categoryMeta.ts — declared in CATEGORY_ORDER */
internal class CatMeta(val slug: String, val icon: String, val tag: String, val c1: Long, val c2: Long, val c3: Long)

internal val CATS = listOf(
    CatMeta("social_followers", "users", "الأكثر طلباً", 0xFFEC4899, 0xFFF43F5E, 0xFFDB2777),
    CatMeta("usdt_exchange", "dollar-sign", "تبادل آمن", 0xFFEC4899, 0xFFDB2777, 0xFFBE185D),
    CatMeta("game_cards", "gamepad-2", "تسليم فوري", 0xFFF43F5E, 0xFFEC4899, 0xFFEC4899),
    CatMeta("app_subscriptions", "credit-card", "أفضل سعر", 0xFFF472B6, 0xFFEC4899, 0xFFE11D48),
    CatMeta("website_design", "layout", "احترافي", 0xFFF472B6, 0xFFEC4899, 0xFFDB2777),
    CatMeta("telegram_bots", "bot", "ذكي", 0xFFFB7185, 0xFFDB2777, 0xFFBE185D)
)

/** pages/categories.tsx */
@Composable
fun CategoriesScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val cats by produceState(emptyList<Category>()) {
        while (value.isEmpty()) {
            runCatching { Api.categories() }.onSuccess { value = it }
            if (value.isEmpty()) delay(5_000)
        }
    }
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize()) {
            PageHeader("جميع الأقسام", "اختر القسم الذي يناسبك", onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    for (meta in CATS) {
                        val cat = cats.firstOrNull { it.slug == meta.slug } ?: continue
                        CategoryCard(cat, meta) { onNavigate("/category/${meta.slug}") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                FooterBlock()
            }
        }
        BottomNav("/categories", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

/** components/layout/PageHeader.tsx */
@Composable
fun PageHeader(title: String, subtitle: String, onBack: () -> Unit, light: Boolean = false) {
    val surface = if (light) Color.White else Th.Surface
    Column(Modifier.fillMaxWidth().background(surface)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.pressable(0.9f, onBack).clip(RoundedCornerShape(16.dp)).background(rubyBrush()).padding(2.dp)) {
                Box(Modifier.background(surface, RoundedCornerShape(14.dp)).padding(8.dp)) {
                    Lucide("arrow-right", 20.dp, Th.Pink)
                }
            }
            Column {
                // light: bg-gradient-to-l from-pink-900 via-rose-700 to-pink-900 bg-clip-text
                T(title, 18f, 900, Th.OnSurface, lh = 1.25f, maxLines = 1, brush = if (light) cssGrad(GDir.L, Th.OnSurface, Th.OnSurfaceSoft, Th.OnSurface) else null)
                T(subtitle, 11.5f, 600, if (light) Th.OnSurfaceSoft else Th.OnSurfaceMuted, maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (light) Th.SurfaceLine else Th.SurfaceLine))
    }
}

@Composable
private fun CategoryCard(cat: Category, meta: CatMeta, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val pink950 = Color(0xFF500724)
    val pink900 = Color(0xFF831843)
    Box(
        Modifier.fillMaxWidth().pressable(0.98f, onClick).height(192.dp)
            .cssShadow(15f, 40f, -12f, Color(0x8CBE185D), 24f)
            .clip(shape).background(Th.Surface)
    ) {
        AsyncImage(
            model = "${Api.BASE}/categories/${cat.slug}.png", contentDescription = cat.name,
            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().scale(1.05f)
        )
        Box(Modifier.matchParentSize().background(
            cssGrad(GDir.L, pink950.copy(alpha = 0.85f), pink900.copy(alpha = 0.55f), pink900.copy(alpha = 0.10f))
        ))
        val overlay = cssGrad(GDir.BR, Color(meta.c1), Color(meta.c2), Color(meta.c3))
        Box(Modifier.matchParentSize().drawBehind { drawRect(overlay, alpha = 0.25f, blendMode = BlendMode.Overlay) })
        Box(Modifier.matchParentSize().border(1.dp, Th.SurfaceLine, shape))

        Row(
            Modifier.fillMaxSize().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val iconShape = RoundedCornerShape(16.dp)
            Box(
                Modifier.background(Color.White.copy(alpha = 0.15f), iconShape)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), iconShape).padding(13.dp)
            ) { Lucide(meta.icon, 28.dp, Color.White) }
            Column(Modifier.weight(1f)) {
                T(cat.name, 16f, 800, Color.White)
                T(cat.description, 11f, 400, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 2.dp), maxLines = 2)
                Box(
                    Modifier.padding(top = 8.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp)
                ) { T("${cat.productCount} خدمة • ${meta.tag}", 10f, 700, Color.White) }
            }
            Box(Modifier.background(Color.White.copy(alpha = 0.95f), CircleShape).padding(8.dp)) {
                Lucide("arrow-left", 16.dp, Th.OnSurfaceSoft)
            }
        }
    }
}
