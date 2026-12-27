package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Challenge
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's challenge rating, its `cr`, is read onto the monster and kept to be read, as it plays nothing yet:
// nothing is told of it, written or not, and a rating no stat block prints is refused at its place.
class MonsterChallengeReadTest {
    @Test
    fun `the fractional ratings are read from their decimals`() {
        // Given
        val expected = listOf(0.125, 0.25, 0.5).map { Challenge(it) to emptyList<NotPlayedYet>() }

        // When
        val actual = listOf("0.125", "0.25", "0.5").map { aMonsterWith("cr: $it") }.map { it.monster.challenge to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rating of 0 and the whole ratings are read`() {
        // Given
        val expected = listOf(0.0, 1.0, 2.0, 17.0, 30.0).map(::Challenge)

        // When
        val actual = listOf("0", "1", "2", "17", "30").map { aMonsterWith("cr: $it").monster.challenge }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with no rating written has none and nothing is told`() {
        // Given
        val expected = null to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith()
        val actual = read.monster.challenge to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rating that is no number or not one printed is refused at its place`() {
        // Given
        val table = listOf(
            "'1/4'" to "0.cr: expected a number, found text",
            "-1" to "0.cr: must be at least 0",
            "0.3" to "0.cr: must be one of \"0\", \"0.125\", \"0.25\", \"0.5\"",
            "0.75" to "0.cr: must be one of \"0\", \"0.125\", \"0.25\", \"0.5\"",
            "1.5" to "0.cr: must be a whole number",
            "31" to "0.cr: must be at most 30",
            ".inf" to "0.cr: expected a number, found .inf",
        )
        val expected = table.map { (_, told) -> listOf(told) }

        // When
        val actual = table.map { (written, _) -> toldOfAMonsterWith("cr: $written").filter { it.startsWith("0.cr: ") } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every shipped stat block has the rating the SRD prints for it`() {
        // Given
        val shipped = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val printed = printedRatings()
        val expected = shipped.map { it.id to printed.getValue(it.name.lowercase()) }

        // When
        val actual = shipped.map { it.id to it.monster.challenge?.rating }

        // Then
        assertEquals(expected, actual)
    }

    // Each stat block's rating as the SRD 5.2.1 text prints it, by its name: the name, its size and type, its Armor
    // Class, and later its `CR` line. One whose rating it prints as None, or prints none, has none.
    private fun printedRatings(): Map<String, Double?> {
        val text = SRD52.parent.parent.parent.resolve("sources/srd52/text")
        val ratings = listOf("10-magic-items.txt", "11-monsters-and-animals.txt").flatMap { file ->
            val lines = text.resolve(file).readText().lines().map(String::trim)
            lines.indices.filter { SIZE_AND_TYPE.matches(lines[it]) && lines.getOrNull(it + 1)?.startsWith("AC ") == true }
                .map { at ->
                    val name = lines.subList(0, at).last(String::isNotEmpty).lowercase()
                    val rating = lines.drop(at).first { it.startsWith("CR ") }
                    name to RATING.find(rating)?.groupValues?.get(1)?.let(::decimal)
                }
        }.toMap()
        // The Apparatus of the Crab is an object the SRD gives statistics in its prose, with no rating.
        return ratings + ("apparatus of the crab" to null)
    }

    private fun decimal(rating: String): Double =
        rating.split('/').let { if (it.size == 1) it[0].toDouble() else it[0].toDouble() / it[1].toDouble() }

    private companion object {
        val SIZE_AND_TYPE = Regex("""^(Tiny|Small|Medium|Large|Huge|Gargantuan)\b.*,.*""")
        val RATING = Regex("""^CR (\d+(?:/\d+)?) \(""")
    }
}
