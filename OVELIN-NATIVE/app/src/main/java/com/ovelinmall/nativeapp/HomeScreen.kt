package com.ovelinmall.nativeapp

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Locale

private val MutedFg = Color.hsl(330f, 0.20f, 0.45f) // --muted-foreground
private val DropShadowSm = Shadow(Color.Black.copy(alpha = 0.1f), Offset(0f, 1f), 2f)

/** .fancy-card of index.css */
fun Modifier.fancyCard(corner: Float): Modifier {
    val shape = RoundedCornerShape(corner.dp)
    return this
        .cssShadow(20f, 40f, -8f, Color.Black.copy(alpha = 0.06f), corner)
        .cssShadow(4f, 12f, -4f, Color.Black.copy(alpha = 0.04f), corner)
        .clip(shape)
        .background(Color.White)
        .border(2.dp, Color(200, 200, 200).copy(alpha = 0.55f), shape)
}

private sealed interface SmmState {
    object Loading : SmmState
    object Failed : SmmState
    class Data(val list: List<Smm2Platform>) : SmmState
}

private fun fmt(n: Long): String = String.format(Locale.US, "%,d", n)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val stats by produceState<Result<Stats>?>(null) {
        while (true) { value = runCatching { Api.stats() }; delay(30_000) }
    }
    val maintenance by produceState(emptyMap<String, Boolean>()) {
        while (true) { runCatching { Api.maintenance() }.onSuccess { value = it }; delay(300_000) }
    }
    var smm by remember { mutableStateOf<SmmState>(SmmState.Loading) }
    var retryTick by remember { mutableIntStateOf(0) }
    var fetching by remember { mutableStateOf(false) }
    LaunchedEffect(retryTick) {
        while (true) {
            fetching = true
            val r = runCatching { Api.smm2Platforms() }
            fetching = false
            r.onSuccess { smm = SmmState.Data(it) }.onFailure { smm = SmmState.Failed }
            if (r.isFailure || r.getOrThrow().isNotEmpty()) break
            delay(15_000)
        }
    }
    var expanded by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            HomeHeader(onNavigate)
            WelcomeCard(stats, onNavigate)
            Box(Modifier.padding(horizontal = 16.dp)) { HomeSearchBar() }
            HeroBlock(onNavigate)
            FeaturesStrip()

            // Social media boosting 1
            SectionTitle("خدمات رشق السوشيل ميديا 1")
            CardGrid(items = SOCIAL_FEATURED, maintenance = maintenance, onNavigate = onNavigate)

            // Social media boosting 2
            SectionTitle("خدمات رشق السوشيل ميديا 2")
            when (val s = smm) {
                is SmmState.Loading -> SkeletonGrid()
                is SmmState.Failed -> Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp).fillMaxWidth()
                        .background(Tw.pink50, RoundedCornerShape(16.dp))
                        .border(1.dp, Tw.pink200, RoundedCornerShape(16.dp)).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    T("تعذّر تحميل خدمات الرشق 2", 14f, 700, Tw.pink700, lh = 1.4286f)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.alpha(if (fetching) 0.5f else 1f)
                            .pressable(0.95f) { if (!fetching) { smm = SmmState.Loading; retryTick++ } }
                            .background(Tw.pink600, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 6.dp)
                    ) { T(if (fetching) "جارٍ المحاولة..." else "إعادة المحاولة", 12f, 700, Color.White, lh = 1.3333f) }
                }
                is SmmState.Data -> {
                    val (featured, extra) = remember(s.list) { computeSmm2(s.list) }
                    if (featured.isEmpty()) {
                        Box(
                            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp).fillMaxWidth()
                                .background(Tw.pink50, RoundedCornerShape(16.dp)).padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { T("الخدمات قيد الإضافة قريباً", 12f, 400, Tw.pink600, lh = 1.3333f) }
                    } else {
                        CardGrid(
                            items = featured, extraItems = extra, showMore = extra.isNotEmpty(),
                            expanded = expanded, onToggleMore = { expanded = !expanded },
                            maintenance = maintenance, onNavigate = onNavigate
                        )
                    }
                }
            }

            WhyUs()
            AboutAccordion()
            FollowSection()
            FooterBlock()
        }
        BottomNav("/", onNavigate, Modifier.align(Alignment.BottomCenter))
    }
}

