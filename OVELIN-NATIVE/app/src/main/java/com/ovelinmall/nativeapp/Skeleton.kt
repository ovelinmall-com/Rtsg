package com.ovelinmall.nativeapp

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.graphicsLayer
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

// Skeleton palette: pale red placeholders on white
private val SkelBase = Color(0xFFFBDCE3)
private val SkelPanel = Color(0xFFFFFFFF)
private val SkelPanelBorder = Color(0xFFF7CBD7)

val LocalShimmerPhase = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

/** Placeholder block: flat pale red that breathes softly (alpha only, no sweeping band). */
@Composable
fun Modifier.skel(shape: Shape): Modifier {
    val phase = LocalShimmerPhase.current
    return this
        .graphicsLayer { alpha = 0.55f + 0.45f * phase.value }
        .clip(shape)
        .background(SkelBase)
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
        .animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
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
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        for (i in 0 until 4) Box(Modifier.padding(horizontal = 3.dp).size(if (i == 0) 16.dp else 6.dp, 6.dp).skel(CircleShape))
                    }
                    Spacer(Modifier.height(8.dp))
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
            // first row of cards (square art, title, chip, price)
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (i in 0 until 2) Panel(Modifier.weight(1f), 28) {
                    Column(Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).skel(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)))
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.fillMaxWidth(0.7f).height(14.dp).skel(CircleShape))
                            Box(Modifier.width(60.dp).height(18.dp).skel(CircleShape))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (k in 0 until 3) Box(Modifier.size(7.dp).skel(CircleShape))
                            }
                        }
                    }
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
