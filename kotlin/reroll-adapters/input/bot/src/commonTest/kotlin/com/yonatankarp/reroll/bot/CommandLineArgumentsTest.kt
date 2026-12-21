package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.fixtures.Ran
import com.yonatankarp.reroll.bot.fixtures.aCrossroadsTo
import com.yonatankarp.reroll.bot.fixtures.aDeadEnd
import com.yonatankarp.reroll.bot.fixtures.deadEndFailure
import com.yonatankarp.reroll.bot.fixtures.ranWith
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The command line `[runs] [adventure] [--seed-prefix=<prefix>]`: how many runs, of which adventures, from which seeds.
class CommandLineArgumentsTest {
    private val crossroads = mapOf("crossroads" to aCrossroadsTo(EndReason.Ending))

    @Test
    fun `five hundred runs are played when none are asked for`() {
        // Given
        val expected = "crossroads: 500 runs"

        // When
        val actual = ranWith(trails = crossroads).out.first()

        // Then
        assertEquals(expected, actual)
    }

    // Each row writes the same kind of number another way: an exponent, a radix, spaces and line ends around it, a
    // point, a sign, a leading nought.
    @Test
    fun `runs written as any whole number from one are played that many times`() {
        // Given
        val asked = listOf(
            "1e2" to 100, "0x10" to 16, "0o17" to 15, "0B11" to 3, " 3" to 3, "\u00a03\ufeff" to 3, "\u20283\t" to 3,
            "3.0" to 3, "+3" to 3, ".3e1" to 3, "3." to 3, "30e-1" to 3, "010" to 10,
        )
        val expected = asked.map { (_, runs) -> "crossroads: $runs runs" }

        // When
        val actual = asked.map { (written, _) -> ranWith(written, trails = crossroads).out.first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs that are no whole number from one are refused and nothing is played`() {
        // Given
        val asked = listOf(
            "0", "-3", "1.5", "many", "", "-0x10", "0x", "1_0", "\u001c3", "\u200b3", "Infinity", "1e400", "3d", "1f", "0x1p3",
            "2147483648",
        )
        val expected = asked.map { Ran(emptyList(), listOf("The runs must be a whole number from 1 to 2147483647, not $it"), 2) }

        // When
        val actual = asked.map { ranWith(it, trails = crossroads) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every adventure listed is played in the order listed each from the first seed`() {
        // Given
        val trails = mapOf("pit" to aDeadEnd(), "crossroads" to aCrossroadsTo(EndReason.Ending), "abyss" to aDeadEnd())
        val expected = listOf("pit: 1 runs", "crossroads: 1 runs", "abyss: 1 runs") to listOf(deadEndFailure("bot-0"), deadEndFailure("bot-0"))

        // When
        val ran = ranWith("1", trails = trails)
        val actual = ran.out.filter { it.endsWith(" runs") } to ran.err

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure in any adventure fails the command line though a later one plays well`() {
        // Given
        val trails = mapOf("pit" to aDeadEnd(), "crossroads" to aCrossroadsTo(EndReason.Ending))
        val expected = 1

        // When
        val actual = ranWith("1", trails = trails).code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventure named is the only one played`() {
        // Given
        val trails = mapOf("pit" to aDeadEnd(), "crossroads" to aCrossroadsTo(EndReason.Ending), "crossroads-east" to aDeadEnd())
        val expected = Ran(listOf("crossroads: 2 runs", "  Final scenes: {\"beyond\":2}", "  Party defeats: 0", "  Unvisited scenes: unseen", "  Failures: 0"), emptyList(), 0)

        // When
        val actual = ranWith("2", "crossroads", trails = trails)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure named that is not listed is refused with the adventures there are and nothing is played`() {
        // Given
        val trails = mapOf("pit" to aDeadEnd(), "crossroads" to aCrossroadsTo(EndReason.Ending))
        val expected = Ran(emptyList(), listOf("No adventure is named crossroad; the adventures are pit, crossroads"), 2)

        // When
        val actual = ranWith("2", "crossroad", trails = trails)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure named where none is listed is refused saying there are none`() {
        // Given
        val expected = Ran(emptyList(), listOf("No adventure is named moors; the adventures are none"), 2)

        // When
        val actual = ranWith("2", "moors", trails = emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the seeds are numbered after the prefix named the first time it is named`() {
        // Given
        val expected = listOf(deadEndFailure("night-0"), deadEndFailure("night-1"))

        // When
        val actual = ranWith("--seed-prefix=night", "2", "--seed-prefix=day", trails = mapOf("pit" to aDeadEnd())).err

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty prefix numbers the seeds after bot`() {
        // Given
        val expected = listOf(deadEndFailure("bot-0"))

        // When
        val actual = ranWith("1", "--seed-prefix=", trails = mapOf("pit" to aDeadEnd())).err

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the options of the D&D bot it cannot play yet are refused for what they wait on and nothing is played`() {
        // Given
        val expected = listOf(
            Ran(emptyList(), listOf("--avoid-endings is not played yet: no session tells which choices end the adventure as the dice fall"), 2),
            Ran(emptyList(), listOf("--check is not played yet: no defeat bands are set"), 2),
        )

        // When
        val actual = listOf("--avoid-endings", "--check").map { ranWith("1", it, trails = crossroads) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option the command line does not know is refused and nothing is played`() {
        // Given
        val flags = listOf("--fast", "--seed-prefix", "--difficulty")
        val expected = flags.map { Ran(emptyList(), listOf("Unknown option $it"), 2) }

        // When
        val actual = flags.map { ranWith("1", it, trails = crossroads) }

        // Then
        assertEquals(expected, actual)
    }
}
