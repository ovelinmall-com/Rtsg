package com.ovelinmall.nativeapp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity

val PrimaryPink = Color.hsl(347f, 0.77f, 0.50f) // brand red (#e11d48), was --primary hot pink

private fun assetUrl(path: String) = "file:///android_asset/$path"

private val DropShadowLg = Shadow(Color.Black.copy(alpha = 0.15f), Offset(0f, 4f), 4f)
private val DropShadowSm = Shadow(Color.Black.copy(alpha = 0.1f), Offset(0f, 1f), 2f)

/** ServiceCard of home.tsx — game / subscription variant (full-bleed photo, pink vignette, tag pill) */
@Composable
fun ServiceCard(item: ServiceItem, tag: String, tagIcon: String, inMaintenance: Boolean, onNavigate: (String) -> Unit, appearDelay: Int = 0) {
    var showModal by remember { mutableStateOf(false) }
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.96f else 1f, tween(150), label = "sc")
    val ty by animateFloatAsState(if (pressed) -4f else 0f, tween(150), label = "ty")
    val boxShape = RoundedCornerShape(24.dp)
    val zoom by animateFloatAsState(if (pressed) 1.07f else 1f, tween(250), label = "zoom")
    // light glint: plays once when the card first scrolls into view, and again on press
    val screenH = LocalConfiguration.current.screenHeightDp * LocalDensity.current.density
    var seen by remember { mutableStateOf(false) }
    val glint = remember { Animatable(0f) }
    LaunchedEffect(seen) { if (seen) { delay(appearDelay.toLong()); glint.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) } }
    LaunchedEffect(pressed) { if (pressed) { glint.snapTo(0f); glint.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) } }

    Column(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { c -> if (!seen && c.isAttached && c.positionInWindow().y < screenH * 0.9f) seen = true }
            .graphicsLayer { scaleX = sc; scaleY = sc; translationY = ty * density }
            .cssShadow(6f, 18f, -2f, Th.Ruby.copy(alpha = 0.40f), 24f)
            .clip(boxShape)
            .background(PanelBrush)
            .border(1.5.dp, cssGradDeg(135f, listOf(0f to Th.RubyIcon, 0.30f to Th.Ruby, 0.65f to Th.RubyDeep, 1f to Th.RubyIcon)), boxShape)
            .clickable(interactionSource = src, indication = null) {
                if (inMaintenance) showModal = true else onNavigate(item.href)
            }
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(3f / 4f)
                .background(cssGrad(GDir.BR, item.gradient))
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = maxWidth
                if (item.bgImage != null) {
                    AsyncImage(
                        model = assetUrl(item.bgImage),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
                    )
                    // pink vignette: radial-gradient(ellipse at 50% 50%, transparent 38%, ... 100%)
                    Box(
                        Modifier.fillMaxSize().drawBehind {
                            val cw = size.width
                            val ch = size.height
                            val pink = Color(0xFFC2173F)
                            val rose = Color(0xFF9E1236)
                            val deep = Color(0xFF5A081F)
                            withTransform({ scale(1f, ch / cw, Offset(cw / 2f, ch / 2f)) }) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        0.38f to pink.copy(alpha = 0f),
                                        0.65f to pink.copy(alpha = 0.13f),
                                        0.88f to rose.copy(alpha = 0.32f),
                                        1f to deep.copy(alpha = 0.48f),
                                        center = Offset(cw / 2f, ch / 2f),
                                        radius = cw * 0.70710678f
                                    ),
                                    topLeft = Offset(0f, ch / 2f - cw / 2f),
                                    size = Size(cw, cw)
                                )
                            }
                        }
                    )
                } else if (item.brandIconPath != null && item.brandColor != null) {
                    Box(Modifier.fillMaxSize().absoluteOffset(y = (-12).dp), contentAlignment = Alignment.Center) {
                        BrandIcon(item.brandIconPath, w * 0.75f, item.brandColor.copy(alpha = 0.38f))
                    }
                }
                // bottom gradient for legibility
                Box(Modifier.fillMaxSize().background(cssGrad(GDir.T, Color.Black.copy(alpha = 0.75f), Color.Black.copy(alpha = 0.10f), Color.Transparent)))
                // light glint sweeping across the photo (right -> left)
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val p = glint.value
                        if (p > 0f && p < 1f) {
                            val gw = size.width
                            val gh = size.height
                            val band = gw * 0.55f
                            val x = (1f - p) * (gw + band) - band
                            drawRect(
                                Brush.linearGradient(
                                    0f to Color.White.copy(alpha = 0f),
                                    0.5f to Color.White.copy(alpha = 0.26f),
                                    1f to Color.White.copy(alpha = 0f),
                                    start = Offset(x, 0f), end = Offset(x + band, gh * 0.6f)
                                )
                            )
                        }
                    }
                )
                // OVELIN MALL (top-2 left-2)
                T("OVELIN MALL", 8.5f, 900, Color.White.copy(alpha = 0.6f), Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp), spacing = 0.2f, shadow = DropShadowSm)
                // tag pill (top-2 right-2)
                Row(
                    Modifier.align(Alignment.TopStart).padding(top = 8.dp, start = 8.dp)
                        .background(Color.White.copy(alpha = 0.25f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Lucide(tagIcon, 12.dp, Color.White)
                    T(tag, 10f, 700, Color.White)
                }
                // frosted-glass info bar (name + hint + arrow)
                val barShape = RoundedCornerShape(16.dp)
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp)
                        .clip(barShape)
                        .background(cssGradDeg(180f, listOf(0f to Th.PanelTop.copy(alpha = 0.62f), 1f to Th.PanelBottom.copy(alpha = 0.82f))))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), barShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        T(item.name, 14f, 800, Color.White, lh = 1.25f, maxLines = 1)
                        T(item.hint, 10.5f, 600, Th.TextSoft, Modifier.padding(top = 2.dp), maxLines = 1)
                    }
                    Box(Modifier.clip(CircleShape).background(rubyBrush(GDir.BR)).gloss().padding(5.dp)) {
                        Lucide("arrow-left", 12.dp, Color.White)
                    }
                }
                if (inMaintenance) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                                T("🔧", 40f, 400, Color.Unspecified, Modifier.rotate(-45f), lh = 1f)
                                T("🪛", 36f, 400, Color.Unspecified, Modifier.rotate(45f), lh = 1f)
                            }
                            Box(
                                Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) { T("تحت الصيانة", 10f, 900, Color.White, spacing = 0.14f) }
                        }
                    }
                }
            }
        }
        // white rating strip
        Box(Modifier.fillMaxWidth().height(1.dp).background(Th.Border.copy(alpha = 0.55f)))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StarRating(4.5f)
                T("4.5 من 5", 9f, 500, Th.TextMuted)
            }
            Box(
                Modifier.cssShadow(4f, 6f, -1f, Color.Black.copy(alpha = 0.1f), 100f)
                    .clip(CircleShape).background(rubyBrush(GDir.BR)).gloss().padding(6.dp)
            ) { Lucide("arrow-left", 12.dp, Color.White) }
        }
    }
    if (showModal) MaintenanceModal(item.name) { showModal = false }
}

