package se.kodhast.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import se.kodhast.ui.components.R
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.Spacing
import se.kodhast.ui.theme.ToneColors

/**
 * Arkivera/dölj med svep åt vänster: raden döljs direkt och [onHide] anropas; ramen visar
 * sedan `UndoSnackbar`. Permanent radering sker aldrig med svep.
 *
 * Samma åtgärd finns för TalkBack ("Arkivera"), eftersom svep inte går att göra med
 * skärmläsare: [content] får en modifier som raden ska använda, så att åtgärden hamnar på
 * den nod som TalkBack läser. Står raden kvar efter svepet (t.ex. när arkiverade visas)
 * glider den tillbaka. Med [enabled] = `false` (en redan arkiverad rad) visas raden utan svep.
 * Bakgrunden är [SwipeBackground] med [label], [icon] och [colors] (standard arkivera i primärtonen).
 */
@Composable
fun SwipeToHide(
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.archive),
    enabled: Boolean = true,
    @DrawableRes icon: Int = R.drawable.ic_archive,
    colors: ToneColors = AppTheme.extendedColors.primaryTone,
    content: @Composable (Modifier) -> Unit
) {
    val hide by rememberUpdatedState(onHide)
    SwipeRow(
        onSwiped = { hide() },
        resetDelayMillis = RESET_DELAY_MILLIS,
        modifier = modifier,
        enabled = enabled,
        // Utan svep syns aldrig bakgrunden, inte heller genom en nedtonad rad.
        background = { _ -> if (enabled) SwipeBackground(label, icon, colors = colors) }
    ) {
        // Ogenomskinlig, så att bakgrunden bara syns där raden svepts undan. En arkiverad rad
        // (utan svep) är nedtonad och ska synas mot listans bakgrund, inte mot ett kort.
        Box(if (enabled) Modifier.clip(AppTheme.shapes.row).background(AppTheme.extendedColors.card) else Modifier) {
            content(
                if (enabled) {
                    Modifier.semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(label) {
                                hide()
                                true
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
        }
    }
}

/**
 * Radera med svep åt vänster – för ett kort eller en rad som har Radera också synligt (sist i menyn, eller sist i det
 * utfällda med `Foldout(delete)`, som sköter svepet själv): svepet *begär* radering ([onRequest]),
 * kortet fjädrar genast tillbaka och ligger kvar tills anroparens bekräftelse (`DeleteConfirmDialog`) svarat. Permanent
 * radering sker alltså aldrig direkt av svepet. Svep åt höger gör ingenting. Bakgrunden är [SwipeBackground] med
 * "Radera" i felfärgen och formen [shape] (standard kortets); den läses inte, eftersom åtgärden för TalkBack är menyns
 * Radera – anroparen ska alltid ha den. [content] måste vara ogenomskinligt (ett kort, eller en rad på kortets yta med
 * [shape] = `AppTheme.shapes.row`).
 */
@Composable
fun SwipeToDelete(onRequest: () -> Unit, modifier: Modifier = Modifier, shape: Shape = AppTheme.shapes.card, content: @Composable () -> Unit) {
    val request by rememberUpdatedState(onRequest)
    val colors = MaterialTheme.colorScheme
    SwipeRow(
        onSwiped = { request() },
        resetDelayMillis = 0L,
        modifier = modifier,
        background = { armed ->
            SwipeBackground(
                stringResource(R.string.delete),
                R.drawable.ic_delete,
                Modifier.clearAndSetSemantics {},
                colors = ToneColors(colors.errorContainer, colors.onErrorContainer),
                shape = shape,
                armed = armed,
                armedColors = ToneColors(colors.error, colors.onError)
            )
        },
        content = content
    )
}

/**
 * [SwipeToDelete] med frågan: svep åt vänster, eller [content]s synliga Radera (`requestDelete`), öppnar
 * [DeleteConfirmDialog] för [delete], och först dialogens Radera kör `delete.onConfirm`. Att frågan är öppen sparas
 * över en rotation. Samma mönster som `Foldout(delete)`, för ett kort eller en rad utan Foldout – så att ingen app
 * skriver svepet, läget och dialogen för hand.
 */
@Composable
fun SwipeToDelete(
    delete: DeleteAction,
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.card,
    content: @Composable (requestDelete: () -> Unit) -> Unit
) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val requestDelete = { confirm = true }
    SwipeToDelete(requestDelete, modifier, shape) { content(requestDelete) }
    if (confirm) DeleteConfirmDialog(delete, onDismiss = { confirm = false })
}

/**
 * Svepet åt vänster under [SwipeToHide] och [SwipeToDelete]: [onSwiped] när raden svepts undan, och efter
 * [resetDelayMillis] glider den tillbaka (försvinner raden avbryts det med den). Svep åt höger är avstängt.
 */
@Composable
private fun SwipeRow(
    onSwiped: () -> Unit,
    resetDelayMillis: Long,
    background: @Composable (armed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        // Bara medan raden dras: i vila ger bakgrundens kant annars en hårfin ring runt raden.
        backgroundContent = {
            // Förbi gränsen (släpps raden nu sveps den undan) får bakgrunden veta det.
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) background(state.targetValue == SwipeToDismissBoxValue.EndToStart)
        },
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        // Samma gren med och utan svep, så att radens tillstånd överlever när den arkiveras.
        gesturesEnabled = enabled,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onSwiped()
                scope.launch {
                    delay(resetDelayMillis)
                    state.reset()
                }
            }
        }
    ) { content() }
}

/**
 * Det som syns bakom en rad som sveps åt vänster: [icon] och [label] i högerkanten på en yta i [colors]
 * med formen [shape] (standard radens). Bara en bild av svepet – åtgärden ger svepkomponenten
 * ([SwipeToHide]) eller appens egen; en app som har åtgärden på annat ställe för TalkBack kan dölja
 * bilden med `Modifier.clearAndSetSemantics {}` i [modifier]. Standardvärdena är [SwipeToHide]s arkivera.
 * Med [armedColors] visar den när svepet passerat gränsen ([armed]): ytan byter till [armedColors], och ikonen växer
 * och skakar en gång – [SwipeToDelete]s papperskorg (#134 del 2). Utan [armedColors] ser den likadan ut hela svepet.
 */
@Composable
fun SwipeBackground(
    label: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    colors: ToneColors = AppTheme.extendedColors.primaryTone,
    shape: Shape = AppTheme.shapes.row,
    armed: Boolean = false,
    armedColors: ToneColors? = null
) {
    val shown = armedColors?.takeIf { armed } ?: colors
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val container by animateColorAsState(shown.container, effects, label = "yta")
    val content by animateColorAsState(shown.content, effects, label = "innehåll")
    val (scale, angle) = rememberArmedShake(armed && armedColors != null)
    Row(
        modifier.fillMaxSize().clip(shape).background(container).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = content,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = angle.value
            }
        )
        Text(label, style = AppTheme.typography.button, color = content)
    }
}

/** Hur länge en svept rad som inte försvinner ligger undan innan den glider tillbaka. */
internal const val RESET_DELAY_MILLIS = 1_000L
