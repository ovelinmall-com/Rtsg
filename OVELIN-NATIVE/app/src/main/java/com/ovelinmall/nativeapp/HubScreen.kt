package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** pages/<name>-hub.tsx (generated from the site sources; freefire-hub is separate) */
data class Hub(
    val image: String, val heading: String, val href: String,
    val icon: String, val iconTint: Color, val badge: String, val title: String, val subtitle: String,
    val accent: List<Color>, val cardShadow: Color, val ring: Color, val mid: Color, val chevron: Color,
    val button: List<Color>, val page: List<Color>, val veil: List<Color>, val logoShadow: Color, val glow: Color,
    val second: Hub? = null, val vignette: Boolean = false, val bgAlpha: Float = 0.35f
)

val HUBS: Map<String, Hub> = mapOf(
    "/bs" to Hub("games/brawl-stars.jpg", "BRAWL STARS", "/game/brawl-stars",
        "gem", Color(0xFFFCD34D), "جواهر", "جواهر Brawl Stars", "شحن مباشر على حسابك",
        listOf(Color(0xFF92400E), Color(0xFF7C2D12), Color(0xFF000000)), Color(217, 119, 6, 89), Color(0x66FDE68A),
        Color(0x33431407), Color(0xFFC2410C),
        listOf(Color(0xFFF59E0B), Color(0xFFE11D48)), listOf(Color(0xFF431407), Color(0xFF451A03), Color(0xFF000000)),
        listOf(Color(0xCC431407), Color(0xBF451A03), Color(0xFF431407)),
        Color(0x66F97316), Color(245, 158, 11, 178)),
    "/coc" to Hub("games/clash-of-clans.jpg", "CLASH OF CLANS", "/game/clash-of-clans",
        "gem", Color(0xFFFCD34D), "جواهر", "جواهر Clash of Clans", "شحن مباشر على حسابك",
        listOf(Color(0xFF92400E), Color(0xFF7C2D12), Color(0xFF000000)), Color(217, 119, 6, 89), Color(0x66FDE68A),
        Color(0x33451A03), Color(0xFFB45309),
        listOf(Color(0xFFF59E0B), Color(0xFFEA580C)), listOf(Color(0xFF451A03), Color(0xFF431407), Color(0xFF000000)),
        listOf(Color(0xCC451A03), Color(0xBF431407), Color(0xFF451A03)),
        Color(0x66F59E0B), Color(245, 158, 11, 178)),
    "/cod" to Hub("games/cod.webp", "CALL OF DUTY", "/game/cod",
        "zap", Color(0xFFFCD34D), "CP Points", "CP Call of Duty", "شحن مباشر على حسابك",
        listOf(Color(0xFF27272A), Color(0xFF18181B), Color(0xFF000000)), Color(0, 0, 0, 140), Color(0x4C71717A),
        Color(0x3309090B), Color(0xFF27272A),
        listOf(Color(0xFF27272A), Color(0xFF000000)), listOf(Color(0xFF09090B), Color(0xFF000000), Color(0xFF000000)),
        listOf(Color(0xCC09090B), Color(0xBF000000), Color(0xFF000000)),
        Color(0x99000000), Color(255, 255, 255, 64)),
    "/cr" to Hub("games/clash-royale.jpg", "CLASH ROYALE", "/game/clash-royale",
        "gem", Color(0xFFFCD34D), "جواهر", "جواهر Clash Royale", "شحن مباشر على حسابك",
        listOf(Color(0xFF5B21B6), Color(0xFF581C87), Color(0xFF000000)), Color(126, 34, 206, 89), Color(0x66DDD6FE),
        Color(0x332E1065), Color(0xFF6D28D9),
        listOf(Color(0xFF7C3AED), Color(0xFFA21CAF)), listOf(Color(0xFF2E1065), Color(0xFF3B0764), Color(0xFF000000)),
        listOf(Color(0xCC2E1065), Color(0xBF3B0764), Color(0xFF2E1065)),
        Color(0x668B5CF6), Color(168, 85, 247, 178)),
    "/fc" to Hub("games/fc-mobile.jpg", "EA FC MOBILE", "/game/fc-mobile",
        "gem", Color(0xFFFCD34D), "FC Points", "FC Points EA FC Mobile", "شحن مباشر على حسابك",
        listOf(Color(0xFF065F46), Color(0xFF14532D), Color(0xFF000000)), Color(4, 120, 87, 89), Color(0x66A7F3D0),
        Color(0x33022C22), Color(0xFF047857),
        listOf(Color(0xFF059669), Color(0xFF0F766E)), listOf(Color(0xFF022C22), Color(0xFF052E16), Color(0xFF000000)),
        listOf(Color(0xCC022C22), Color(0xBF052E16), Color(0xFF022C22)),
        Color(0x6610B981), Color(16, 185, 129, 178)),
    "/fn" to Hub("games/fortnite.webp", "FORTNITE", "/game/fortnite",
        "keyround", Color(0xFFFCD34D), "أكواد", "V-Bucks Fortnite", "كود مباشر فوري",
        listOf(Color(0xFF1E40AF), Color(0xFF312E81), Color(0xFF000000)), Color(67, 56, 202, 89), Color(0x66C7D2FE),
        Color(0x331E1B4B), Color(0xFF4338CA),
        listOf(Color(0xFF2563EB), Color(0xFF6D28D9)), listOf(Color(0xFF1E1B4B), Color(0xFF172554), Color(0xFF000000)),
        listOf(Color(0xCC1E1B4B), Color(0xBF172554), Color(0xFF1E1B4B)),
        Color(0x666366F1), Color(99, 102, 241, 178)),
    "/gi" to Hub("games/genshin-impact.jpg", "GENSHIN IMPACT", "/game/genshin-impact",
        "sparkles", Color(0xFFFCD34D), "GC", "Genesis Crystals", "شحن مباشر على حسابك",
        listOf(Color(0xFF075985), Color(0xFF164E63), Color(0xFF000000)), Color(2, 132, 199, 89), Color(0x66BAE6FD),
        Color(0x33082F49), Color(0xFF0369A1),
        listOf(Color(0xFF0284C7), Color(0xFF1E40AF)), listOf(Color(0xFF082F49), Color(0xFF083344), Color(0xFF000000)),
        listOf(Color(0xCC082F49), Color(0xBF083344), Color(0xFF082F49)),
        Color(0x660EA5E9), Color(56, 189, 248, 178)),
    "/hok" to Hub("games/honor-of-kings.jpg", "HONOR OF KINGS", "/game/honor-of-kings",
        "gem", Color(0xFFFCD34D), "Tokens", "Tokens Honor of Kings", "شحن مباشر على حسابك",
        listOf(Color(0xFF5B21B6), Color(0xFF581C87), Color(0xFF000000)), Color(88, 28, 135, 89), Color(0x66DDD6FE),
        Color(0x332E1065), Color(0xFF6D28D9),
        listOf(Color(0xFF6D28D9), Color(0xFF312E81)), listOf(Color(0xFF2E1065), Color(0xFF3B0764), Color(0xFF000000)),
        listOf(Color(0xCC2E1065), Color(0xBF3B0764), Color(0xFF2E1065)),
        Color(0x668B5CF6), Color(139, 92, 246, 178)),
    "/ml" to Hub("games/mobile-legends.webp", "MOBILE LEGENDS", "/game/mobile-legends",
        "gem", Color(0xFFFCD34D), "Diamonds", "Diamonds Mobile Legends", "شحن مباشر على حسابك",
        listOf(Color(0xFF1E40AF), Color(0xFF312E81), Color(0xFF000000)), Color(67, 56, 202, 89), Color(0x66C7D2FE),
        Color(0x331E1B4B), Color(0xFF4338CA),
        listOf(Color(0xFF1D4ED8), Color(0xFF5B21B6)), listOf(Color(0xFF1E1B4B), Color(0xFF172554), Color(0xFF000000)),
        listOf(Color(0xCC1E1B4B), Color(0xBF172554), Color(0xFF1E1B4B)),
        Color(0x666366F1), Color(99, 102, 241, 178)),
    "/pubg" to Hub("games/pubg.jpg", "PUBG MOBILE", "/game/pubg",
        "zap", Color(0xFFFCD34D), "شحن UC", "شحن PUBG Mobile", "شحن مباشر على حسابك",
        listOf(Color(0xFF0F172A), Color(0xFF881337), Color(0xFF500724)), Color(190, 24, 93, 89), Color(0x66FBCFE8),
        Color(0x33500724), Color(0xFFBE185D),
        listOf(Th.Pink, Color(0xFFEC4899)), listOf(Color(0xFF4C0519), Color(0xFF500724), Color(0xFF000000)),
        listOf(Color(0xCC4C0519), Color(0xBF500724), Color(0xFF4C0519)),
        Color(0x66F43F5E), Color(255, 120, 0, 178)),
    "/rb" to Hub("games/roblox.jpg", "ROBLOX", "/game/roblox",
        "coins", Color(0xFFF43F5E), "Robux", "Robux Roblox", "شحن مباشر على حسابك",
        listOf(Color(0xFFBE123C), Color(0xFF7F1D1D), Color(0xFF000000)), Color(190, 18, 60, 89), Color(0x66FECDD3),
        Color(0x334C0519), Color(0xFFBE123C),
        listOf(Color(0xFFE11D48), Color(0xFF881337)), listOf(Color(0xFF4C0519), Color(0xFF450A0A), Color(0xFF000000)),
        listOf(Color(0xCC4C0519), Color(0xBF450A0A), Color(0xFF4C0519)),
        Color(0x66F43F5E), Color(225, 29, 72, 178)),
    "/sg" to Hub("games/stumble-guys.jpg", "STUMBLE GUYS", "/game/stumble-guys",
        "gem", Color(0xFFFCD34D), "جواهر", "جواهر Stumble Guys", "شحن مباشر على حسابك",
        listOf(Color(0xFF155E75), Color(0xFF0C4A6E), Color(0xFF000000)), Color(2, 132, 199, 89), Color(0x66BAE6FD),
        Color(0x33082F49), Color(0xFF0369A1),
        listOf(Color(0xFF06B6D4), Color(0xFF1E40AF)), listOf(Color(0xFF082F49), Color(0xFF172554), Color(0xFF000000)),
        listOf(Color(0xCC082F49), Color(0xBF172554), Color(0xFF082F49)),
        Color(0x660EA5E9), Color(2, 132, 199, 178)),
    "/vl" to Hub("games/valorant.webp", "VALORANT", "/game/valorant",
        "keyround", Color(0xFFFCD34D), "أكواد", "VP Valorant", "كود مباشر فوري",
        listOf(Color(0xFF9F1239), Color(0xFF18181B), Color(0xFF000000)), Color(190, 18, 60, 89), Color(0x66FECACA),
        Color(0x33450A0A), Color(0xFFB91C1C),
        listOf(Color(0xFFBE123C), Color(0xFF18181B)), listOf(Color(0xFF450A0A), Color(0xFF09090B), Color(0xFF000000)),
        listOf(Color(0xCC450A0A), Color(0xBF09090B), Color(0xFF450A0A)),
        Color(0x66EF4444), Color(190, 18, 60, 178)),
)