/** MoreCard (onClick variant: ChevronDown) */
@Composable
fun MoreCard(onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.96f else 1f, tween(150), label = "more")
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(3f / 4f)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .cssShadow(4f, 6f, -1f, Color.Black.copy(alpha = 0.1f), 24f)
            .clip(shape)
            .background(PanelBrush)
            .drawBehind {
                val sw = 2.dp.toPx()
                drawRoundRect(
                    color = Th.Ruby, topLeft = Offset(sw / 2, sw / 2),
                    size = Size(size.width - sw, size.height - sw), cornerRadius = CornerRadius(24.dp.toPx() - sw / 2),
                    style = Stroke(width = sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())))
                )
            }
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(48.dp).cssShadow(4f, 6f, -1f, Color.Black.copy(alpha = 0.1f), 16f)
                    .clip(RoundedCornerShape(16.dp)).background(rubyBrush(GDir.BR)).gloss(),
                contentAlignment = Alignment.Center
            ) { Lucide("chevron-down", 24.dp, Color.White) }
            Spacer(Modifier.height(6.dp))
            T("عرض المزيد", 13f, 800, Th.Text)
            Spacer(Modifier.height(2.dp))
            T("اكتشف الكل", 10.5f, 400, Th.RubyIcon)
        }
    }
}

