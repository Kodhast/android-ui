package se.kodhast.ui.components

import android.graphics.drawable.VectorDrawable
import androidx.core.content.ContextCompat
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/**
 * Varje ikon går att rita med plattformens egen vektortolk, inte bara med Compose: systemet ritar notisernas,
 * genvägarnas och widgetarnas ikoner med `VectorDrawable`, och en stig den inte kan läsa gör att notisen aldrig visas.
 * `GraphicsMode.NATIVE` ger den riktiga tolken.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconsPlatformTest {

    @Test
    fun `varje ikon går att rita som VectorDrawable`() {
        val context = RuntimeEnvironment.getApplication()
        val failed = IconsTest.ICONS.keys.filter { name ->
            val id = R.drawable::class.java.getField("ic_$name").getInt(null)
            runCatching { ContextCompat.getDrawable(context, id) as VectorDrawable }.isFailure
        }
        assertTrue(failed.isEmpty(), "Ikoner som plattformen inte kan rita: $failed")
    }
}
