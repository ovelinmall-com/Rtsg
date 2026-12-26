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

internal fun assetUrl(path: String) = "file:///android_asset/$path"

private val DropShadowLg = Shadow(Color.Black.copy(alpha = 0.15f), Offset(0f, 4f), 4f)
private val DropShadowSm = Shadow(Color.Black.copy(alpha = 0.1f), Offset(0f, 1f), 2f)

/** ServiceCard — same look as the "recently added" product card: square art, heart, badge, title, chip, footer */
@Composable
fun ServiceCard(item: ServiceItem, tag: String, tagIcon: String, inMaintenance: Boolean, onNavigate: (String) -> Unit) {
    var showModal by remember { mutableStateOf(false) }
    var liked by remember { mutableStateOf(false) }
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.97f else 1f, tween(150), label = "sc")
    val boxShape = RoundedCornerShape(28.dp)
    val gold = Color(0xFFD9A61A)

    Column(
        Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .cssShadow(8f, 24f, -4f, Color.Black.copy(alpha = 0.40f), 28f)
            .clip(boxShape)
            .background(Th.Surface)
            .border(1.dp, Th.SurfaceLine, boxShape)
            .clickable(interactionSource = src, indication = null) {
                if (inMaintenance) showModal = true else onNavigate(item.href)
            }
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .background(cssGrad(GDir.BR, item.gradient))
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = maxWidth
                if (item.bgImage != null) {
                    AsyncImage(
                        model = assetUrl(item.bgImage),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (item.brandIconPath != null && item.brandColor != null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        BrandIcon(item.brandIconPath, w * 0.6f, item.brandColor.copy(alpha = 0.38f))
                    }
                }
                // badge (top-right) — gold pill like "مميز"
                Row(
                    Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp)
                        .background(gold, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Lucide(tagIcon, 13.dp, Color.White)
                    T(tag, 11f, 800, Color.White, maxLines = 1)
                }
                // heart (top-left) — dark translucent circle
                Box(
                    Modifier.align(Alignment.TopStart).padding(top = 10.dp, start = 10.dp)
                        .size(34.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { liked = !liked },
                    contentAlignment = Alignment.Center
                ) {
                    Lucide("heart", 17.dp, if (liked) Th.Pink else Color.White.copy(alpha = 0.85f), fill = if (liked) Th.Pink else null)
                }
                if (inMaintenance) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)))
                        Box(
                            Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) { T("تحت الصيانة", 11f, 900, Color.White) }
                    }
                }
            }
        }
        // body
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            T(item.name, 14f, 700, Th.OnSurfaceSoft, Modifier.fillMaxWidth(), lh = 1.45f, maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.background(Color(0xFF302F55), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) { T(item.hint, 11f, 600, Color(0xFFE08CF0), maxLines = 1) }
            Spacer(Modifier.height(14.dp))
            T("يبدأ من", 10.5f, 500, Th.OnSurfaceMuted)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                T("0,000", 20f, 800, Th.Pink)   // TODO: ربط السعر بالسيرفر
                T("ج.س.", 11f, 500, Th.OnSurfaceMuted, Modifier.padding(bottom = 3.dp))
            }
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
        Modifier.fillMaxWidth().aspectRatio(0.56f)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .cssShadow(4f, 6f, -1f, Color.Black.copy(alpha = 0.1f), 24f)
            .clip(shape)
            .background(Th.Surface)
            .drawBehind {
                val sw = 2.dp.toPx()
                drawRoundRect(
                    color = Th.Pink.copy(alpha = 0.65f), topLeft = Offset(sw / 2, sw / 2),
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
                    .background(Th.Pink, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) { Lucide("chevron-down", 24.dp, Color.White) }
            Spacer(Modifier.height(6.dp))
            T("عرض المزيد", 13f, 800, Th.OnSurface)
            Spacer(Modifier.height(2.dp))
            T("اكتشف الكل", 10.5f, 400, Th.OnSurfaceMuted)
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
                            0 -> ServiceCard(cell.item!!, tag, tagIcon, maintenance[cell.item.slug] ?: false, onNavigate)
                            1 -> {
                                var shown by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) { shown = true }
                                val enterAlpha by animateFloatAsState(
                                    if (shown) 1f else 0f, tween(200, delayMillis = cell.idx * 40), label = "cardAlpha")
                                val enterScale by animateFloatAsState(
                                    if (shown) 1f else 0.88f, tween(200, delayMillis = cell.idx * 40), label = "cardScale")
                                Box(Modifier.graphicsLayer { alpha = enterAlpha; scaleX = enterScale; scaleY = enterScale }) {
                                    ServiceCard(cell.item!!, tag, tagIcon, maintenance[cell.item.slug] ?: false, onNavigate)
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
                        14f, 700, Th.OnSurface, Modifier.fillMaxWidth(), lh = 1.625f, align = TextAlign.Center
                    )
                    val rowShape = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().background(Th.PinkTint, rowShape).border(1.dp, Th.SurfaceLine, rowShape).padding(14.dp),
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
                                        .background(Th.Pink, CircleShape)
                                )
                            }
                        }
                        T("جارٍ العمل على إعادة الخدمة...", 12f, 700, Th.OnSurfaceSoft, lh = 1.3333f)
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.background(Th.PinkTint, CircleShape).border(1.dp, Th.Pink.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Lucide("sparkles", 12.dp, Th.Pink)
                            T("ستعود الخدمة قريباً بإذن الله", 12f, 800, Th.Pink, lh = 1.3333f)
                        }
                    }
                    val btnShape = RoundedCornerShape(16.dp)
                    Box(
                        Modifier.fillMaxWidth().pressable(0.97f, onClose)
                            .clip(btnShape).background(rubyBrush(GDir.R))
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { T("حسناً، سأعود لاحقاً", 14f, 800, Color.White, lh = 1.4286f) }
                }
            }
        }
    }
}
