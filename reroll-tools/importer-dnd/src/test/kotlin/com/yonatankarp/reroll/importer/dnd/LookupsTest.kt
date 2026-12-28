package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's tables looked up by a printed key, read from its saved page.
class LookupsTest {
    @Test
    fun `a key under a spanning label with an empty cell takes its own heading and columns from the next row`() {
        // Given
        val slugs = listOf("moss-thresholds")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by level is a lookup only where a column counts XP, as a check total is`() {
        // Given
        val slugs = listOf("moss-thresholds-2", "moss-thresholds-3")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with an open end that no die alone picks from is looked up`() {
        // Given
        val slugs = listOf("moss-thresholds-4")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table under a die that is no roll table is a lookup, halves apart`() {
        // Given
        val slugs = listOf("coal-shapes", "coal-shapes-2", "half-alone", "half-alone-2", "broken-tables", "broken-tables-2", "broken-tables-3")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by challenge rating is named by its caption, one by theme by its heading, rows with no key or the wrong length left out`() {
        // Given
        val slugs = listOf("random-moss-hoard", "moss-hoards")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table keyed by a size, a count, a colour or a game is a lookup, the key read in any case`() {
        // Given
        val slugs = listOf("moss-by-monster-size", "moss-by-average-civilian-deaths-group", "moss-by-pool-color", "moss-by-tithe-game")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name or item table is a lookup only by a column that tells it is one`() {
        // Given
        val slugs = listOf("high-moss", "moss-evolution", "moss-attunement")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll for each level band under a die label over every column is keyed by its first band`() {
        // Given
        val slugs = listOf("moss-rarities")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grouped table keeps its rows when its label row has fewer cells than its columns`() {
        // Given
        val slugs = listOf("moss-awarded")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key with its own heading under a spanning label takes its columns from the next row`() {
        // Given
        val slugs = listOf("moss-labelled")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label row over a key row starting the table makes the next row the key's`() {
        // Given
        val slugs = listOf("encounter-xp-budget-per-character")
        val expected = TablesPage.expected("ember-tables", "lookups", slugs)

        // When
        val actual = TablesPage.actual("ember-tables", "lookups", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other table is looked up, not a roll table, a roster, a price list, a table with no columns or no row with a key, or a roll label over a key of its own`() {
        // Given
        val expected = TablesPage.expectedSlugs("ember-tables", "lookups")

        // When
        val actual = TablesPage.slugs("ember-tables", "lookups")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each line break in a key's heading reads as a space`() {
        // Given
        val html = "<html><body><h4>Ember Moods</h4><table><tr><th>3d6 +<br>Wis<br/>mod</th><th>Mood</th></tr>" +
            "<tr><td>3 or lower</td><td>Cinders</td></tr><tr><td>4 or higher</td><td>Sparks</td></tr></table></body></html>"
        val expected = "3d6 + Wis mod"

        // When
        val actual = (parseLookupsFromHtml(html, "ember").single().entry as Value.Mapping)["keyedBy"]

        // Then
        assertEquals(expected, (actual as Value.Text).text)
    }

    @Test
    fun `a spanning label over several columns keeps the rows under it, its key spanning both heading rows`() {
        // Given
        val html = "<html><body><h4>Ember Wardens</h4><table><thead><tr><th rowspan=\"2\">Character Level</th>" +
            "<th colspan=\"3\">— Wardens —</th></tr><tr><th>One</th><th>Two</th><th>Three</th></tr></thead>" +
            "<tbody><tr><td>1st</td><td>4</td><td>3</td><td>2</td></tr><tr><td>2nd</td><td>5</td><td>4</td><td>3</td></tr></tbody></table></body></html>"
        val expected = listOf("Character Level", "One|Two|Three", "1st:4|3|2", "2nd:5|4|3")

        // When
        val entry = parseLookupsFromHtml(html, "ember").single().entry as Value.Mapping
        fun texts(value: Value?) = (value as Value.Sequence).items.joinToString("|") { (it as Value.Text).text }
        val rows = (entry["rows"] as Value.Sequence).items.map { row ->
            row as Value.Mapping
            "${(row["key"] as Value.Text).text}:${texts(row["cells"])}"
        }
        val actual = listOf((entry["keyedBy"] as Value.Text).text, texts(entry["columns"])) + rows

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a footnote row under a lookup, one cell spanning the row or nothing past its first, is no row`() {
        // Given
        fun page(footnote: String) = "<html><body><h4>Ember Hues</h4><table><thead><tr><th>Color</th><th>Mood</th><th>Heat</th></tr></thead>" +
            "<tbody><tr><td>Red</td><td>Calm*</td><td>Low</td></tr><tr><td>Blue</td><td>Wary</td><td>High</td></tr></tbody><tfoot>$footnote</tfoot></table></body></html>"
        val footnotes = listOf("<tr><td colspan=\"3\">*Made-up note.</td></tr>", "<tr><td>*Made-up note.</td><td></td><td></td></tr>")
        val expected = listOf(listOf("Red", "Blue"), listOf("Red", "Blue"))

        // When
        val actual = footnotes.map { footnote ->
            ((parseLookupsFromHtml(page(footnote), "ember").single().entry as Value.Mapping)["rows"] as Value.Sequence).items.map { row ->
                ((row as Value.Mapping)["key"] as Value.Text).text
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lookup's footnotes are drafted as printed, each with its mark, the cells keep theirs and a ragged row is none`() {
        // Given
        fun page(foot: String) = "<html><body><h4>Ember Hues</h4><table><thead><tr><th>Color</th><th>Mood</th><th>Heat</th></tr></thead>" +
            "<tbody><tr><td>Red</td><td>Calm*</td><td>Low†</td></tr></tbody>$foot</table></body></html>"
        val feet = listOf(
            "<tfoot><tr><td colspan=\"3\">*Only by day.</td></tr><tr><td>†Only by <em>night</em>.</td><td></td><td></td></tr></tfoot>",
            "<tfoot><tr><td colspan=\"3\">*Only by day. <br> †See the *moon* chart.<br>‡Never.</td></tr><tr><td>§Ask.</td></tr></tfoot>",
            "<tfoot><tr><td></td><td></td><td></td></tr><tr><td>Ragged</td></tr></tfoot>",
            "",
        )
        val expected = listOf(
            "Calm*|Low†" to listOf("*Only by day.", "†Only by night."),
            "Calm*|Low†" to listOf("*Only by day.", "†See the *moon* chart.", "‡Never.", "§Ask."),
            "Calm*|Low†" to null,
            "Calm*|Low†" to null,
        )

        // When
        fun texts(value: Value?) = (value as Value.Sequence?)?.items?.map { (it as Value.Text).text }
        val actual = feet.map { foot ->
            val entry = parseLookupsFromHtml(page(foot), "ember").single().entry as Value.Mapping
            val row = (entry["rows"] as Value.Sequence).items.single() as Value.Mapping
            texts(row["cells"]).orEmpty().joinToString("|") to texts(entry["footnotes"])
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row with nothing past its key stays a row above the table's end, and at its end when its key is a number`() {
        // Given
        val html = "<html><body><h4>Ember Hues</h4><table><tr><th>Color</th><th>Mood</th><th>Heat</th></tr>" +
            "<tr><td>Red</td><td>Calm</td><td>Low</td></tr><tr><td>Grey</td><td></td><td></td></tr>" +
            "<tr><td>Blue</td><td>Wary</td><td>High</td></tr><tr><td>12</td><td></td><td></td></tr></table></body></html>"
        val expected = listOf("Red", "Grey", "Blue", "12")

        // When
        val actual = ((parseLookupsFromHtml(html, "ember").single().entry as Value.Mapping)["rows"] as Value.Sequence).items.map { row ->
            ((row as Value.Mapping)["key"] as Value.Text).text
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each lookups entry prints into its draft as recorded`() {
        // Given
        val expected = TablesPage.expectedYaml("ember-tables", "lookups")

        // When
        val actual = TablesPage.yaml("ember-tables", "lookups")

        // Then
        assertEquals(expected, actual)
    }
}
