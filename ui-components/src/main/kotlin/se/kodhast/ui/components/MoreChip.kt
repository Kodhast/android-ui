package se.kodhast.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * "Fler (N)" sist i en [ChipRow]: ett [AppFilterChip] med `ic_expand_more` som öppnar en [AppMenuPopup] med
 * [items] – det som inte står som egna chips (t.ex. övriga vid behov-mediciner, övriga symptom).
 * [label] är appens text med antalet (t.ex. "Fler symptom (3)"), så att TalkBack läser antalet.
 * Finns inga [items] ritas ingenting. Med [canOpen] = false öppnar trycket ingenting (t.ex. en tidigare dag,
 * där chipet tonas av appen via [modifier]); chipet är ändå aktivt så att TalkBack når det.
 */
// [modifier] läggs på chipet, inte på Box runt chip och meny: appens tillstånd (t.ex. stateDescription en tidigare
// dag) ska läsas på chipet av TalkBack, och en Box utan semantik blir en egen nod.
@Suppress("ktlint:compose:modifier-not-used-at-root")
@Composable
fun MoreChip(label: String, items: List<AppMenuItem>, modifier: Modifier = Modifier, canOpen: Boolean = true) {
    if (items.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        AppFilterChip(label, selected = false, onClick = { if (canOpen) open = true }, modifier = modifier, icon = R.drawable.ic_expand_more)
        AppMenuPopup(items, expanded = open, onDismiss = { open = false })
    }
}
