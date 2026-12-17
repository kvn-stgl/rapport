package gdn.stieglitz.rapport.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Decelerating curve of Material's "emphasized decelerate", for things that arrive. */
val Arrive = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * True when the user turned animations off ("Remove animations" sets the animator duration
 * scale to 0). Endless decorative motion then stays still; entrances jump to their end.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/**
 * Entrances that already played on a screen. Lazy lists drop the state of items scrolled out of
 * view; with this set, provided above the list, an item that comes back stays at its end state
 * instead of playing again.
 */
val LocalPlayedEntrances = staticCompositionLocalOf<MutableSet<Any>?> { null }

/**
 * Progress from 0 to 1 that plays once when [key] first appears or changes, for charts that
 * draw themselves in. [id] tells entrances with the same key apart; [delayMillis] staggers them.
 */
@Composable
fun rememberEntrance(key: Any?, id: String = "", durationMillis: Int = 900, delayMillis: Int = 0): State<Float> {
    val reduced = rememberReducedMotion()
    val played = LocalPlayedEntrances.current
    val token = key to id
    val progress = remember(key, id) { Animatable(if (reduced || played?.contains(token) == true) 1f else 0f) }
    LaunchedEffect(key, id, reduced) {
        played?.add(token)
        if (reduced) progress.snapTo(1f) else progress.animateTo(1f, tween(durationMillis, delayMillis, Arrive))
    }
    return progress.asState()
}

/** Fades in and rises a little with [progress] from 0 to 1. */
fun Modifier.rising(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p
    translationY = (1 - p) * 16.dp.toPx()
}

/**
 * A float swinging between [from] and [to] forever, or resting at [from] with reduced motion.
 * Decorative only; tests and screenshots see the resting value.
 */
@Composable
fun InfiniteTransition.swing(from: Float, to: Float, periodMillis: Int, reduced: Boolean, label: String): State<Float> {
    if (reduced) return remember { mutableFloatStateOf(from) }
    return animateFloat(from, to, infiniteRepeatable(tween(periodMillis, easing = EaseInOutSine), RepeatMode.Reverse), label)
}

/** Shows the content from the start edge up to [progress] of its width: a chart drawing itself. */
fun Modifier.revealFromStart(progress: () -> Float): Modifier = drawWithContent {
    val w = size.width * progress()
    val ltr = layoutDirection == LayoutDirection.Ltr
    clipRect(left = if (ltr) 0f else size.width - w, right = if (ltr) w else size.width) {
        this@drawWithContent.drawContent()
    }
}
