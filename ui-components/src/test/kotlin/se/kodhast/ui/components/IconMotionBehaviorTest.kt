package se.kodhast.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import se.kodhast.ui.components.testing.TestTheme

/** Ikonernas rörelser (#134 del 2): de börjar bara på ett svar, stannar i vila och står stilla utan animationer. */
@RunWith(RobolectricTestRunner::class)
class IconMotionBehaviorTest {

    @get:Rule
    val rule = createComposeRule()

    /** Sätter [read] i ett tema med [on] som läge och ger en funktion som läser värdet och en som byter läget. */
    private fun run(initial: Boolean, read: @Composable (Boolean) -> Float): Pair<() -> Float, (Boolean) -> Unit> {
        var on by mutableStateOf(initial)
        var value = Float.NaN
        rule.mainClock.autoAdvance = false
        rule.setContent { TestTheme { value = read(on) } }
        rule.mainClock.advanceTimeByFrame()
        return { value } to { v: Boolean -> on = v }
    }

    /** Värdet var 16:e ms under en dryg halv sekund – rörelsens förlopp. */
    private fun sample(value: () -> Float): List<Float> = (1..40).map {
        advance(16)
        value()
    }

    private fun advance(millis: Long) {
        rule.mainClock.advanceTimeBy(millis)
        rule.waitForIdle()
    }

    @Test
    fun `klockan ringer när den slås på och står still i vila`() {
        val (angle, set) = run(false) { rememberRing(it, reduced = false).value }
        advance(100)
        assertEquals(0f, angle())
        set(true)
        val seen = sample { angle() }
        assertTrue(seen.maxOf { abs(it) } > RING_ANGLE / 2, "klockan svänger: $seen")
        advance(RING_MILLIS.toLong())
        assertEquals(0f, angle())
    }

    @Test
    fun `klockan ringer inte vid första visningen eller när den slås av`() {
        val (angle, set) = run(true) { rememberRing(it, reduced = false).value }
        advance(150)
        assertEquals(0f, angle(), "redan på när den visas")
        set(false)
        advance(150)
        assertEquals(0f, angle(), "avslagen")
    }

    @Test
    fun `utan animationer ringer klockan inte`() {
        val (still, set) = run(false) { rememberRing(it, reduced = true).value }
        set(true)
        advance(150)
        assertEquals(0f, still())
    }

    @Test
    fun `stjärnan studsar bara när den blir favorit`() {
        val (scale, set) = run(false) { rememberPop(it, reduced = false).value }
        set(true)
        val seen = sample { scale() }
        assertTrue(seen.max() > 1.05f, "studsar upp: $seen")
        advance(1_000)
        assertEquals(1f, scale())
        set(false)
        advance(60)
        assertEquals(1f, scale(), "avmarkerad utan studs")
    }

    @Test
    fun `papperskorgen växer och skakar vid gränsen och krymper när den släpps`() {
        var angleNow = 0f
        val (scale, set) = run(false) {
            val (s, a) = rememberArmedShake(it, reduced = false)
            angleNow = a.value
            s.value
        }
        set(true)
        val seen = sample { angleNow }
        assertTrue(seen.maxOf { abs(it) } > SHAKE_ANGLE / 2, "skakar: $seen")
        advance(1_000)
        assertEquals(ARMED_SCALE, scale())
        assertEquals(0f, angleNow)
        set(false)
        val back = sample { scale() }
        assertEquals(1f, scale(), "krymper: $back")
    }

    @Test
    fun `uppdatera följer dragningen och snurrar medan den hämtar`() {
        var pull = 0.5f
        val (turn, set) = run(false) { rememberSpin(it, { pull }, reduced = false)() }
        assertEquals(135f, turn())
        set(true)
        advance(250)
        val first = turn()
        advance(250)
        assertTrue(turn() != first, "snurrar: $first → ${turn()}")
        set(false)
        pull = 0f
        advance(50)
        assertEquals(0f, turn())
    }
}
