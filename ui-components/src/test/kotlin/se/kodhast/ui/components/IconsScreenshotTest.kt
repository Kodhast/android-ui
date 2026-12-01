package se.kodhast.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import se.kodhast.ui.components.testing.captureLightAndDark
import se.kodhast.ui.theme.Spacing

/** Skärmdump (ljust + mörkt) av alla bibliotekets ikoner (#134). */
@RunWith(RobolectricTestRunner::class)
class IconsScreenshotTest {

    @Test
    @Config(qualifiers = "w411dp-h1100dp-mdpi")
    fun `IconCatalog - alla ikoner`() = captureLightAndDark("IconCatalog_alla") {
        IconCatalog(Modifier.padding(Spacing.m))
    }
}