@Composable
fun HubScreen(h: Hub, onNavigate: (String) -> Unit) {
    Box(Modifier.fillMaxSize().background(cssGrad(GDir.B, h.page))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
            Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(Modifier.matchParentSize()) {
                    AsyncImage(assetUrl(h.image), null, Modifier.fillMaxSize().alpha(h.bgAlpha), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
                    Box(Modifier.fillMaxSize().background(cssGrad(GDir.B, h.veil)))
                }
                Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 40.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val logo = RoundedCornerShape(16.dp)
                        AsyncImage(assetUrl(h.image), null,
                            Modifier.size(80.dp).cssShadow(25f, 50f, -12f, h.logoShadow, 16f).clip(logo).border(2.dp, Color.White.copy(alpha = 0.2f), logo),
                            contentScale = ContentScale.Crop)
                        Spacer(Modifier.height(16.dp))
                        T(h.heading, 36f, 900, Color.White, lh = 1.1111f, spacing = 0.1f, align = androidx.compose.ui.text.style.TextAlign.Center,
                            shadow = Shadow(h.glow, Offset.Zero, 24f * androidx.compose.ui.platform.LocalDensity.current.density))
                        Spacer(Modifier.height(4.dp))
                        T("اختر ما تريد", 14f, 600, Color.White.copy(alpha = 0.7f), lh = 1.4286f)
                    }
                    Row(Modifier.align(Alignment.TopStart).pressable(1f) { onNavigate("/") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.7f))
                        T("رجوع", 14f, 500, Color.White.copy(alpha = 0.7f), lh = 1.4286f)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().offset(y = (-8).dp), contentAlignment = Alignment.TopCenter) {
                Row(Modifier.widthIn(max = 384.dp).fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubCard(h, Modifier.weight(1f)) { onNavigate(h.href) }
                    val s = h.second
                    if (s != null) HubCard(s, Modifier.weight(1f)) { onNavigate(s.href) } else Spacer(Modifier.weight(1f))
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun HubCard(h: Hub, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.pressable(0.96f, onClick).cssShadow(4f, 20f, -4f, h.cardShadow, 24f).border(1.dp, h.ring, shape).clip(shape)) {
        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).background(cssGrad(GDir.BR, h.accent))) {
            AsyncImage(assetUrl(h.image), h.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
            if (h.vignette) Box(Modifier.fillMaxSize().vignette())
            Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, listOf(Color.Black.copy(alpha = 0.85f), h.mid, Color.Transparent))))
            // physical left / right: in RTL "End" is left
            T("OVELIN MALL", 8.5f, 900, Color.White.copy(alpha = 0.6f), Modifier.align(Alignment.TopEnd).padding(8.dp), spacing = 0.2f)
            Row(
                Modifier.align(Alignment.TopStart).padding(8.dp).background(Color.White.copy(alpha = 0.25f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Lucide(h.icon, 12.dp, h.iconTint)
                T(h.badge, 10f, 700, Color.White)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp)) {
                T(h.title, 15f, 800, Color.White, lh = 1.25f, maxLines = if (h.vignette) 1 else Int.MAX_VALUE)
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    T(h.subtitle, 10.5f, 600, Color.White.copy(alpha = 0.85f), maxLines = if (h.vignette) 1 else Int.MAX_VALUE)
                    Box(Modifier.background(Color.White.copy(alpha = 0.95f), CircleShape).padding(4.dp)) { Lucide("chevron-left", 12.dp, h.chevron) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StarRating(5f)
                T("4.9 من 5", 10f, 500, Color(0xFF9CA3AF))
            }
            Box(Modifier.background(cssGrad(GDir.R, h.button), CircleShape).padding(6.dp)) { Lucide("chevron-left", 14.dp, Color.White) }
        }
    }
}

