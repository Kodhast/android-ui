package se.kodhast.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import se.kodhast.ui.common.AuthGate
import se.kodhast.ui.common.DetailUiState
import se.kodhast.ui.common.EditorEvents
import se.kodhast.ui.common.EditorUiState
import se.kodhast.ui.common.ListUiState
import se.kodhast.ui.components.testing.TestTheme
import se.kodhast.ui.components.testing.sampleOffline
import se.kodhast.ui.theme.AppTheme
import se.kodhast.ui.theme.Spacing
import se.kodhast.ui.theme.Tone

/**
 * Lång text på en liten skärm (320 × 640 dp) vid textstorlek 100 och 130 % (#155): varje publik komponent ritas
 * med lång text och ett långt sammansatt ord. Ingen text får klippas av en förälder som inte rullar, och ingen text
 * får ta slut på höjden utan ellips. 130 % är vad apparnas skärmdumpar använder; 200 % provas inte (Mats beslut
 * 2026-12-19, kända fynd i #155).
 *
 * Bredden mäts inte med `didOverflowWidth`: Robolectric ger falsklarm för korta texter. I stället jämförs textens
 * hela yta med den synliga (klippt av föräldrarna), och höjden med `didOverflowHeight` och `didExceedMaxLines`.
 *
 * Textstorleken sätts med `@Config(fontScale)`, som telefonens inställning: en `LocalDensity` runt innehållet
 * når inte dialogernas och arkens egna fönster.
 *
 * README:s komponentlista och provets två listor ([cases] och [exceptions]) hålls lika av provet: en ny komponent
 * kommer med i ett av dem.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp-xxhdpi")
class LongTextBehaviorTest {

    @get:Rule
    val rule = createComposeRule()

    /**
     * Ett fall: innehållet, och vad som öppnar det som ligger ovanpå (en meny). [clipReason] = varför text i fallet
     * får klippas med flit (bara klippet; höjden provas ändå).
     */
    private class Case(val open: (() -> Unit)? = null, val clipReason: String? = null, val content: @Composable () -> Unit)

    @OptIn(ExperimentalMaterial3Api::class)
    private val cases: Map<String, Case> = mapOf(
        // Knappar och meny
        "AppButton" to sheet { AppButton(LONG, {}, Modifier.fillMaxWidth(), icon = R.drawable.ic_add, variant = ButtonVariant.Primary) },
        "AppMenu" to Case({ rule.onNodeWithContentDescription("Fler").performClick() }) {
            AppMenu(listOf(AppMenuItem(LONG, {}, R.drawable.ic_archive), AppMenuItem(WORD, {}, section = LONG)), contentDescription = "Fler")
        },
        "AppMenuPopup" to sheet { Box { AppMenuPopup(listOf(AppMenuItem(LONG, {}), AppMenuItem(WORD, {})), expanded = true, onDismiss = {}) } },
        "AddSplitButton" to sheet { AddSplitButton(LONG, {}, menu = listOf(AppMenuItem(LONG, {})).asSplitMenu()) },
        "DropdownPill" to Case({ rule.onNodeWithText(LONG).performClick() }) { Box { DropdownPill(LONG, listOf(AppMenuItem(WORD, {}), AppMenuItem(LONG, {}))) } },
        // Kort, rader och rubriker
        "AppCard" to sheet { AppCard { Text(LONG, style = AppTheme.typography.body) } },
        "SectionHeader" to sheet { AppCard { SectionHeader(LONG, icon = R.drawable.ic_box, count = "12 / 13") } },
        "ItemRow" to sheet {
            AppCard {
                ItemRow(LONG, subtitle = LONG, navigates = true, onClick = {}, trailing = { InfoPill(PILL) })
                ItemRow(LONG, subtitle = LONG, icon = R.drawable.ic_download, navigates = true, onClick = {})
                ItemRow(WORD, subtitle = WORD, overline = { InfoPill(PILL) })
            }
        },
        "ItemRowText" to sheet { CardSegment(top = true, bottom = true) { ItemRowText(LONG, LONG) } },
        "CardSegment" to sheet { CardSegment(top = true, bottom = true, onClick = {}) { ItemRowText(WORD, LONG, done = true) } },
        "PausableRow" to sheet { AppCard { PausableRow(LONG, LONG, PILL, active = true, onClick = {}, pillTone = Tone.Primary) } },
        "CheckRow" to sheet {
            AppCard {
                CheckRow(LONG, false, {}, subtitle = LONG, trailing = { InfoPill(PILL) })
                // Två rader med lång undertext blir högre än skärmen vid 130 %; den andra har en kort.
                CheckRow(LONG, false, {}, subtitle = "08:00", note = LONG, onClick = {}, menu = listOf(AppMenuItem(LONG, {})), below = { InfoPill(PILL) })
            }
        },
        "RadioRow" to sheet {
            AppCard {
                RadioRow(selected = true, onClick = {}, description = LONG) {
                    Text(LONG, Modifier.weight(1f), style = AppTheme.typography.itemTitle)
                    Text("+8,6 %", style = AppTheme.typography.body)
                }
            }
        },
        "SwitchRow" to sheet { AppCard { SwitchRow(LONG, true, {}, subtitle = LONG, icon = R.drawable.ic_bell) } },
        "DepartingItems" to sheet { AppCard { DepartingItems(listOf(LONG, WORD), key = { it }) { CheckRow(it, false, {}, subtitle = LONG) } } },
        "SwipeBackground" to sheet { SwipeBackground(WORD, R.drawable.ic_archive, Modifier.fillMaxWidth().height(ROW_HEIGHT)) },
        "SwipeToHide" to sheet { SwipeToHide(onHide = {}, label = WORD) { ItemRow(LONG, it, subtitle = LONG) } },
        "SwipeToDelete" to sheet { SwipeToDelete({}) { AppCard { ItemRow(LONG, subtitle = LONG) } } },
        "InfoPill" to sheet {
            InfoPill(LONG)
            InfoPill(WORD, icon = R.drawable.ic_chevron_right, onClick = {})
        },
        "PillRow" to sheet {
            AppCard {
                ItemRow(LONG, subtitle = LONG, trailing = {
                    PillRow {
                        InfoPill(PILL)
                        InfoPill("07:30")
                    }
                })
            }
        },
        "StatPill" to sheet {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                StatPill(R.drawable.ic_clock, "7 842", WORD, tone = Tone.Primary, modifier = Modifier.weight(1f))
                StatPill(R.drawable.ic_calendar, "62", LONG, tone = Tone.Primary, modifier = Modifier.weight(1f))
            }
            StatPill(R.drawable.ic_star, "2 saknas", LONG, Tone.Primary, Modifier.fillMaxWidth(), onClick = {}, action = "Ge åtkomst")
        },
        "StatPillGrid" to sheet { StatPillGrid(listOf(StatPillItem(R.drawable.ic_clock, "7 h 40 min", WORD), StatPillItem(R.drawable.ic_star, "7 842", LONG)), Tone.Primary) },
        "SectionCard" to sheet { SectionCard(LONG, icon = R.drawable.ic_check) { Text(LONG, style = AppTheme.typography.body) } },
        "KeyFigure" to sheet { Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) { repeat(3) { KeyFigure("+0,5", LONG, Modifier.weight(1f)) } } },
        "Foldout" to sheet {
            AppCard {
                Foldout(LONG, true, {}, summary = LONG, actions = { AppButton(WORD, {}, variant = ButtonVariant.Secondary, compact = true) }) {
                    Text(LONG, style = AppTheme.typography.body)
                }
            }
        },
        "SectionFoldout" to sheet {
            AppCard { SectionFoldout(LONG, true, {}, icon = R.drawable.ic_box, count = "12", emptyText = LONG) {} }
        },
        "CollapsibleHeader" to sheet { AppCard { CollapsibleHeader(true, {}) { Text(LONG, Modifier.weight(1f), style = AppTheme.typography.itemTitle) } } },
        "ExpandableContent" to sheet { ExpandableContent(true) { Text(LONG, style = AppTheme.typography.body) } },
        "NoteIndicator" to Case({ rule.onNodeWithContentDescription("Visa anteckning").performClick() }) { NoteIndicator(LONG.repeat(MANY), LONG) },
        "AccountAvatar" to sheet { AccountAvatar(WORD, {}, online = false) },
        "AccountMenu" to sheet { Box { AccountMenu(true, {}, AccountInfo(LONG, "$WORD@exempel.se"), WORD, {}, {}, onSignIn = null, onSignOut = {}) } },
        "AccountRow" to sheet { AppCard { AccountRow(LONG, "$WORD@exempel.se", photoUrl = null) } },
        "SignOutRow" to sheet { AppCard { SignOutRow(WORD, {}) } },
        // Fält, val och mängder
        "AppTextField" to sheet {
            AppTextField(LONG, {}, LONG, helper = LONG)
            AppTextField("", {}, WORD, error = LONG, suffix = WORD)
        },
        "SuggestionField" to sheet {
            SuggestionField(WORD, {}, LONG, suggestions = listOf(Suggestion(LONG, LONG, 0..4)), onPick = {}, footer = LONG)
        },
        "DateField" to sheet { DateField(LONG, null, {}, emptyLabel = LONG, onClear = {}) },
        "TimeField" to sheet { TimeField(LONG, LocalTime(18, 0), {}) },
        "TimePickerPopup" to Case(clipReason = "hjulen visar grannsiffrorna till hälften, som ett rullhjul") {
            TimePickerPopup(LocalTime(8, 30), LONG, onPick = {}, onDismiss = {})
        },
        "DayPicker" to sheet { ChipRow { DayPicker(setOf(DATE), DATE, {}) } },
        "AppCalendar" to sheet { AppCard { AppCalendar(DATE, {}, setOf(DATE), null, {}, today = DATE) } },
        "PickerField" to sheet { PickerField(LONG, "🦉", LONG, R.drawable.ic_edit, {}) },
        "DateTimeRow" to sheet { DateTimeRow(DATE, LocalTime(18, 0), {}, {}) },
        "DurationRow" to sheet { DurationRow(145, {}) },
        "ReminderTimeRow" to sheet { AppCard { ReminderTimeRow(LONG, LocalTime(9, 0), {}, enabled = true, onEnabledChange = {}) } },
        "NoteCard" to sheet { NoteCard(LONG.repeat(3), {}) },
        "LabeledGroup" to sheet { LabeledGroup(LONG, helper = LONG, error = LONG) { Text(LONG, style = AppTheme.typography.body) } },
        "GroupLabel" to sheet { GroupLabel(LONG) },
        "ChoiceChips" to sheet { ChoiceChips(listOf(LONG, WORD, "Kort"), WORD, {}, { it }, more = listOf(LONG)) },
        "FieldError" to sheet { FieldError(LONG) },
        "ChipRow" to sheet { ChipRow { listOf(LONG, WORD, "Alla").forEach { AppFilterChip(it, selected = it == WORD, onClick = {}) } } },
        "AppFilterChip" to sheet {
            ChipRow {
                AppFilterChip(LONG, selected = true, onClick = {})
                AppFilterChip(WORD, selected = false, onClick = {}, value = "7/10")
            }
        },
        "MoreChip" to Case({ rule.onNodeWithText(LONG).performClick() }) { Box(Modifier.padding(Spacing.l)) { MoreChip(LONG, listOf(AppMenuItem(LONG, {}), AppMenuItem(WORD, {}))) } },
        "ExampleChips" to sheet { ExampleChips(listOf(LONG, WORD), {}, chosen = WORD) },
        // Valen är korta som i apparna; ett långt val bryts på tre rader först vid 200 % (#155, rättas inte).
        "AppSegmentedChoice" to sheet {
            AppSegmentedChoice(listOf("Fast antal", "Per resenär", "Per N dagar"), 1, {}, segmentWidth = SegmentWidth.FitText)
            AppSegmentedChoice(listOf("Ljust", "Mörkt", "System"), 2, {})
        },
        "QuantityStepper" to sheet { QuantityStepper(12, {}, LONG, range = 1..24, showLabel = true) },
        "ValueTile" to sheet { ValueTile(LONG, LONG, supporting = LONG) },
        "UnknownValueNotice" to sheet { UnknownValueNotice() },
        "ValueRow" to sheet {
            AppCard {
                ValueRow(LONG, "+8,6 % · +32 860 kr", valueTone = Tone.Primary)
                ValueRow(WORD, "ca −3 000 kr", supportingLabel = LONG, valueMuted = true)
            }
        },
        "ShareBar" to sheet { AppCard { ShareBar(LONG, 0.52f, "52,0 %", target = 0.45f, targetValue = "45,0 %") } },
        "SelectField" to sheet { SelectField(LONG, listOf(LONG, WORD), LONG, { it }, {}, placeholder = LONG, clearOptionLabel = LONG) },
        "ChoiceGrid" to sheet {
            ChoiceGrid(EMOJI, EMOJI[1], {}, { LONG }, selectionRing = true) { item, _ -> Text(item, style = AppTheme.typography.body) }
        },
        "EmojiPicker" to sheet { EmojiPicker(EMOJI, EMOJI[1], {}) },
        "AppSlider" to sheet { AppSlider(LONG, 30, {}, valueText = "30 min", valueRange = 0..60, step = 5) },
        "DateStrip" to sheet { DateStrip(DATE, DATE, {}, {}, today = DATE, datesWithEntries = setOf(DATE), todayDone = true) },
        "DayTab" to sheet {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                DayTab(selected = true, onClick = {}, shape = AppTheme.shapes.smallTile, modifier = Modifier.weight(1f)) { DayTabWeekday(DATE) }
                DayTab(selected = false, onClick = {}, shape = AppTheme.shapes.smallTile, modifier = Modifier.weight(1f)) { DayTabWeekday(DATE) }
            }
        },
        "DayTabWeekday" to sheet { Row { repeat(DAYS) { DayTabWeekday(DATE, Modifier.weight(1f)) } } },
        "StepNavigation" to sheet {
            val pager = rememberPagerState { STEPS }
            Row(Modifier.fillMaxWidth()) { StepNavigation(pager, onSave = {}) }
        },
        // Inställningar och konto
        "SettingsCard" to sheet { SettingsCard(error = LONG) { ItemRow(LONG, subtitle = LONG, onClick = {}, navigates = true) } },
        "SettingsGroup" to sheet { SettingsGroup(LONG) { SettingsCard { SwitchRow(LONG, true, {}) } } },
        "AboutCard" to sheet { AboutCard(WORD, LONG) },
        "NoticeBanner" to sheet { NoticeBanner(LONG, R.drawable.ic_clock, {}, detail = LONG, action = WORD) },
        // Framsteg, laddning och navigering
        "AppProgress" to sheet {
            AppCard { AppProgress(9, 14, label = { _, _ -> LONG }, doneLabel = { LONG }) }
            AppProgress(4, 10, label = { _, _ -> LONG }, doneLabel = { LONG }, compact = true)
        },
        "AppPullToRefresh" to Case {
            AppPullToRefresh(false, {}, Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { repeat(MANY) { Text(LONG, style = AppTheme.typography.body) } }
            }
        },
        "MakerMark" to sheet { MakerMark() },
        "AppFloatingToolbar" to sheet {
            AppFloatingToolbar(
                items = listOf(ToolbarItem(WORD, R.drawable.ic_box), ToolbarItem(LONG, R.drawable.ic_person), ToolbarItem("Gemensamt", R.drawable.ic_note, badgeCount = 2)),
                selectedIndex = 1,
                onSelect = {},
                action = ToolbarAction(LONG, R.drawable.ic_add, listOf(AppMenuItem(LONG, {}))) {}
            )
        },
        "AppTopBar" to Case {
            Column {
                AppTopBar(LONG, size = TopBarSize.Small, onBack = {}, subtitle = LONG)
                AppTopBar(WORD, onBack = {}, subtitle = LONG)
            }
        },
        "AppHeader" to Case { AppHeader(LONG, TopAppBarDefaults.pinnedScrollBehavior(), subtitle = LONG, syncing = true, account = { AccountAvatar(LONG, onClick = {}) }) },
        // Dialog, ark, meddelanden
        "ConfirmDialog" to Case { ConfirmDialog(LONG, LONG.repeat(MANY), WORD, {}, {}, dismissLabel = WORD) },
        "DeleteConfirmDialog" to Case { DeleteConfirmDialog(DeleteAction(LONG, LONG.repeat(MANY)) {}, onDismiss = {}) },
        "DiscardChangesDialog" to Case { DiscardChangesDialog(onConfirm = {}, onDismiss = {}) },
        "LoadingDialog" to Case { LoadingDialog(LONG, LONG.repeat(3)) },
        "AppBottomSheet" to Case {
            AppBottomSheet(LONG, onDismiss = {}, subtitle = LONG, footer = { AppButton(WORD, {}, variant = ButtonVariant.Primary) }) {
                repeat(MANY) { Text(LONG, style = AppTheme.typography.body) }
            }
        },
        "AppSnackbarHost" to Case {
            val host = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { host.showSnackbar(LONG.repeat(2), actionLabel = "Ångra", duration = SnackbarDuration.Indefinite) }
            Box(Modifier.fillMaxSize()) { AppSnackbarHost(host) }
        },
        "EmptyState" to sheet { EmptyState(R.drawable.ic_box, LONG, LONG) { AppButton(WORD, {}, Modifier.fillMaxWidth(), variant = ButtonVariant.Primary) } },
        "LoadErrorState" to sheet { LoadErrorState(LONG, sampleOffline(), onRetry = {}) },
        // Inloggning och ramar
        "SignInScreen" to Case { SignInScreen(R.drawable.ic_box, WORD, LONG, LONG.repeat(3), busy = false, error = null, onErrorShown = {}, onSignIn = {}) },
        "UpdateRequiredScreen" to Case { UpdateRequiredScreen(LONG, LONG, "https://exempel.se") },
        "AuthGateHost" to Case { AuthGateHost(AuthGate.Ready, signIn = {}, updateRequired = {}) { Text(LONG, style = AppTheme.typography.body) } },
        "EntityListScreen" to Case {
            EntityListScreen(
                title = LONG,
                subtitle = LONG,
                state = ListUiState.Content(persistentListOf(LONG, WORD)),
                empty = EmptyContent(R.drawable.ic_box, LONG, LONG),
                add = AddAction(WORD, {}),
                key = { it },
                onBack = {},
                group = { ListGroup(LONG, count = "12 / 13") }
            ) { ItemRow(it, subtitle = LONG, onClick = {}) }
        },
        "EntityDetailScreen" to Case {
            EntityDetailScreen(
                state = DetailUiState.Content(LONG),
                header = { DetailHeader(it, LONG) },
                onBack = {},
                onEdit = {},
                menu = { listOf(AppMenuItem(LONG, {})) }
            ) { AppCard { ItemRow(LONG, subtitle = LONG) } }
        },
        "EntityEditScreen" to Case {
            EntityEditScreen(
                title = LONG,
                state = EditorUiState(value = LONG, errors = persistentMapOf(), isValid = true, isDirty = false),
                events = EditorEvents.None,
                onSave = {},
                onClose = {},
                onArchive = {},
                delete = DeleteAction(LONG, LONG) {}
            ) { AppTextField(LONG, {}, LONG, helper = LONG) }
        },
        "SettingsPage" to Case {
            SettingsPage(LONG, onBack = {}) {
                SettingsGroup(LONG) { SettingsCard { SwitchRow(LONG, checked = true, onCheckedChange = {}, subtitle = LONG) } }
                SettingsGroup(WORD) { AboutCard(WORD, LONG) }
            }
        }
    )

    /** Komponenter utan egen text att prova, eller som provas genom en annan komponent – med skälet. */
    private val exceptions: Map<String, String> = mapOf(
        "AppIconButton" to "ikon utan synlig text",
        "AccountMenuAvatar" to "avatar utan text när ingen är inloggad; menyn är AccountMenu, som provas",
        "BrandMark" to "märket är en bild",
        "FavoriteStar" to "ikon utan synlig text",
        "FavoriteMark" to "ikon utan synlig text",
        "VoteButton" to "ikonknapp utan synlig text",
        "VoteMark" to "ikon utan synlig text",
        "MorphingCheck" to "ikon utan synlig text",
        "SwitchControl" to "reglage utan synlig text (etiketten är bara för TalkBack)",
        "ExpandButton" to "ikonknapp utan synlig text",
        "StepIndicator" to "prickar utan text",
        "DayMarkerDot" to "prick utan text",
        "AppDivider" to "linje utan text",
        "AppLoading" to "laddningsindikator utan text",
        "Confetti" to "animation utan text",
        "ColorSwatchPicker" to "färgrutor utan synlig text",
        "LeadingSlot" to "plats för en ikon eller bild framför en rad",
        "IconCatalog" to "ikonerna med sina korta, fasta namn; galleriet rullar den",
        "UndoSnackbar" to "visas i AppSnackbarHost, som provas med lång text och knapp",
        "MessageSnackbar" to "visas i AppSnackbarHost, som provas med lång text och knapp",
        "ErrorSnackbar" to "visas i AppSnackbarHost, som provas med lång text och knapp",
        "AppUpdateSnackbar" to "visas i AppSnackbarHost, som provas med lång text och knapp",
        "AppUpdateNotice" to "data för AppHeader, AccountMenu och AboutCard, ingen egen komponent",
        "AppNavHost" to "i ui-navigation; ramen kring AppHeader och AppFloatingToolbar, som provas här",
        "ComponentGallery" to "i ui-navigation; galleriet av komponenterna, som provas här"
    )

    @Test
    fun `ingen text klipps eller tar slut på höjden vid 100 %`() = assertAllFit()

    @Test
    @Config(fontScale = 1.3f)
    fun `ingen text klipps eller tar slut på höjden vid 130 %`() = assertAllFit()

    @Test
    fun `provets listor och README-komponentlistan är lika`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "README.md").isFile && File(it, "ui-components").isDirectory }
        val listed = File(root, "README.md").readText().substringAfter("\n## Komponenter").substringBefore("\n## ").lineSequence()
            .mapNotNull { Regex("""^\| `(\w+)`""").find(it)?.groupValues?.get(1) }.toSet()
        assertEquals(emptySet(), cases.keys intersect exceptions.keys, "en komponent står både som fall och undantag")
        assertEquals(listed.sorted(), (cases.keys + exceptions.keys).sorted(), "README:s komponentlista mot provets fall och undantag")
    }

    private fun assertAllFit() {
        var current by mutableStateOf<String?>(null)
        rule.setContent { TestTheme { Box(Modifier.fillMaxSize()) { current?.let { cases.getValue(it).content() } } } }
        val problems = mutableListOf<String>()
        for ((name, case) in cases) {
            current = name
            rule.waitForIdle()
            case.open?.invoke()
            rule.waitForIdle()
            val texts = textNodes()
            if (texts.isEmpty()) problems += "$name: ingen text ritades"
            problems += texts.mapNotNull { textProblem(it, clipAllowed = case.clipReason != null) }.map { "$name: $it" }
            current = null
            rule.waitForIdle()
        }
        assertTrue(problems.isEmpty(), "Vid ${(rule.density.fontScale * PERCENT).toInt()} %:\n" + problems.joinToString("\n"))
    }

    private fun textNodes(): List<SemanticsNode> = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false)

    private fun textProblem(node: SemanticsNode, clipAllowed: Boolean): String? {
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.firstOrNull()?.takeIf { it.layoutInput.text.isNotBlank() } ?: return null
        val text = "\"${layout.layoutInput.text.text.take(TEXT_PREVIEW)}…\""
        val truncated = layout.didOverflowHeight || layout.multiParagraph.didExceedMaxLines
        if (truncated && (0 until layout.lineCount).none { layout.isLineEllipsized(it) }) return "$text tar slut på höjden utan ellips"
        // Ett textfält rullar sin text själv, efter markören.
        if (clipAllowed || SemanticsProperties.EditableText in node.config) return null
        val full = Rect(node.positionInRoot, node.size.toSize())
        val visible = node.boundsInRoot
        val tolerance = with(rule.density) { 1.dp.toPx() }
        val cut = full.width - visible.width > tolerance || full.height - visible.height > tolerance
        return if (cut && !node.hasScrollingAncestor()) "$text klipps av en förälder som inte rullar ($full → $visible)" else null
    }

    private fun SemanticsNode.hasScrollingAncestor(): Boolean = generateSequence(parent) { it.parent }.any {
        SemanticsProperties.VerticalScrollAxisRange in it.config || SemanticsProperties.HorizontalScrollAxisRange in it.config
    }

    /** Fallet i appens marginal, som på en skärm. */
    private fun sheet(content: @Composable ColumnScope.() -> Unit) = Case {
        Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m), content = content)
    }

    private companion object {
        const val LONG = "Ett namn som är alldeles för långt för att få plats på en rad i en liten telefon "
        const val WORD = "Läkemedelsförmånsnämndsbeslutsunderlag"

        // Det som står till höger i en rad (pill, värde) är kort, som i apparna: raden ger titeln det som blir över.
        const val PILL = "Planeras"
        val EMOJI = listOf("🦊", "🐻", "🐰", "🦉", "🐯", "🐢", "🦄", "🐧")
        const val TEXT_PREVIEW = 30
        const val PERCENT = 100
        const val MANY = 20
        const val DAYS = 7
        const val STEPS = 3
        val DATE = LocalDate(2026, 10, 2)
        val ROW_HEIGHT = 56.dp
    }
}
