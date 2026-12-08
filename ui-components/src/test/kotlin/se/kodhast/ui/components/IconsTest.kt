package se.kodhast.ui.components

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Ikonerna i alla appar kommer härifrån (#134). Källan är listan [ICONS] (bibliotekets namn → Lucide-ikonen)
 * och Lucides original i `icons/lucide/` (ISC, se `icons/lucide/LICENSE`), plus Kodhästs egna ikoner i
 * `icons/kodhast/` (värdet `kodhast/<namn>`, i Lucides ram; t.ex. röstansiktena, #138). Testet skriver ur dem
 * - `ui-components/src/main/res/drawable/ic_<namn>.xml` för Compose och
 * - `icons.svg` i roten, en sprite med en `<symbol id="<namn>">` per ikon för webbiblioteket (Kodhast/web-ui),
 * och faller om någon fil inte stämmer. Skriv om dem med
 * `UPDATE_ICONS=1 ./gradlew :ui-components:testDebugUnitTest --tests '*IconsTest'` och checka in dem.
 *
 * Ny ikon: kopiera Lucides SVG (samma version, lucide-static) till `icons/lucide/` och lägg en rad i [ICONS].
 * Ett element med `fill="currentColor"` ritas fyllt utan streck (Kodhästs prickar); resten som linjer.
 * Två namn får peka på samma Lucide-ikon, så att en app kan behålla sitt namn när den byter till biblioteket.
 */
class IconsTest {

    @Test
    fun ikonernaÄrGenereradeUrLucide() {
        val update = System.getenv("UPDATE_ICONS") == "1"
        val drawables = File("src/main/res/drawable")
        val wrong = mutableListOf<String>()
        ICONS.forEach { (name, icon) ->
            val file = File(drawables, "ic_$name.xml")
            val expected = vector(icon, name in FILLED)
            if (update) file.writeText(expected)
            if (!file.exists() || file.readText() != expected) wrong += file.name
        }
        assertTrue(wrong.isEmpty(), "Inaktuella ikoner: $wrong – skriv om dem med UPDATE_ICONS=1 (se klassens kommentar)")

        val sprite = File("../icons.svg")
        val expectedSprite = sprite()
        if (update) sprite.writeText(expectedSprite)
        assertEquals(expectedSprite, sprite.readText(), "icons.svg är inaktuell – skriv om den med UPDATE_ICONS=1")
    }

    @Test
    fun allaIkonerIBiblioteketKommerFrånListan() {
        val handwritten = File("src/main/res/drawable").listFiles().orEmpty()
            .map { it.name }
            .filter { it.startsWith("ic_") && it.removePrefix("ic_").removeSuffix(".xml") !in ICONS }
        assertTrue(handwritten.isEmpty(), "Ikoner utanför IconsTest.ICONS: $handwritten – en källa för ikonerna (#134)")
    }

    @Test
    fun varjeKällikonFinnsOchAnvänds() {
        val files = listOf("lucide", "kodhast").flatMap { dir ->
            File("../icons/$dir").listFiles().orEmpty().map { it.name }.filter { it.endsWith(".svg") }.map { "$dir/$it" }
        }.toSet()
        val used = ICONS.values.map { source(it) }.toSet()
        assertEquals(used.sorted(), files.sorted(), "icons/ ska ha exakt de källikoner ICONS använder")
    }

    /** Källfilen för ett värde i [ICONS]: `kodhast/<namn>` i `icons/kodhast/`, annars Lucides i `icons/lucide/`. */
    private fun source(icon: String): String = if ("/" in icon) "$icon.svg" else "lucide/$icon.svg"

    private fun vector(icon: String, filled: Boolean): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("<!-- ${origin(icon, filled)}. Genererad av IconsTest – ändra inte för hand. -->")
        appendLine("""<vector xmlns:android="http://schemas.android.com/apk/res/android"""")
        appendLine("""    android:width="24dp"""")
        appendLine("""    android:height="24dp"""")
        appendLine("""    android:viewportWidth="24"""")
        appendLine("""    android:viewportHeight="24">""")
        paths(icon).forEach { (d, solid) ->
            appendLine("    <path")
            appendLine("""        android:pathData="${androidPath(d)}"""")
            appendLine("""        android:fillColor="${if (filled || solid) "#FF000000" else "#00000000"}"""")
            if (solid) {
                appendLine("""        android:strokeWidth="0" />""")
                return@forEach
            }
            appendLine("""        android:strokeColor="#FF000000"""")
            appendLine("""        android:strokeWidth="2"""")
            appendLine("""        android:strokeLineCap="round"""")
            appendLine("""        android:strokeLineJoin="round" />""")
        }
        appendLine("</vector>")
    }

    private fun sprite(): String = buildString {
        appendLine("""<svg xmlns="http://www.w3.org/2000/svg">""")
        appendLine("<!-- Lucide $LUCIDE_VERSION (ISC, se icons/lucide/LICENSE) som android-ui:s ikoner. Genererad av IconsTest – ändra inte för hand. -->")
        ICONS.forEach { (name, icon) ->
            val fill = if (name in FILLED) "currentColor" else "none"
            append("""<symbol id="${name.replace('_', '-')}" viewBox="0 0 24 24">""")
            append("""<g fill="$fill" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">""")
            paths(icon).forEach { (d, solid) -> append(if (solid) """<path d="$d" fill="currentColor" stroke="none"/>""" else """<path d="$d"/>""") }
            appendLine("</g></symbol>")
        }
        appendLine("</svg>")
    }

    /** Rubriken i en genererad ikon: varifrån den kommer. */
    private fun origin(icon: String, filled: Boolean): String {
        val fill = if (filled) ", fylld" else ""
        return if ("/" in icon) "Kodhäst \"${icon.substringAfter('/')}\"$fill" else "Lucide $LUCIDE_VERSION \"$icon\"$fill (ISC)"
    }

    /**
     * Källans element som stigar: `path` som den är, cirklar, ellipser, rektanglar och linjer omräknade – och om
     * elementet är fyllt (`fill="currentColor"`).
     */
    private fun paths(icon: String): List<Pair<String, Boolean>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("../icons/${source(icon)}"))
        val root = doc.documentElement
        return (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }.map { e ->
            fun n(a: String) = e.getAttribute(a).ifEmpty { "0" }.toDouble()
            val d = when (e.tagName) {
                "path" -> e.getAttribute("d")

                "circle" -> ellipse(n("cx"), n("cy"), n("r"), n("r"))

                "ellipse" -> ellipse(n("cx"), n("cy"), n("rx"), n("ry"))

                "rect" -> rect(n("x"), n("y"), n("width"), n("height"), e.getAttribute("rx"), e.getAttribute("ry"))

                "line" -> "M${f(n("x1"))} ${f(n("y1"))}L${f(n("x2"))} ${f(n("y2"))}"

                "polyline", "polygon" -> {
                    val p = e.getAttribute("points").trim().split(Regex("[\\s,]+")).chunked(2).joinToString("L") { "${it[0]} ${it[1]}" }
                    "M$p" + if (e.tagName == "polygon") "z" else ""
                }

                else -> error("$icon: elementet ${e.tagName} stöds inte")
            }
            d to (e.getAttribute("fill") == "currentColor")
        }
    }

    private fun ellipse(cx: Double, cy: Double, rx: Double, ry: Double): String = "M${f(cx - rx)} ${f(cy)}a${f(rx)} ${f(ry)} 0 1 0 ${f(2 * rx)} 0a${f(rx)} ${f(ry)} 0 1 0 ${f(-2 * rx)} 0"

    private fun rect(x: Double, y: Double, w: Double, h: Double, rxAttr: String, ryAttr: String): String {
        val rx = (rxAttr.ifEmpty { ryAttr }.ifEmpty { "0" }).toDouble()
        val ry = (ryAttr.ifEmpty { rxAttr }.ifEmpty { "0" }).toDouble()
        if (rx == 0.0) return "M${f(x)} ${f(y)}h${f(w)}v${f(h)}h${f(-w)}z"
        return "M${f(x + rx)} ${f(y)}h${f(w - 2 * rx)}a${f(rx)} ${f(ry)} 0 0 1 ${f(rx)} ${f(ry)}" +
            "v${f(h - 2 * ry)}a${f(rx)} ${f(ry)} 0 0 1 ${f(-rx)} ${f(ry)}" +
            "h${f(-(w - 2 * rx))}a${f(rx)} ${f(ry)} 0 0 1 ${f(-rx)} ${f(-ry)}" +
            "v${f(-(h - 2 * ry))}a${f(rx)} ${f(ry)} 0 0 1 ${f(rx)} ${f(-ry)}z"
    }

    /**
     * Stigen som Androids egen vektortolk läser den: SVG tillåter bågflaggor utan mellanrum (`a6 6 0 01-8.943 0`), men
     * plattformens `PathParser` – den som ritar notisernas ikoner, till skillnad från Compose – läser `01` som ett tal, får
     * sex värden i stället för sju och ritar ingenting. Bågarnas värden skrivs därför ut med mellanrum, en flagga per siffra.
     * Spriten för webben behåller Lucides original.
     */
    private fun androidPath(d: String): String = ARC.replace(d) { m -> m.groupValues[1] + arcValues(m.groupValues[2]).joinToString(" ") }

    /** Värdena efter ett `a`/`A`: grupper om sju, där fjärde och femte är flaggor på en siffra var. */
    private fun arcValues(s: String): List<String> {
        val values = mutableListOf<String>()
        var i = 0
        while (true) {
            while (i < s.length && (s[i].isWhitespace() || s[i] == ',')) i++
            if (i >= s.length) return values
            val value = if (values.size % 7 in 3..4) s.substring(i, i + 1) else checkNotNull(NUMBER.find(s, i)?.takeIf { it.range.first == i }) { "Ogiltig båge: $s" }.value
            values += value
            i += value.length
        }
    }

    private fun f(v: Double): String = if (v == Math.rint(v)) v.toLong().toString() else v.toString()

    companion object {
        const val LUCIDE_VERSION = "1.84.0"

        private val ARC = Regex("([aA])([^a-zA-Z]*)")
        private val NUMBER = Regex("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?")

        /** Bibliotekets namn (utan `ic_`) → Lucide-ikonen eller `kodhast/<namn>` (egen). Sorterad efter namn. */
        val ICONS: Map<String, String> = sortedMapOf(
            "account_about" to "info",
            "account_gallery" to "layout-grid",
            "account_settings" to "settings",
            "activity" to "activity",
            "add" to "plus",
            "archive" to "archive",
            "arrow_back" to "arrow-left",
            "bell" to "bell",
            "block" to "ban",
            "book" to "book-open",
            "box" to "package",
            "calendar" to "calendar",
            "chart" to "chart-line",
            "check" to "check",
            "chevron_left" to "chevron-left",
            "chevron_right" to "chevron-right",
            "clock" to "clock",
            "close" to "x",
            "cloud_upload" to "cloud-upload",
            "database" to "database",
            "decisions" to "scale",
            "delete" to "trash-2",
            "download" to "download",
            "eco" to "leaf",
            "edit" to "pencil",
            "event" to "calendar-days",
            "expand_more" to "chevron-down",
            "family_items" to "users",
            "file" to "file",
            "flame" to "flame",
            "heart" to "heart",
            "holdings" to "wallet",
            "info" to "info",
            "list" to "list",
            "lock" to "lock",
            "login" to "log-in",
            "logout" to "log-out",
            "luggage" to "luggage",
            "medication" to "pill-bottle",
            "mood" to "smile",
            "moon" to "moon",
            "more_vert" to "ellipsis-vertical",
            "note" to "notebook-pen",
            "notifications_off" to "bell-off",
            "overview" to "layout-dashboard",
            "person" to "user",
            "pill" to "pill",
            "receipt" to "receipt",
            "refresh" to "refresh-cw",
            "remove" to "minus",
            "restore" to "history",
            "route" to "route",
            "run" to "footprints",
            "search" to "search",
            "settings" to "settings",
            "star" to "star",
            "star_filled" to "star",
            "steps" to "footprints",
            "sun" to "sun",
            "thermometer" to "thermometer",
            "toggle_off" to "toggle-left",
            "toggle_on" to "toggle-right",
            "trend" to "chart-line",
            "trending_up" to "trending-up",
            "unarchive" to "archive-restore",
            "upload" to "upload",
            "visibility_off" to "eye-off",
            "vote_down" to "kodhast/vote-down",
            "vote_neutral" to "kodhast/vote-neutral",
            "vote_none" to "kodhast/vote-none",
            "vote_up" to "kodhast/vote-up",
            "warning" to "triangle-alert",
            "watch" to "watch",
            "widgets" to "layout-grid",
            "wifi_off" to "wifi-off"
        )

        /** Ikoner som ritas fyllda (valt läge). */
        val FILLED = setOf("star_filled")
    }
}