/** HorizontalRow: grid grid-cols-2 gap-4, px-5 pb-3 */
@Composable
fun CardGrid(
    items: List<ServiceItem>, extraItems: List<ServiceItem> = emptyList(),
    showMore: Boolean = false, expanded: Boolean = false, onToggleMore: () -> Unit = {},
    tag: String, tagIcon: String,
    maintenance: Map<String, Boolean>, onNavigate: (String) -> Unit
) {
    // cells: 0 = main card, 1 = extra card (animated), 2 = more card
    class Cell(val kind: Int, val item: ServiceItem?, val idx: Int)
    val cells = ArrayList<Cell>()
    items.forEachIndexed { i, it -> cells.add(Cell(0, it, i)) }
    if (expanded) extraItems.forEachIndexed { i, it -> cells.add(Cell(1, it, i)) }
    if (showMore && !expanded) cells.add(Cell(2, null, 0))

    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        for (row in cells.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (cell in row) {
                    Box(Modifier.weight(1f)) {
                        when (cell.kind) {
                            0 -> ServiceCard(cell.item!!, tag, tagIcon, maintenance[cell.item.slug] ?: false, onNavigate, (cell.idx % 6) * 70)
                            1 -> {
                                var shown by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) { shown = true }
                                val enterAlpha by animateFloatAsState(
                                    if (shown) 1f else 0f, tween(200, delayMillis = cell.idx * 40), label = "cardAlpha")
                                val enterScale by animateFloatAsState(
                                    if (shown) 1f else 0.88f, tween(200, delayMillis = cell.idx * 40), label = "cardScale")
                                Box(Modifier.graphicsLayer { alpha = enterAlpha; scaleX = enterScale; scaleY = enterScale }) {
                                    ServiceCard(cell.item!!, tag, tagIcon, maintenance[cell.item.slug] ?: false, onNavigate, (cell.idx % 6) * 70)
                                }
                            }
                            else -> MoreCard(onToggleMore)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** MaintenanceModal of home.tsx */
@Composable
fun MaintenanceModal(name: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(0xBF0F0519)) // rgba(15,5,25,.75)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val shape = RoundedCornerShape(32.dp)
            Column(
                Modifier.widthIn(max = 384.dp).fillMaxWidth()
                    .cssShadow(32f, 80f, -12f, Th.Ruby.copy(alpha = 0.6f), 32f)
                    .clip(shape)
                    .border(1.dp, Th.Border, shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            ) {
                // header
                Box(
                    Modifier.fillMaxWidth()
                        .background(cssGradDeg(145f, listOf(0f to Th.RubyLight, 0.5f to Th.Ruby, 1f to Th.RubyDeep)))
                ) {
                    Box(Modifier.align(Alignment.TopStart).absoluteOffset(x = 48.dp, y = (-48).dp).size(160.dp).orb(Color(0xFFFF4D6D).copy(alpha = 0.18f)))
                    Box(Modifier.align(Alignment.BottomEnd).absoluteOffset(x = (-40).dp, y = 40.dp).size(112.dp).orb(Color(0xFFFF4D6D).copy(alpha = 0.12f)))
                    // dot grid
                    Box(Modifier.matchParentSize().drawBehind {
                        val step = 14.dp.toPx()
                        var y = step / 2
                        while (y < size.height) {
                            var x = step / 2
                            while (x < size.width) { drawCircle(Color.White.copy(alpha = 0.07f), radius = 1.dp.toPx(), center = Offset(x, y)); x += step }
                            y += step
                        }
                    })
                    // close button (top-3.5 left-3.5)
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(14.dp).size(32.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) { Lucide("x", 16.dp, Color.White) }
                    Column(
                        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                            T("🔨", 38f, 400, Color.Unspecified, Modifier.rotate(-45f), lh = 1.5f)
                            T("🪛", 34f, 400, Color.Unspecified, Modifier.rotate(45f), lh = 1.5f)
                        }
                        Spacer(Modifier.height(16.dp))
                        T("الخدمة تحت الصيانة", 19.2f, 900, Color.White, lh = 1.25f, spacing = -0.025f, align = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.background(Color.Black.copy(alpha = 0.15f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Lucide("sparkles", 14.dp, Color.White)
                            T(name, 14f, 700, Color.White, lh = 1.4286f)
                        }
                    }
                }
                // body
                Column(Modifier.fillMaxWidth().background(PanelBrush).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    T(
                        "نعمل حالياً على تطوير وتحسين هذه الخدمة\nلنقدّم لك تجربة أفضل وأسرع",
                        14f, 700, Th.Text, Modifier.fillMaxWidth(), lh = 1.625f, align = TextAlign.Center
                    )
                    val rowShape = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().background(Th.RubyDeep.copy(alpha = 0.35f), rowShape).border(1.dp, Th.Border, rowShape).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            val inf = rememberInfiniteTransition(label = "dots")
                            for (i in 0 until 3) {
                                val v by inf.animateFloat(
                                    0f, 1f,
                                    infiniteRepeatable(
                                        keyframes { durationMillis = 1400; 0f at 0; 1f at 700; 0f at 1400 },
                                        initialStartOffset = StartOffset((i * 220))
                                    ), label = "dot$i"
                                )
                                Box(
                                    Modifier.size(8.dp)
                                        .graphicsLayer { val s = 0.7f + 0.45f * v; scaleX = s; scaleY = s; alpha = 0.3f + 0.7f * v }
                                        .background(Th.RubyIcon, CircleShape)
                                )
                            }
                        }
                        T("جارٍ العمل على إعادة الخدمة...", 12f, 700, Th.TextSoft, lh = 1.3333f)
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.background(Th.RubyDeep.copy(alpha = 0.5f), CircleShape).border(1.dp, Th.Border, CircleShape)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Lucide("sparkles", 12.dp, Th.RubyIcon)
                            T("ستعود الخدمة قريباً بإذن الله", 12f, 800, Th.RubyIcon, lh = 1.3333f)
                        }
                    }
                    val btnShape = RoundedCornerShape(16.dp)
                    Box(
                        Modifier.fillMaxWidth().pressable(0.97f, onClose)
                            .ruby(16f, GDir.BR)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { T("حسناً، سأعود لاحقاً", 14f, 800, Color.White, lh = 1.4286f) }
                }
            }
        }
    }
}
