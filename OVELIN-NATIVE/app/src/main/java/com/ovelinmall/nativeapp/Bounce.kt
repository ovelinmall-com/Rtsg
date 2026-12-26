package com.ovelinmall.nativeapp

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/** vertical rubber-band offset (px) of the whole page */
@Stable
class BounceState {
    var offset by mutableFloatStateOf(0f)
    var height by mutableFloatStateOf(0f)
}

/** how strongly the page stretches for a given pull (fraction of screen height per unit of pull) */
private const val STRETCH_K = 1.2f

val LocalBounce = compositionLocalOf { BounceState() }

/**
 * Keeps fixed UI (bottom bar, floating button) un-stretched while the page stretches.
 * [centerFromBottomDp] = distance from the element's vertical centre to the bottom of the screen.
 */
@Composable
fun Modifier.bounceFixed(centerFromBottomDp: Float): Modifier {
    val b = LocalBounce.current
    val d = LocalDensity.current.density
    return this.graphicsLayer {
        val o = b.offset
        val h = b.height
        if (o != 0f && h > 0f) {
            val s = 1f + abs(o) / h * STRETCH_K
            val pivot = if (o > 0f) 0f else h
            val cy = h - centerFromBottomDp * d
            scaleY = 1f / s
            translationY = (cy - pivot) * (1f / s - 1f)
        }
    }
}

private class BounceConnection(
    val s: BounceState, val scope: CoroutineScope, val maxPx: Float
) : NestedScrollConnection {
    var job: Job? = null

    private fun resist(o: Float): Float = 0.5f * (1f - (abs(o) / maxPx).coerceIn(0f, 0.95f))

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val o = s.offset
        if (source != NestedScrollSource.UserInput || o == 0f || available.y == 0f) return Offset.Zero
        job?.cancel()
        if ((o > 0f) == (available.y > 0f)) return Offset.Zero   // pulling further: handled after the child
        val f = resist(o).coerceAtLeast(0.05f)
        val n = o + available.y * f
        return if ((n > 0f) == (o > 0f)) {
            s.offset = n
            Offset(0f, available.y)
        } else {
            s.offset = 0f
            Offset(0f, -o / f)
        }
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        job?.cancel()
        val o = s.offset
        s.offset = (o + available.y * resist(o)).coerceIn(-maxPx, maxPx)
        return Offset(0f, available.y)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        job?.cancel()
        val kick = (available.y * 0.3f).coerceIn(-1500f, 1500f)
        if (s.offset == 0f && abs(kick) < 150f) return Velocity.Zero
        job = scope.launch {
            animate(
                initialValue = s.offset, targetValue = 0f, initialVelocity = if (s.offset == 0f) kick else 0f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 220f)
            ) { value, _ -> s.offset = value }
        }
        return Velocity.Zero
    }
}

/**
 * App-wide scroll feel: a soft rubber-band at the start/end of every scrolling screen
 * (replaces the platform glow/stretch) and a smaller touch slop so scrolling starts right under the finger.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BounceRoot(content: @Composable () -> Unit) {
    val state = remember { BounceState() }
    val scope = rememberCoroutineScope()
    val maxPx = with(LocalDensity.current) { 110.dp.toPx() }
    val vc = LocalViewConfiguration.current
    val snappy = remember(vc) {
        object : ViewConfiguration by vc {
            override val touchSlop: Float get() = vc.touchSlop * 0.6f
        }
    }
    val connection = remember(state, scope, maxPx) { BounceConnection(state, scope, maxPx) }
    CompositionLocalProvider(
        LocalBounce provides state,
        LocalOverscrollConfiguration provides null,
        LocalViewConfiguration provides snappy
    ) {
        Box(
            Modifier.fillMaxSize()
                .onSizeChanged { state.height = it.height.toFloat() }
                .nestedScroll(connection)
                .graphicsLayer {
                    // stretch (not slide): the edge content itself grows, so no empty gap appears
                    val o = state.offset
                    scaleY = 1f + abs(o) / size.height.coerceAtLeast(1f) * STRETCH_K
                    transformOrigin = TransformOrigin(0.5f, if (o > 0f) 0f else 1f)
                }
        ) { content() }
    }
}