// pages/freefire-hub.tsx: both cards share the pink accent (accentFrom/To are unused there)
val FREEFIRE_HUB: Hub = HUBS.getValue("/pubg").copy(
    image = "games/free-fire.webp", heading = "FREE FIRE", href = "/game/free-fire", icon = "flame", badge = "شحن فوري",
    title = "جواهر Free Fire", subtitle = "شحن مباشر على حسابك",
    accent = listOf(Color(0xFF831843), Color(0xFF9F1239), Color(0xFF500724)), mid = Color(0x1A000000),
    veil = listOf(Color(0xCC4C0519), Color(0xB34C0519), Color(0xFF4C0519)), vignette = true, bgAlpha = 0.30f
).let { a -> a.copy(second = a.copy(href = "/freefire-accounts", icon = "shopping-bag", iconTint = Color(0xFFC4B5FD), badge = "حسابات",
    title = "حسابات Free Fire", subtitle = "Premium أصلية")) }

/** radial-gradient(ellipse at 50% 50%, ...) sized to the farthest corner */
private fun Modifier.vignette(): Modifier = drawBehind {
    val r = size.width / 2f * 1.41421f
    val brush = Brush.radialGradient(
        0.38f to Color.Transparent, 0.65f to Color(0x21EC4899), 0.88f to Color(0x52BE185D), 1f to Color(0x7A9D174D),
        center = center, radius = r
    )
    scale(1f, size.height / size.width, center) {
        drawRect(brush, topLeft = Offset(0f, center.y - size.width / 2f), size = Size(size.width, size.width))
    }
}
