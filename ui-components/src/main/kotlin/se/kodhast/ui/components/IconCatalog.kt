package se.kodhast.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.IconSize
import se.kodhast.ui.theme.Spacing

/**
 * Bibliotekets ikoner (`R.drawable.ic_*`), alla appars gemensamma uppsättning ur Lucide (#134), med namn och
 * resurs-id, sorterade efter namn. För galleriet; en app tar en ikon direkt med `R.drawable.ic_<namn>`.
 */
val libraryIcons: List<Pair<String, Int>> by lazy {
    R.drawable::class.java.fields
        .filter { it.name.startsWith("ic_") }
        .map { it.name.removePrefix("ic_") to it.getInt(null) }
        .sortedBy { it.first }
}

/** Alla [libraryIcons] i ett rutnät med namnet under – galleriets ikonsida. */
@Composable
fun IconCatalog(modifier: Modifier = Modifier) {
    val icons = remember { libraryIcons }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        icons.forEach { (name, id) ->
            Column(Modifier.width(CELL), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(id), contentDescription = name, Modifier.size(IconSize.standard), tint = MaterialTheme.colorScheme.onSurface)
                Text(
                    name,
                    style = AppTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val CELL = IconSize.standard * 3
