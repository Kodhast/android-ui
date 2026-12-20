package se.kodhast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.Spacing

/**
 * Radiorad (flyttad från Fonders `SelectableRow`, #156): radioval till vänster och valfritt innehåll i resten av
 * bredden. Den valda raden tonas i `secondaryContainer`, med radens form (`AppTheme.shapes.row`: i ett kort följer
 * hörnet kortets). Hela raden är tryckytan och **en** nod med rollen radioknapp som läser [description] – det
 * [content] visar, i läsordning; innehållets egen semantik tas bort, så att det inte blir ett andra fokusstopp.
 * Föräldern lägger `Modifier.selectableGroup()` på listan så att TalkBack säger "1 av 4". [enabled] = false visar
 * raden men den går inte att trycka på (ett val utan något att välja).
 *
 * För val där varje alternativ bär ett eget värde (Fonders referenser i Jämförelsen). Korta val utan värden är
 * [AppSegmentedChoice] eller [ChoiceChips].
 */
@Composable
fun RadioRow(
    selected: Boolean,
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val shape = AppTheme.shapes.row
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = MIN_HEIGHT)
            .clip(shape)
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Radioknappen är bara bild: raden bär klicket och semantiken, annars blir det två noder per rad.
        Box(Modifier.padding(start = Spacing.xs)) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
        }
        // Innehåll utan egen färg får ytans textfärg, också i mörkt läge (raden är ingen Surface).
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Row(Modifier.weight(1f).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

/** Minsta höjd, som de andra raderna (48 dp tryckyta + luft). */
private val MIN_HEIGHT = 56.dp