private fun computeSmm2(data: List<Smm2Platform>): Pair<List<ServiceItem>, List<ServiceItem>> {
    val list = data.filter { it.slug !in SMM1_ONLY_PROVIDER_SLUGS }
    val bySlug = list.associateBy { it.slug }
    fun toItem(p: Smm2Platform) = ServiceItem(
        name = p.name, hint = p.hint, slug = "smm2-${p.slug}", href = "/social2/${p.slug}",
        logo = "social2/logos/${p.slug}.png", iconName = null, brandColor = null
    )
    val priority = SMM2_PRIORITY_SLUGS.mapNotNull { bySlug[it]?.let(::toItem) }
    val previous = SMM2_ORIGINAL_SLUGS.mapNotNull { o ->
        val orig = SOCIAL_FEATURED.find { it.slug == o }
        if (bySlug[o] != null && orig != null) orig.copy(slug = "smm2-$o", href = "/social2/$o") else null
    }
    val placed = (SMM2_PRIORITY_SLUGS + SMM2_ORIGINAL_SLUGS).toSet()
    val extra = list.filter { it.slug !in placed }.map(::toItem)
    val featured = priority + previous
    if (featured.isEmpty()) return extra.take(4) to extra.drop(4)
    return featured to extra
}

@Composable
private fun SkeletonGrid() {
    val inf = rememberInfiniteTransition(label = "pulse")
    val a by inf.animateFloat(1f, 0.5f, infiniteRepeatable(keyframes { durationMillis = 2000; 1f at 0; 0.5f at 1000; 1f at 2000 }), label = "a")
    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        for (r in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (c in 0 until 2) Box(
                Modifier.weight(1f).aspectRatio(1f).alpha(a).background(Tw.pink100.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            )
        }
    }
}

@Composable
private fun HomeHeader(onNavigate: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().background(cssGrad(GDir.L, Tw.pink700, Tw.rose700, Tw.pink800))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.pressable(0.95f) { onNavigate("/") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.cssShadow(0f, 10f, 3f, Color.White.copy(alpha = 0.40f), 12f)) {
                    AsyncImage(
                        model = "file:///android_asset/icon-192.png", contentDescription = "Ovelin",
                        contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Column {
                    T("PREMIUM", 8.5f, 600, Color.White.copy(alpha = 0.8f), lh = 1f, spacing = 0.2f)
                    T("OVELIN MALL", 16f, 900, lh = 1f, spacing = -0.025f, brush = cssGrad(GDir.R, Color.White, Tw.pink100, Color.White))
                }
            }
            Box(
                Modifier.pressable(0.95f) { onNavigate("/login") }
                    .cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 100f)
                    .background(Color.White, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
            ) { T("تسجيل دخول", 11f, 800, Tw.pink700) }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp)
                .background(cssGrad(GDir.R, Color.Transparent, Color.White.copy(alpha = 0.4f), Color.Transparent))
        )
    }
}

