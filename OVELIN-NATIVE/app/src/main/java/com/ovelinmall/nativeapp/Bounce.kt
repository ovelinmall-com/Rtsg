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
import androidx.compose.ui.graphics.graphicsLayer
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
}

val LocalBounce = compositionLocalOf { BounceState() }

/** keeps fixed UI (bottom bar, floating button) still while the page content bounces */
@Composable
fun Modifier.bounceFixed(): Modifier {
    val b = LocalBounce.current
    return this.graphicsLayer { translationY = -b.offset }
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
        Box(Modifier.fillMaxSize().nestedScroll(connection).graphicsLayer { translationY = state.offset }) { content() }
    }
}
