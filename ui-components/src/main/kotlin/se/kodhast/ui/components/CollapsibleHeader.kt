package se.kodhast.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.Spacing

/**
 * Titelraden i allt som fälls ihop – hopfällbara grupper i [EntityListScreen] och appens egna
 * hopfällbara sektioner: hela raden växlar, minst 48 dp, läses som knapp med "Fäll ut"/"Fäll ihop"
 * ([ExpandLabels.action]) och läget som `stateDescription` ([ExpandLabels.state]); chevronen sist
 * fjädrar ett halvt varv ([chevronRotation]). [content] står före chevronen i en rad.
 */
@Composable
fun CollapsibleHeader(expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val labels = expandLabels(expanded)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = TOUCH_TARGET)
            .clickable(interactionSource, indication = null, onClickLabel = labels.action, role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = labels.state }
    ) {
        // Bara tryckets ripple följer radens rundade hörn. Klipptes hela raden fick innehåll som börjar i hörnet
        // (Fonders "1. Byt till …") hörnet bortklippt.
        Box(Modifier.matchParentSize().clip(AppTheme.shapes.row).indication(interactionSource, ripple()))
        Row(
            Modifier.fillMaxWidth().heightIn(min = TOUCH_TARGET),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            content()
            Icon(
                painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(chevronRotation(expanded))
            )
        }
    }
}

/**
 * Chevronknappen för något som fälls ut utan en egen titelrad (t.ex. detaljerna på ett postkort): en
 * [AppIconButton] med chevronen, som fjädrar ett halvt varv när [expanded] ([chevronRotation]). TalkBack läser
 * samma åtgärd som [CollapsibleHeader] ("Fäll ut"/"Fäll ihop") och läget som `stateDescription`.
 */
@Composable
fun ExpandButton(expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val labels = expandLabels(expanded)
    AppIconButton(
        R.drawable.ic_expand_more,
        labels.action,
        onToggle,
        modifier.rotate(chevronRotation(expanded)).semantics { stateDescription = labels.state }
    )
}

/**
 * Åtgärd ("Fäll ut"/"Fäll ihop") och läge ("Hopfälld"/"Utfälld") för TalkBack – samma i allt som
 * fälls ut, t.ex. en egen chevronknapp på ett kort ([expandLabels]).
 */
@Immutable
class ExpandLabels(val action: String, val state: String)

/** [ExpandLabels] för [expanded], ur bibliotekets strängar (`expand`, `collapse`, `expanded`, `collapsed`). */
@Composable
fun expandLabels(expanded: Boolean): ExpandLabels = ExpandLabels(
    action = stringResource(if (expanded) R.string.collapse else R.string.expand),
    state = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
)

/** Chevronens fjädrande vridning i grader – ett halvt varv i utfällt läge, för `Modifier.rotate`. */
@Composable
fun chevronRotation(expanded: Boolean): Float {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "chevron"
    )
    return rotation
}

private const val HALF_TURN = 180f