@Composable
private fun WelcomeCard(stats: Result<Stats>?, onNavigate: (String) -> Unit) {
    fun n(pick: (Stats) -> Long): String =
        if (stats == null) "…" else stats.fold({ fmt(pick(it)) }, { "—" })
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)) {
        Box(
            Modifier.fillMaxWidth().glowRect(
                cssGrad(GDir.TR, Tw.pink400.copy(alpha = 0.4f), Tw.rose300.copy(alpha = 0.3f), Tw.pink500.copy(alpha = 0.4f)), 4f, 28f, 12f
            )
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .cssShadow(20f, 45f, -15f, Color(0xFFBE185D).copy(alpha = 0.45f), 24f)
                    .background(Color.White, shape).border(2.5.dp, Tw.pink200, shape)
            ) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(12.dp).size(32.dp)
                        .background(cssGrad(GDir.BR, Tw.pink100, Tw.rose100), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Lucide("sparkles", 16.dp, Tw.pink600) }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(12.dp).size(32.dp)
                        .background(cssGrad(GDir.BR, Tw.rose100, Tw.pink100), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Lucide("crown", 16.dp, Tw.rose600) }
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        Modifier.background(cssGrad(GDir.L, Tw.pink100, Tw.rose100), CircleShape)
                            .border(1.dp, Tw.pink300, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Lucide("star", 12.dp, Tw.pink600, fill = Tw.pink600)
                        T("متجر فاخر للخدمات الرقمية", 10.5f, 800, Tw.pink800)
                    }
                    Spacer(Modifier.height(12.dp))
                    TA(
                        buildAnnotatedString {
                            append("مرحباً بك في\u2005")
                            withStyle(SpanStyle(brush = cssGrad(GDir.L, Tw.pink600, Tw.rose600, Tw.pink700))) { append("OVELIN MALL") }
                            append("\u2005")
                        },
                        24f, 900, Tw.pink900, Modifier.fillMaxWidth(), lh = 1.25f, align = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    val num = SpanStyle(fontWeight = FontWeight.Black, color = Tw.rose600)
                    TA(
                        buildAnnotatedString {
                            append("خدمات رشق متنوعة عبر ")
                            withStyle(num) { append("\u2066" + n { it.platformCount } + "\u2069") }
                            append(" منصة وتضم ")
                            withStyle(num) { append("\u2066" + n { it.serviceCount } + "\u2069") }
                            append(" خدمة لزيادة المتابعين والتفاعل والمشاهدات على منصات التواصل الاجتماعي. أُنجز ")
                            withStyle(num) { append("\u2066" + n { it.completedOrderCount } + "\u2069") }
                            append(" طلب مكتمل، بطلب سهل وتسليم سريع.")
                        },
                        13f, 400, Tw.pink900.copy(alpha = 0.75f), Modifier.widthIn(max = 448.dp), lh = 1.625f, align = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.pressable(0.95f) { onNavigate("/posts") }
                            .cssShadow(10f, 25f, -8f, Color(0xFFBE185D).copy(alpha = 0.6f), 100f)
                            .background(cssGrad(GDir.L, Tw.pink600, Tw.rose600), CircleShape)
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        T("تصفح المنشورات", 13f, 800, Color.White)
                        Lucide("arrow-left", 16.dp, Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSearchBar() {
    var query by remember { mutableStateOf("") }
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().cssShadow(0f, 18f, 4f, Tw.pink500.copy(alpha = 0.18f), 16f))
        Row(
            Modifier.fillMaxWidth().fancyCard(16f).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.background(cssGrad(GDir.BR, Tw.pink600, Tw.rose700), RoundedCornerShape(12.dp)).padding(6.dp)) {
                Lucide("search", 16.dp, Color.White)
            }
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                textStyle = tstyle(13f, 600, Tw.pink800, 1.5f, TextAlign.Start, 0f, false, null, null),
                cursorBrush = SolidColor(Tw.pink800), modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) T("ابحث عن أي خدمة...", 13f, 600, Tw.pink400)
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                Box(
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { query = "" }
                        .background(Tw.pink100, CircleShape).padding(4.dp)
                ) { Lucide("x", 14.dp, Tw.pink500) }
            } else {
                Box(Modifier.background(Tw.pink100, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    T("+500", 10f, 700, Tw.pink700)
                }
            }
        }
    }
}

