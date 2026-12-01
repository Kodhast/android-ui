package se.kodhast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import se.kodhast.ui.components.testing.SampleSheet
import se.kodhast.ui.components.testing.captureLightAndDark
import se.kodhast.ui.components.testing.captureScreenLightAndDark
import se.kodhast.ui.components.testing.clickWithoutRipple
import se.kodhast.ui.theme.Spacing
import se.kodhast.ui.theme.ToneColors

/** Skärmdumpar (ljust + mörkt) av röstknappen (#138, ansiktena K1): lägena, menyn, egna färger och märket. */
@RunWith(RobolectricTestRunner::class)
class VoteScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val labels = VoteLabels("Ny favorit", "Ok", "Aldrig mer")

    /** Husjakts gröna och röda, som en app ger dem i `Tone.Positive` och `Tone.Negative`. */
    private val house = VoteColors(
        up = ToneColors(Color(0xFFC8F0D2), Color(0xFF0D6B2F)),
        neutral = ToneColors(Color(0xFFCFE0D6), Color(0xFF1F4D3A)),
        down = ToneColors(Color(0xFFF7DCD9), Color(0xFF9C2B23))
    )

    @Test
    fun `VoteButton - inte röstat och de tre rösterna`() = captureLightAndDark("VoteButton_lagen") {
        SampleSheet {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                listOf(null, Vote.Up, Vote.Neutral, Vote.Down).forEach { VoteButton(it, {}, "Hur var Shakshuka?", labels) }
            }
        }
    }

    @Test
    fun `VoteButton - egna färger`() = captureLightAndDark("VoteButton_egna_farger") {
        SampleSheet {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                listOf(Vote.Up, Vote.Neutral, Vote.Down).forEach { VoteButton(it, {}, "Din röst om huset", VoteLabels("Ja", "Kanske", "Nej"), colors = house) }
            }
        }
    }

    @Test
    fun `VoteButton - menyn öppen med Ok vald`() = rule.captureScreenLightAndDark(
        "VoteButton_meny",
        open = { onNodeWithContentDescription("Hur var Shakshuka?").clickWithoutRipple() },
        depth = true
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(Spacing.l), contentAlignment = Alignment.TopEnd) {
            VoteButton(Vote.Neutral, {}, "Hur var Shakshuka?", labels)
        }
    }

    @Test
    fun `VoteMark - de tre rösterna`() = captureLightAndDark("VoteMark_lagen") {
        SampleSheet {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Vote.entries.forEach { VoteMark(it, labels[it]) }
            }
        }
    }
}
