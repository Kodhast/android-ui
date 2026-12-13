package se.kodhast.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import se.kodhast.ui.components.testing.TestPalette
import se.kodhast.ui.components.testing.TestTheme
import se.kodhast.ui.theme.Tone
import se.kodhast.ui.theme.ToneColors

/** Röstknappen (#138): menyn, rösten, att ta bort den, TalkBack-texterna, färgerna och ögonens hopp. */
@RunWith(RobolectricTestRunner::class)
class VoteBehaviorTest {

    @get:Rule
    val rule = createComposeRule()

    private val labels = VoteLabels("Ny favorit", "Ok", "Aldrig mer")
    private val votes = mutableListOf<Vote?>()

    private fun show(initial: Vote?) {
        var vote by mutableStateOf(initial)
        rule.setContent {
            TestTheme {
                VoteButton(vote, {
                    votes += it
                    vote = it
                }, "Hur var Shakshuka?", labels)
            }
        }
    }

    private fun button() = rule.onNodeWithContentDescription("Hur var Shakshuka?")

    private fun choice(label: String) = rule.onNodeWithContentDescription(label)

    private fun state() = button().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    @Test
    fun `ett tryck öppnar menyn med de tre ansiktena`() {
        show(null)
        choice("Ny favorit").assertDoesNotExist()
        button().performClick()
        listOf("Ny favorit", "Ok", "Aldrig mer").forEach { choice(it).assertExists().assertIsNotSelected() }
    }

    @Test
    fun `ett val röstar och stänger menyn`() {
        show(null)
        button().performClick()
        choice("Ny favorit").performClick()
        assertEquals(listOf<Vote?>(Vote.Up), votes)
        choice("Ok").assertDoesNotExist()
        assertEquals("Ny favorit", state())
    }

    @Test
    fun `menyn öppnas också när man redan röstat och visar den valda`() {
        show(Vote.Down)
        button().performClick()
        choice("Aldrig mer").assertIsSelected()
        choice("Ok").assertIsNotSelected()
        choice("Ok").performClick()
        assertEquals(listOf<Vote?>(Vote.Neutral), votes)
    }

    @Test
    fun `ett tryck på den valda rösten tar bort den`() {
        show(Vote.Neutral)
        button().performClick()
        choice("Ok").performClick()
        assertEquals(listOf<Vote?>(null), votes)
        assertEquals("Inte röstat", state())
    }

    @Test
    fun `bakåt stänger utan att rösta`() {
        show(Vote.Up)
        button().performClick()
        choice("Ok").assertIsDisplayed()
        Espresso.pressBack()
        choice("Ok").assertDoesNotExist()
        assertTrue(votes.isEmpty())
    }

    @Test
    fun `TalkBack läser knappens text och läget med appens ord`() {
        show(null)
        assertEquals("Inte röstat", state())
    }

    @Test
    fun `VoteMark läses med appens ord, eller inte alls som dekor`() {
        rule.setContent {
            TestTheme {
                VoteMark(Vote.Down, "Aldrig mer")
                VoteMark(Vote.Up, null)
            }
        }
        rule.onNodeWithContentDescription("Aldrig mer").assertExists()
        rule.onNodeWithContentDescription("Ny favorit").assertDoesNotExist()
    }

    @Test
    fun `färgerna kommer ur temat med reserv när appen saknar positiv och negativ ton, och mitten är grå`() {
        lateinit var colors: VoteColors
        rule.setContent { TestTheme { colors = VoteColors.default() } }
        val primary = TestPalette.lightExtended.tones.getValue(Tone.Primary)
        assertEquals(primary, colors.up)
        assertEquals(ToneColors(TestPalette.light.outlineVariant, TestPalette.light.onSurfaceVariant), colors.neutral)
        assertNotEquals(colors.up, colors.neutral, "mitten får inte se ut som den positiva (#153)")
        assertEquals(TestPalette.light.errorContainer, colors.down.container)
        assertEquals(TestPalette.light.onErrorContainer, colors.down.content)
    }

    @Test
    fun `ögonen hoppar en gång när rösten blir en ny, inte vid start eller när den tas bort`() {
        var vote by mutableStateOf<Vote?>(Vote.Up)
        var hop: () -> Float? = { null }
        rule.mainClock.autoAdvance = false
        rule.setContent { TestTheme { hop = rememberHop(vote, reduced = false) } }
        advance(100)
        assertNull(hop(), "inget hopp vid första visningen")

        vote = Vote.Down
        advance(100)
        val during = hop()
        assertTrue(during != null && during > 0f && during < HOP_MILLIS, "hoppar: $during")
        advance(HOP_MILLIS.toLong())
        assertNull(hop(), "stilla efter ett hopp")

        vote = null
        advance(100)
        assertNull(hop(), "inget hopp när rösten tas bort")
    }

    @Test
    fun `ögonen står stilla med Ta bort animationer`() {
        var vote by mutableStateOf<Vote?>(null)
        var hop: () -> Float? = { null }
        rule.mainClock.autoAdvance = false
        rule.setContent { TestTheme { hop = rememberHop(vote, reduced = true) } }
        advance(100)
        vote = Vote.Up
        advance(100)
        assertNull(hop())
    }

    private fun advance(millis: Long) {
        // Rösten byts utanför kompositionen; utan detta ser en stillastående klocka det aldrig.
        Snapshot.sendApplyNotifications()
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
    }
}