@Composable
private fun HeroBlock(onNavigate: (String) -> Unit) {
    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        val shape = RoundedCornerShape(24.dp)
        Box(
            Modifier.fillMaxWidth()
                .cssShadow(20f, 45f, -12f, Color(0xFFBE185D).copy(alpha = 0.55f), 24f)
                .clip(shape).background(cssGrad(GDir.BR, Tw.pink600, Tw.rose600, Tw.pink700))
        ) {
            Box(Modifier.align(Alignment.TopEnd).absoluteOffset(x = (-40).dp, y = (-40).dp).size(160.dp).orb(Color(0xFFFDA4AF).copy(alpha = 0.35f)))
            Box(Modifier.align(Alignment.BottomStart).absoluteOffset(x = 40.dp, y = 40.dp).size(160.dp).orb(Color(0xFFFB7185).copy(alpha = 0.28f)))
            Column(Modifier.padding(12.dp)) {
                InlineCarousel(onNavigate)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("globe", "١٩٥", "دولة نخدمها", Modifier.weight(1f))
                    StatCard("zap", "٥", "دقائق للتسليم", Modifier.weight(1f))
                    StatCard("star", "٤٫٩", "تقييم من 5", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatCard(icon: String, value: String, label: String, modifier: Modifier) {
    Column(modifier.background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(12.dp)) {
        Lucide(icon, 20.dp, Color.White.copy(alpha = 0.9f))
        Spacer(Modifier.height(6.dp))
        T(value, 20f, 800, Color.White, lh = 1.4f)
        T(label, 11f, 400, Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun InlineCarousel(onNavigate: (String) -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var releaseTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(paused) {
        if (!paused) while (true) { delay(7000); index = (index + 1) % HERO_SLIDES.size }
    }
    LaunchedEffect(releaseTick) { if (releaseTick > 0) { delay(2000); paused = false } }
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().height(150.dp).clip(shape).border(1.dp, Color.White.copy(alpha = 0.3f), shape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        when (e.type) {
                            PointerEventType.Press -> paused = true
                            PointerEventType.Release -> releaseTick++
                            else -> {}
                        }
                    }
                }
            }
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                fadeIn(tween(250, delayMillis = 250, easing = LinearEasing)) togetherWith fadeOut(tween(250, easing = LinearEasing))
            },
            modifier = Modifier.fillMaxSize(), label = "hero"
        ) { i ->
            val s = HERO_SLIDES[i]
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = "file:///android_asset/${s.image}", contentDescription = s.title,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, Tw.pink950.copy(alpha = 0.85f), Tw.pink900.copy(alpha = 0.30f), Color.Transparent)))
                Box(Modifier.fillMaxSize().background(cssGrad(GDir.L, Tw.pink950.copy(alpha = 0.55f), Color.Transparent, Color.Transparent)))
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.background(Color.White.copy(alpha = 0.30f), CircleShape).border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Lucide(s.icon, 10.dp, Color.White)
                            T(s.badge, 9.5f, 800, Color.White)
                        }
                        Row(
                            Modifier.background(Color.White.copy(alpha = 0.25f), CircleShape).border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Lucide("heart", 10.dp, Tw.rose200, fill = Tw.rose200)
                            T(s.thanks, 9.5f, 700, Color.White)
                        }
                    }
                    Column {
                        T(s.title, 15f, 900, Color.White, lh = 1.25f, shadow = Shadow(Color.Black.copy(alpha = 0.15f), Offset(0f, 4f), 4f))
                        T(s.sub, 11f, 600, Color.White.copy(alpha = 0.95f), Modifier.padding(top = 2.dp), shadow = DropShadowSm)
                        Row(
                            Modifier.padding(top = 6.dp).pressable(0.95f) { onNavigate(s.href) }
                                .cssShadow(1f, 3f, 0f, Color.Black.copy(alpha = 0.1f), 100f)
                                .background(Color.White, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            T(s.cta, 10.5f, 800, Tw.pink700)
                            Lucide("arrow-left", 12.dp, Tw.pink700)
                        }
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            for (i in HERO_SLIDES.indices) {
                val active = i == index
                val w by animateDpAsState(if (active) 20.dp else 6.dp, tween(500), label = "dot")
                Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { index = i }.padding(4.dp)) {
                    Box(
                        Modifier.height(3.dp).width(w)
                            .then(if (active) Modifier.cssShadow(0f, 8f, 0f, Color.White.copy(alpha = 0.8f), 100f) else Modifier)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturesStrip() {
    Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Row(Modifier.fillMaxWidth().fancyCard(16f).padding(12.dp)) {
            val items = listOf(
                Triple("zap", "تسليم فوري", Tw.pink500),
                Triple("shield-check", "ضمان كامل", Tw.rose500),
                Triple("award", "أرخص الأسعار", Tw.pink500)
            )
            items.forEachIndexed { i, (icon, label, col) ->
                Box(
                    Modifier.weight(1f)
                        .then(if (i > 0) Modifier.drawBehind {
                            drawLine(Tw.pink100, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx())
                        } else Modifier)
                        .padding(horizontal = 8.dp)
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Lucide(icon, 20.dp, col)
                        Spacer(Modifier.height(4.dp))
                        T(label, 11f, 700, Tw.pink900, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(cssGrad(GDir.R, Color.Transparent, Tw.pink400.copy(alpha = 0.7f), Color.Transparent)))
        Row(
            Modifier.cssShadow(10f, 25f, -8f, Color(0xFFBE185D).copy(alpha = 0.55f), 100f)
                .background(cssGrad(GDir.R, Tw.pink600, Tw.rose600, Tw.pink700), CircleShape)
                .border(1.dp, Color.White, CircleShape)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Lucide("sparkles", 14.dp, Color.White)
            T(title, 14f, 900, Color.White, lh = 1.4286f, spacing = 0.025f)
            Lucide("sparkles", 14.dp, Color.White)
        }
    }
}

@Composable
private fun WhyUs() {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
        T("لماذا OVELIN MALL؟", 18f, 800, Tw.pink900, Modifier.padding(bottom = 12.dp), lh = 1.5556f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = listOf(
                Triple("zap", "تنفيذ خلال دقائق", "معظم الطلبات تُنفّذ خلال أقل من ساعة"),
                Triple("shield-check", "خدمات آمنة 100%", "لا نطلب كلمات سر، فقط رابط حسابك"),
                Triple("award", "أسعار منافسة", "تخفيضات حصرية لكل أعضائنا")
            )
            for ((icon, title, desc) in rows) {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.fillMaxWidth().cssShadow(12f, 28f, -16f, Color(0xFFBE185D).copy(alpha = 0.50f), 16f)
                        .clip(shape).background(Color.White.copy(alpha = 0.95f)).border(1.dp, Tw.pink100, shape).padding(12.dp)
                ) {
                    Box(
                        Modifier.fillMaxWidth().background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), RoundedCornerShape(12.dp)).padding(10.dp)
                    ) { Lucide(icon, 20.dp, Color.White) }
                    T(title, 14f, 700, Tw.pink900, lh = 1.4286f)
                    T(desc, 11f, 400, MutedFg)
                }
            }
        }
    }
}

@Composable
private fun AboutAccordion() {
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, tween(250), label = "chev")
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        val bShape = RoundedCornerShape(16.dp)
        Row(
            Modifier.fillMaxWidth()
                .cssShadow(12f, 28f, -16f, Color(0xFFBE185D).copy(alpha = 0.48f), 16f)
                .clip(bShape)
                .background(cssGrad(GDir.L, Color.White, Color.White, Tw.rose50.copy(alpha = 0.7f)))
                .border(1.dp, Tw.pink100, bShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = !open }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(28.dp).background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) { Lucide("sparkles", 14.dp, Color.White) }
                T("من نحن؟", 14f, 800, Tw.pink900, lh = 1.4286f)
            }
            Box(Modifier.rotate(rot)) { Lucide("chevron-down", 16.dp, Tw.pink500) }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(350, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + fadeIn(tween(350)),
            exit = shrinkVertically(tween(350, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + fadeOut(tween(350))
        ) {
            val cShape = RoundedCornerShape(24.dp)
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(cShape).border(1.dp, Tw.pink100, cShape)) {
                Box(
                    Modifier.fillMaxWidth()
                        .background(cssGradDeg(145f, listOf(0f to Color(0xFFF43F5E), 0.55f to Color(0xFFE11D48), 1f to Color(0xFFBE123C))))
                ) {
                    Box(Modifier.matchParentSize().drawBehind {
                        val step = 14.dp.toPx()
                        var y = step / 2
                        while (y < size.height) {
                            var x = step / 2
                            while (x < size.width) { drawCircle(Color.White.copy(alpha = 0.07f), 1.dp.toPx(), Offset(x, y)); x += step }
                            y += step
                        }
                    })
                    Box(Modifier.align(Alignment.TopStart).absoluteOffset(x = 32.dp, y = (-32).dp).size(112.dp).orb(Color.White.copy(alpha = 0.12f)))
                    TA(
                        buildAnnotatedString {
                            append("نُعيد تعريف تجربة الشراء الرقمي في السودان والعالم العربي. منصة مبنية على أسس التكنولوجيا المتقدمة، تجمع بين سرعة التنفيذ الفوري وأمان من مستوى المؤسسات — كل ذلك بأسعار تُحدّ المنافسين.")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(" لأنك تستحق أفضل تجربة دون أي تنازلات.") }
                        },
                        13f, 500, Color.White.copy(alpha = 0.95f), Modifier.padding(20.dp), lh = 1.625f
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Tw.pink100))
                Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.6f)).padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        Box(Modifier.size(24.dp).background(cssGrad(GDir.BR, Tw.pink400, Tw.pink500), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                            Lucide("sparkles", 12.dp, Color.White)
                        }
                        T("رسالتنا", 14f, 800, Tw.pink900, lh = 1.4286f)
                    }
                    T(
                        "نؤمن أن الخدمات الرقمية يجب أن تكون في متناول الجميع — سريعة، آمنة، وبسعر عادل. لذلك بنينا منصة لا تُقارَن، تعمل على مدار الساعة، مدعومة بفريق بشري متخصص وأنظمة ذكاء اصطناعي للرصد والتنفيذ الفوري.",
                        12f, 500, Tw.pink900.copy(alpha = 0.8f), lh = 1.625f
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Tw.pink100))
                Box(Modifier.fillMaxWidth().background(Color.White)) {
                    T("\"", 48f, 900, Tw.pink100, Modifier.align(Alignment.TopStart).padding(top = 8.dp, start = 16.dp), lh = 1f)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            Box(Modifier.size(24.dp).background(cssGrad(GDir.BR, Tw.amber400, Tw.orange500), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                Lucide("crown", 12.dp, Color.White)
                            }
                            T("كلمة المؤسس", 14f, 800, Tw.pink900, lh = 1.4286f)
                        }
                        T(
                            "\"بنيت أوفلين مول من الصفر بهدف واحد: أن يحصل كل شخص في السودان والعالم العربي على الخدمات الرقمية التي يستحقها بنفس جودة العالم، بأسعار تُناسب جيبه. هذه ليست مجرد منصة — هي وعد يومي نلتزم به مع كل عميل.\"",
                            12f, 500, Tw.pink900.copy(alpha = 0.75f), lh = 1.625f, italic = true
                        )
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(28.dp).background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), CircleShape), contentAlignment = Alignment.Center) {
                                T("O", 12f, 900, Color.White, lh = 1.3333f)
                            }
                            Column {
                                T("فريق Ovelin Mall", 11f, 800, Tw.pink900)
                                T("المؤسسون • ٢٠٢٤", 9f, 400, Tw.pink400)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowSection() {
    val uri = LocalUriHandler.current
    val sShape = RoundedCornerShape(28.dp)
    val inf = rememberInfiniteTransition(label = "orb")
    val k by inf.animateFloat(0f, 1f, infiniteRepeatable(keyframes { durationMillis = 6000; 0f at 0; 1f at 3000; 0f at 6000 }), label = "k")
    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 16.dp)) {
        Box(
            Modifier.fillMaxWidth()
                .cssShadow(22f, 55f, -25f, Color(0xFF961441).copy(alpha = 0.28f), 28f)
                .clip(sShape)
                .background(cssGrad(GDir.BR, Color.White, Tw.rose50.copy(alpha = 0.7f), Color.White))
                .border(1.dp, Tw.rose100, sShape)
        ) {
            Box(
                Modifier.align(Alignment.TopEnd).absoluteOffset(x = (-64).dp, y = (-64).dp).size(192.dp)
                    .graphicsLayer { val s = 0.92f + 0.20f * k; scaleX = s; scaleY = s; alpha = 0.48f + 0.30f * k }
                    .orb(Color(0xFFE11D66).copy(alpha = 0.20f))
            )
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            Modifier.padding(bottom = 8.dp)
                                .cssShadow(1f, 2f, 0f, Color.Black.copy(alpha = 0.05f), 100f)
                                .background(Color.White.copy(alpha = 0.9f), CircleShape).border(1.dp, Tw.pink100, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Lucide("sparkles", 14.dp, Tw.pink700)
                            T("قنواتنا الرسمية", 10f, 900, Tw.pink700)
                        }
                        T("تابع OVELIN MALL", 20f, 900, Tw.pink950, lh = 1.4f, spacing = -0.025f)
                        T("العروض والخدمات الجديدة تصلك أولاً", 11f, 600, Tw.slate500, Modifier.padding(top = 4.dp))
                    }
                    Box(
                        Modifier.size(48.dp).cssShadow(8f, 22f, 0f, Color(0xFFBE185D).copy(alpha = 0.12f), 16f)
                            .background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Tw.pink100, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) { Lucide("heart", 20.dp, Tw.pink600) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val links = FollowData.links
                    for (rowIdx in 0 until 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (c in 0 until 2) FollowCard(links[rowIdx * 2 + c], Modifier.weight(1f)) { uri.openUri(links[rowIdx * 2 + c].href) }
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        FollowCard(links[4], Modifier.fillMaxWidth(0.5f)) { uri.openUri(links[4].href) }
                    }
                }
                T("حسابات OVELIN MALL الرسمية", 10f, 500, Tw.slate400, Modifier.fillMaxWidth().padding(top = 16.dp), align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun FollowCard(l: SocialLink, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val grad = cssGradDeg(135f, l.stops)
    Box(
        modifier.heightIn(min = 132.dp).pressable(0.98f, onClick)
            .cssShadow(12f, 28f, 0f, Color(0xFF690F2E).copy(alpha = 0.09f), 26f)
            .clip(shape).background(Color.White.copy(alpha = 0.95f)).border(1.dp, l.border, shape)
    ) {
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 16.dp).height(3.dp)
                .alpha(0.8f).background(grad, RoundedCornerShape(bottomStart = 100.dp, bottomEnd = 100.dp))
        )
        Box(Modifier.align(Alignment.BottomEnd).absoluteOffset(x = (-24).dp, y = 32.dp).size(80.dp).orb(l.color.copy(alpha = 0.10f)))
        Box(
            Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).background(Tw.rose50, CircleShape),
            contentAlignment = Alignment.Center
        ) { T("↗", 12f, 900, Tw.pink700, lh = 1f) }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Box(Modifier.size(68.dp).background(grad, HexShape).padding(3.dp)) {
                Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.95f), HexShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(48.dp).background(grad, HexShape), contentAlignment = Alignment.Center) {
                        BrandIcon(l.iconPath, 24.dp, Color.White)
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                T(l.name, 11f, 900, Tw.slate900, maxLines = 1, align = TextAlign.Center)
                T(l.note, 9f, 600, Tw.slate500, Modifier.padding(top = 4.dp), maxLines = 1, align = TextAlign.Center)
            }
        }
    }
}
