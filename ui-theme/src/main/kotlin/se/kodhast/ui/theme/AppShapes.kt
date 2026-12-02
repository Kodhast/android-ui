package se.kodhast.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Formerna – samma i alla appar (Mats beslut 2026-11-18: bara färger och typsnitt skiljer). [AppTheme]
 * använder alltid standardvärdena; appen kan inte ange egna.
 */
@Immutable
data class AppShapes(
    /** Kortens hörnradie – ger [card] och [cardSegment]. */
    val cardRadius: Dp = 22.dp,
    /** Rader och snackbars. Inuti ett kort följer radernas hörn kortets kurva ([insideCard]). */
    val row: Shape = RoundedCornerShape(18.dp),
    /** Rutor som inte är rader (kalenderns och datumremsans dag, värderutan, statpillen) – som raderna, men samma i ett kort. */
    val tile: Shape = RoundedCornerShape(18.dp),
    /** Pills, chips och knappar – helt rundade. */
    val pill: Shape = CircleShape,
    /** Textfält – rundare än Material-standard men tydligt ett fält, inte en knapp. */
    val field: Shape = RoundedCornerShape(14.dp),
    /** Menyer. */
    val menu: Shape = RoundedCornerShape(16.dp),
    /** Bottom sheet: rundat upptill. */
    val sheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    /** Liten ikonruta, t.ex. i en sektionsrubrik. */
    val smallTile: Shape = RoundedCornerShape(10.dp),
    /** Ikonrutan i ett tomt tillstånd – rundare än ett kort, för att den är större. */
    val iconTile: Shape = RoundedCornerShape(40.dp),
    /**
     * Röstansiktets platta (`VoteButton`, `VoteMark`): hörnen är en fjärdedel av sidan, så att plattan är samma
     * rundade kvadrat i alla storlekar (en fast radie blir en cirkel i det lilla märket).
     */
    val voteTile: Shape = RoundedCornerShape(percent = 25),
    /** Den flytande huvudknappen (FAB) och FAB-menyns stängknapp – Material 3:s storlek. */
    val fab: Shape = RoundedCornerShape(16.dp),
    /** Väljardialogerna (datum och tid) – Material 3:s storlek. */
    val dialog: Shape = RoundedCornerShape(28.dp)
) {
    /** Kortet. */
    val card: Shape = RoundedCornerShape(cardRadius)

    /**
     * Formerna inuti ett kort med [padding] luft: radernas hörn är kortets radie minus luften, så att raden och kortet
     * delar centrum och luften är lika bred runt hela hörnet (22 − 12 = 10; android-ui #145). Används via [InsideCard].
     */
    fun insideCard(padding: Dp): AppShapes = copy(row = RoundedCornerShape((cardRadius - padding).coerceAtLeast(0.dp)))

    // De fyra bitarna skapas en gång – en lat lista ber om en för varje rad.
    private val segments = listOf(false, true).flatMap { top -> listOf(false, true).map { bottom -> segment(top, bottom) } }

    /** En bit av ett kort som delas upp i rader (lat lista): rundad bara upptill och/eller nedtill. */
    fun cardSegment(top: Boolean, bottom: Boolean): Shape = segments[(if (top) 2 else 0) + if (bottom) 1 else 0]

    private fun segment(top: Boolean, bottom: Boolean): Shape = RoundedCornerShape(
        topStart = if (top) cardRadius else 0.dp,
        topEnd = if (top) cardRadius else 0.dp,
        bottomStart = if (bottom) cardRadius else 0.dp,
        bottomEnd = if (bottom) cardRadius else 0.dp
    )
}
