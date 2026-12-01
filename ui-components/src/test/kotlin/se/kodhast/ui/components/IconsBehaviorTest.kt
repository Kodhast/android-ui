package se.kodhast.ui.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import se.kodhast.ui.components.testing.TestTheme

@RunWith(RobolectricTestRunner::class)
class IconsBehaviorTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `libraryIcons är exakt ikonerna i IconsTest, sorterade`() {
        assertEquals(IconsTest.ICONS.keys.toList(), libraryIcons.map { it.first })
    }

    @Test
    fun `IconCatalog visar varje ikon med sitt namn`() {
        rule.setContent { TestTheme { IconCatalog() } }
        libraryIcons.forEach { (name, _) -> rule.onAllNodesWithContentDescription(name, substring = false).assertCountEquals(1) }
        rule.onNodeWithContentDescription("star_filled").assertExists()
    }
}
