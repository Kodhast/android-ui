package se.kodhast.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/*
 * Ikonernas rörelser (#134 del 2, mockupen godkänd 2026-12-01: Diskret, papperskorg B). En rörelse är bara ett svar på
 * något användaren gjort, aldrig en loop i vila – utom uppdatera, som snurrar medan något hämtas. Med systemets
 * "Ta bort animationer" ([rememberReducedMotion]) står ikonerna stilla. Fjädringen kommer ur temats rörelseskala.
 */

/**
 * Vridningen (grader) för en ikon som ringer – svänger några gånger från upphängningen och stannar – när [trigger]
 * går från falskt till sant. Inte vid första visningen och inte när den går tillbaka. Klockan i en [SwitchRow].
 */
@Composable
internal fun rememberRing(trigger: Boolean, reduced: Boolean = rememberReducedMotion()): State<Float> {
    val angle = remember { Animatable(0f) }
    val previous = remember { mutableFloatStateOf(if (trigger) 1f else 0f) }
    LaunchedEffect(trigger) {
        val was = previous.floatValue == 1f
        previous.floatValue = if (trigger) 1f else 0f
        if (!trigger || was || reduced) return@LaunchedEffect
        angle.animateTo(
            0f,
            keyframes {
                durationMillis = RING_MILLIS
                RING_ANGLE at (RING_MILLIS * 0.15f).toInt()
                -RING_ANGLE * 0.8f at (RING_MILLIS * 0.35f).toInt()
                RING_ANGLE * 0.5f at (RING_MILLIS * 0.55f).toInt()
                -RING_ANGLE * 0.25f at (RING_MILLIS * 0.75f).toInt()
            }
        )
    }
    return angle.asState()
}

/**
 * Skalan för en ikon som studsar upp en gång när [trigger] går från falskt till sant (stjärnan som blir favorit).
 * Tillbaka (avmarkerad) studsar den inte.
 */
@Composable
internal fun rememberPop(trigger: Boolean, reduced: Boolean = rememberReducedMotion()): State<Float> {
    val scale = remember { Animatable(1f) }
    val previous = remember { mutableFloatStateOf(if (trigger) 1f else 0f) }
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(trigger) {
        val was = previous.floatValue == 1f
        previous.floatValue = if (trigger) 1f else 0f
        if (!trigger || was || reduced) return@LaunchedEffect
        scale.animateTo(POP_SCALE, tween(POP_MILLIS / 2))
        scale.animateTo(1f, spring)
    }
    return scale.asState()
}

/**
 * Papperskorgen i [SwipeToDelete] när svepet passerat gränsen ([armed]): den växer till [ARMED_SCALE] och skakar en gång.
 * Ger skalan och vridningen (grader); släpps gränsen krymper den tillbaka.
 */
@Composable
internal fun rememberArmedShake(armed: Boolean, reduced: Boolean = rememberReducedMotion()): Pair<State<Float>, State<Float>> {
    val scale = remember { Animatable(if (armed) ARMED_SCALE else 1f) }
    val angle = remember { Animatable(0f) }
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(armed) {
        if (reduced) {
            scale.snapTo(if (armed) ARMED_SCALE else 1f)
            return@LaunchedEffect
        }
        if (!armed) {
            angle.snapTo(0f)
            scale.animateTo(1f, spring)
            return@LaunchedEffect
        }
        scale.animateTo(ARMED_SCALE, spring)
    }
    LaunchedEffect(armed) {
        if (!armed || reduced) return@LaunchedEffect
        angle.animateTo(
            0f,
            keyframes {
                durationMillis = SHAKE_MILLIS
                -SHAKE_ANGLE at (SHAKE_MILLIS * 0.25f).toInt()
                SHAKE_ANGLE at (SHAKE_MILLIS * 0.55f).toInt()
                -SHAKE_ANGLE * 0.4f at (SHAKE_MILLIS * 0.8f).toInt()
            }
        )
    }
    return scale.asState() to angle.asState()
}

/**
 * Vridningen (grader) för uppdatera-ikonen: följer [pull] (0–1, dragningen) och snurrar ett varv per [SPIN_MILLIS]
 * medan [spinning]. Står stilla med "Ta bort animationer".
 */
@Composable
internal fun rememberSpin(spinning: Boolean, pull: () -> Float = { 0f }, reduced: Boolean = rememberReducedMotion()): () -> Float {
    val currentPull = rememberUpdatedState(pull)
    if (!spinning || reduced) return { if (reduced) 0f else currentPull.value().coerceIn(0f, 1f) * PULL_TURN }
    val turn = rememberInfiniteTransition(label = "uppdatera").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "varv"
    )
    return { PULL_TURN + turn.value }
}

/** Plusset i huvudknappen vrids så här långt (grader) och blir ett kryss när menyn är öppen. */
internal const val PLUS_TO_CLOSE = 45f

/** Diskret (Mats val): litet utslag, kort tid. */
internal const val RING_ANGLE = 9f
internal const val RING_MILLIS = 560
internal const val POP_SCALE = 1.15f
internal const val POP_MILLIS = 320
internal const val ARMED_SCALE = 1.12f
internal const val SHAKE_ANGLE = 7f
internal const val SHAKE_MILLIS = 360
internal const val SPIN_MILLIS = 1_000
private const val FULL_TURN = 360f

/** Så långt (grader) ikonen hunnit vridas när dragningen når gränsen. */
private const val PULL_TURN = 270f
