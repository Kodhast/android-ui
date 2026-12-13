package se.kodhast.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.IconSize
import se.kodhast.ui.theme.Tone
import se.kodhast.ui.theme.ToneColors

/** En röst med tre val (#138): positiv, mitten och negativ. Ingen röst är `null`. */
enum class Vote { Up, Neutral, Down }

/**
 * Appens ord för de tre rösterna – menyns knappar och läget för TalkBack. VeckansMat: Ny favorit / Ok / Aldrig mer;
 * Husjakt: Ja / Kanske / Nej.
 */
@Immutable
data class VoteLabels(val up: String, val neutral: String, val down: String) {
    operator fun get(vote: Vote): String = when (vote) {
        Vote.Up -> up
        Vote.Neutral -> neutral
        Vote.Down -> down
    }
}

/**
 * Rösternas plattor och ansikten. Standard ([default]): positiv i temats `Tone.Positive` (annars primärtonen),
 * mitten neutral grå (`outlineVariant`/`onSurfaceVariant`) och negativ i `Tone.Negative` (annars
 * `errorContainer`/`onErrorContainer`). Mitten är grå och inte primärtonen, så att den inte läses som den positiva
 * (#153); `surfaceVariant` är för ljus för att plattan ska synas.
 */
@Immutable
data class VoteColors(val up: ToneColors, val neutral: ToneColors, val down: ToneColors) {
    operator fun get(vote: Vote): ToneColors = when (vote) {
        Vote.Up -> up
        Vote.Neutral -> neutral
        Vote.Down -> down
    }

    companion object {
        @Composable
        fun default(): VoteColors {
            val tones = AppTheme.extendedColors.tones
            val scheme = MaterialTheme.colorScheme
            return VoteColors(
                up = AppTheme.tone(Tone.Positive),
                neutral = ToneColors(scheme.outlineVariant, scheme.onSurfaceVariant),
                down = tones[Tone.Negative] ?: ToneColors(scheme.errorContainer, scheme.onErrorContainer)
            )
        }
    }
}

/**
 * Den gemensamma röstknappen (#138, ansiktena K1): en ikonknapp som visar rösten – Kodhästs två prickar i `primary`
 * utan röst, annars ansiktet på sin platta. Ett tryck öppnar alltid menyn med de tre ansiktena; ett tryck på ett
 * ansikte röstar och stänger, ett tryck på den valda rösten (med ring) tar bort den ([onVote] med `null`). Tryck
 * utanför eller bakåt stänger utan ändring. När rösten blir en ny hoppar ögonen en gång, som sidhuvudets prickar.
 *
 * [contentDescription] är knappens text för TalkBack (t.ex. "Hur var Shakshuka?" eller "Din röst om Villan");
 * läget läses som [labels]-ordet eller "Inte röstat".
 */
@Composable
fun VoteButton(
    vote: Vote?,
    onVote: (Vote?) -> Unit,
    contentDescription: String,
    labels: VoteLabels,
    modifier: Modifier = Modifier,
    colors: VoteColors = VoteColors.default()
) {
    var expanded by remember { mutableStateOf(false) }
    val state = vote?.let { labels[it] } ?: stringResource(R.string.vote_none)
    Box(modifier) {
        AppIconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics {
                this.contentDescription = contentDescription
                stateDescription = state
            }
        ) { VoteFace(vote, colors, BUTTON_FACE, hop = true) }
        AppIconMenuPopup(expanded, onDismiss = { expanded = false }) {
            Vote.entries.forEach { choice ->
                val chosen = choice == vote
                AppIconButton(
                    onClick = {
                        expanded = false
                        onVote(if (chosen) null else choice)
                    },
                    modifier = Modifier
                        .then(if (chosen) Modifier.border(SELECTED_RING, MaterialTheme.colorScheme.onSurface, AppTheme.shapes.pill) else Modifier)
                        .semantics {
                            this.contentDescription = labels[choice]
                            selected = chosen
                        }
                ) { VoteFace(choice, colors, MENU_FACE) }
            }
        }
    }
}

