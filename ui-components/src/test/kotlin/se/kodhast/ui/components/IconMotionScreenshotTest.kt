package se.kodhast.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import se.kodhast.ui.components.testing.SampleSheet
import se.kodhast.ui.components.testing.captureLightAndDark
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.ToneColors

/** Skärmdumpar (ljust + mörkt) av ikonernas lägen efter rörelserna (#134 del 2): stillbilden där rörelsen stannar. */
@RunWith(RobolectricTestRunner::class)
class IconMotionScreenshotTest {

    @Test
    fun `SwitchRow - med ikon på och av`() = captureLightAndDark("SwitchRow_ikon") {
        SampleSheet {
            AppCard {
                SwitchRow("Påminnelse", true, {}, subtitle = "Kväll 21:00", icon = R.drawable.ic_bell)
                SwitchRow("Påminnelse", false, {}, subtitle = "Morgon 07:30", icon = R.drawable.ic_bell)
            }
        }
    }

    @Test
    fun `SwipeBackground - radera före och efter gränsen`() = captureLightAndDark("SwipeBackground_radera_gransen") {
        SampleSheet {
            val scheme = MaterialTheme.colorScheme
            listOf(false, true).forEach { armed ->
                SwipeBackground(
                    "Radera",
                    R.drawable.ic_delete,
                    Modifier.height(64.dp),
                    colors = ToneColors(scheme.errorContainer, scheme.onErrorContainer),
                    shape = AppTheme.shapes.card,
                    armed = armed,
                    armedColors = ToneColors(scheme.error, scheme.onError)
                )
            }
        }
    }
}
