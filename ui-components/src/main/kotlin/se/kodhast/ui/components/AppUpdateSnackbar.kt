package se.kodhast.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import se.kodhast.ui.common.AppUpdate

/**
 * "Ny version X finns · Hämta" i [hostState] en gång per ny version (#142, som webbapparnas "Ny version X finns ·
 * Ladda om"; Mats 2026-12-01). [update] är den nyare versionen, standard [LocalAppUpdate] – utan den visas inget.
 * Hämta gör som Om-kortets Hämta ([AboutCard]): öppnar APK:n i webbläsaren, eller [onDownload] (tester).
 * Meddelandet står kvar länge ([SnackbarDuration.Long]); ett tryck bredvid eller ett annat meddelande tar bort det,
 * och samma version visas inte igen förrän appen startats om. [AppNavHost][se.kodhast.ui.navigation] visar det i
 * appens meddelandeyta, så att apparna får det utan egen kod.
 */
@Composable
fun AppUpdateSnackbar(
    hostState: SnackbarHostState,
    update: AppUpdate? = LocalAppUpdate.current?.update,
    onDownload: ((AppUpdate) -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val download by rememberUpdatedState(onDownload)
    var shown by rememberSaveable { mutableStateOf<String?>(null) }
    val message = update?.let { stringResource(R.string.update_available_format, it.version) }
    val action = stringResource(R.string.update_download)
    LaunchedEffect(update?.version) {
        val newer = update ?: return@LaunchedEffect
        if (newer.version == shown || message == null) return@LaunchedEffect
        shown = newer.version
        if (hostState.showSnackbar(UpdateVisuals(message, action)) == SnackbarResult.ActionPerformed) {
            download?.invoke(newer) ?: uriHandler.tryOpenUri(newer.downloadUrl)
        }
    }
}

/** Meddelandet om en ny version; Long, så att det hinner läsas utan att stå kvar i vägen. */
private class UpdateVisuals(override val message: String, override val actionLabel: String) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = SnackbarDuration.Long
}