/**
 * Bara rösten som ett litet ansikte på sin platta, för listor och sammanställningar (VeckansMats Rätter, Husjakts
 * "vem tyckte vad"). Vad som står bredvid är appens. TalkBack läser [label] (`null` = dekor).
 */
@Composable
fun VoteMark(vote: Vote, label: String?, modifier: Modifier = Modifier, colors: VoteColors = VoteColors.default()) {
    Box(modifier.clearAndSetSemantics { if (label != null) contentDescription = label }) {
        VoteFace(vote, colors, IconSize.button)
    }
}

/**
 * Ansiktet i [size]: utan röst prickarna i `primary`, annars plattan (`shapes.voteTile`) i röstens behållarfärg
 * och ansiktet i innehållsfärgen. Med [hop] hoppar ögonen en gång när rösten blir en ny. Dekor; semantiken sätts runt.
 */
@Composable
private fun VoteFace(vote: Vote?, colors: VoteColors, size: Dp, hop: Boolean = false) {
    val elapsed = if (hop) rememberHop(vote) else null
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val tint = if (vote == null) MaterialTheme.colorScheme.primary else colors[vote].content
        if (vote != null) Box(Modifier.size(size * TILE).background(colors[vote].container, AppTheme.shapes.voteTile))
        val painter = painterResource(faceIcon(vote))
        val filter = ColorFilter.tint(tint)
        Canvas(Modifier.size(size)) {
            val t = elapsed?.invoke()
            if (t == null) {
                with(painter) { draw(this@Canvas.size, colorFilter = filter) }
                return@Canvas
            }
            // Ögonen ligger ovanför mitten och munnen under: varje öga klipps ut och lyfts för sig, som BrandDots.
            val middle = this.size.height / 2
            val center = this.size.width / 2
            val lift = EYE * this.size.height * JUMP
            clipRect(top = middle) { with(painter) { draw(this@Canvas.size, colorFilter = filter) } }
            listOf(0f to center, center to this.size.width).forEachIndexed { i, (left, right) ->
                translate(top = -jump(t - i * DELAY_MS) * lift) {
                    clipRect(left = left, right = right, bottom = middle) { with(painter) { draw(this@Canvas.size, colorFilter = filter) } }
                }
            }
        }
    }
}

@DrawableRes
private fun faceIcon(vote: Vote?): Int = when (vote) {
    null -> R.drawable.ic_vote_none
    Vote.Up -> R.drawable.ic_vote_up
    Vote.Neutral -> R.drawable.ic_vote_neutral
    Vote.Down -> R.drawable.ic_vote_down
}

/**
 * Hur långt (ms) ögonens hopp kommit, eller `null` i vila. Hoppet börjar när [vote] blir en ny röst – inte vid
 * första visningen, inte när rösten tas bort och inte med "Ta bort animationer".
 */
@Composable
internal fun rememberHop(vote: Vote?, reduced: Boolean = rememberReducedMotion()): () -> Float? {
    val time = remember { Animatable(HOP_MILLIS) }
    val previous = remember { mutableStateOf(vote) }
    LaunchedEffect(vote) {
        val changed = previous.value != vote
        previous.value = vote
        if (!changed || vote == null || reduced) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(HOP_MILLIS, tween(HOP_MILLIS.toInt(), easing = LinearEasing))
    }
    return { time.value.takeIf { it < HOP_MILLIS } }
}

/** Ett hopp för varje öga, det andra [DELAY_MS] efter. */
internal const val HOP_MILLIS = AIR_MS + DELAY_MS

/** Plattan är 20 av ikonens 24 (ansiktet i K1-mockupen). */
private const val TILE = 20f / 24f

/** Ögats diameter i ikonen (3,4 av 24), som hoppet räknas i. */
private const val EYE = 3.4f / 24f

/** Ansiktet i knappen och i menyn (mockupen: 38 och 42 av 48). */
private val BUTTON_FACE = 36.dp
private val MENU_FACE = 40.dp

/** Ringen runt den valda rösten i menyn. */
private val SELECTED_RING = 2.dp
