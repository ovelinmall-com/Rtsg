package com.ovelinmall.nativeapp

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Process-level flag: the loading skeleton is shown only on a fresh app start, not when coming back to Home. */
object AppLaunch {
    @Volatile var homeRevealed = false
}

// Skeleton palette (tuned for the #03153D page background)
private val SkelBase = Color(0xFF93203F)
private val SkelHi = Color(0xFFB8415F)
private val SkelPanel = Color(0xFF6B001B)
private val SkelPanelBorder = Color(0xFF9C2B49)

val LocalShimmerPhase = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

/** Placeholder block with a light band sweeping across it (right -> left, like the RTL reading direction). */
@Composable
fun Modifier.skel(shape: Shape): Modifier {
    val phase = LocalShimmerPhase.current
    return this.clip(shape).drawBehind {
        val w = size.width
        val h = size.height
        drawRect(SkelBase)
        val cx = (1.3f - phase.value * 1.6f) * w
        drawRect(
            Brush.linearGradient(
                0f to SkelHi.copy(alpha = 0f),
                0.5f to SkelHi,
                1f to SkelHi.copy(alpha = 0f),
                start = Offset(cx - 0.35f * w, 0f),
                end = Offset(cx + 0.35f * w, h * 0.3f)
            )
        )
    }
}

@Composable
private fun Panel(modifier: Modifier, corner: Int, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(corner.dp)
    Box(modifier.background(SkelPanel, shape).border(1.dp, SkelPanelBorder, shape)) { content() }
}

/** Skeleton that mirrors the layout of HomeScreen (header, welcome card, search, hero, features, first cards). */
@Composable
fun HomeSkeleton() {
    val phase = rememberInfiniteTransition(label = "skel")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "p")
    CompositionLocalProvider(LocalShimmerPhase provides phase) {
        Column(Modifier.fillMaxSize().clipToBounds()) {
            // header: logo + two text bars, login pill
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(36.dp).skel(RoundedCornerShape(12.dp)))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.width(52.dp).height(8.dp).skel(CircleShape))
                        Box(Modifier.width(104.dp).height(14.dp).skel(CircleShape))
                    }
                }
                Box(Modifier.width(74.dp).height(24.dp).skel(CircleShape))
            }
            // welcome card
            Panel(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp).fillMaxWidth(), 24) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.width(170.dp).height(26.dp).skel(CircleShape))
                    Box(Modifier.width(230.dp).height(24.dp).skel(CircleShape))
                    Box(Modifier.width(170.dp).height(24.dp).skel(CircleShape))
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.width(150.dp).height(40.dp).skel(CircleShape))
                }
            }
            // search bar
            Panel(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), 16) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(28.dp).skel(RoundedCornerShape(12.dp)))
                    Box(Modifier.weight(1f).height(14.dp).skel(CircleShape))
                    Box(Modifier.width(40.dp).height(20.dp).skel(CircleShape))
                }
            }
            // hero block: carousel + 3 stat cards
            Panel(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth(), 24) {
                Column(Modifier.padding(12.dp)) {
                    Box(Modifier.fillMaxWidth().height(150.dp).skel(RoundedCornerShape(16.dp)))
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 0 until 3) Box(Modifier.weight(1f).height(78.dp).skel(RoundedCornerShape(16.dp)))
                    }
                }
            }
            // features strip
            Panel(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).fillMaxWidth(), 16) {
                Row(Modifier.fillMaxWidth().padding(12.dp)) {
                    for (i in 0 until 3) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(20.dp).skel(CircleShape))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(54.dp).height(10.dp).skel(CircleShape))
                    }
                }
            }
            // section title pill
            Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(210.dp).height(34.dp).skel(CircleShape))
            }
            // first row of cards (photo + rating strip)
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (i in 0 until 2) Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).skel(RoundedCornerShape(24.dp)))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(42.dp).skel(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)))
                }
            }
        }
    }
}

/**
 * Decode the images Home needs into Coil's memory cache at (about) the size they are displayed,
 * so they are ready when the skeleton fades out. (Full-size decoding would waste memory and cause hangs.)
 */
suspend fun preloadHomeImages(ctx: Context) = coroutineScope {
    val loader = ctx.imageLoader
    val dm = ctx.resources.displayMetrics
    val d = dm.density
    val cardW = ((dm.widthPixels - 56f * d) / 2f * 1.1f).toInt()
    val cardH = cardW * 4 / 3
    val heroW = ((dm.widthPixels - 56f * d) * 1.1f).toInt()
    val heroH = (150f * d * 1.1f).toInt()
    val jobs = HERO_SLIDES.map { it.image to coil.size.Size(heroW, heroH) } +
        (CatalogData.gamesFeatured + CatalogData.subsFeatured).mapNotNull { it.bgImage }.map { it to coil.size.Size(cardW, cardH) } +
        listOf("icon-192.png" to coil.size.Size((36f * d).toInt(), (36f * d).toInt()))
    jobs.map { (path, size) ->
        async {
            runCatching {
                loader.execute(ImageRequest.Builder(ctx).data("file:///android_asset/$path").size(size).build())
            }
        }
    }.awaitAll()
    Unit
}
