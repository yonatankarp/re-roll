package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The random bot's command line over the d6 packs as they ship tells what the old command line told for the same
// arguments, line for line, and exits as it did.
class BotOnD6Test {
    private fun ran(vararg args: String): Pair<List<String>, Int> {
        val out = mutableListOf<String>()
        val code = botCommandLine(theD6Packs()).run(args.toList(), out::add) { out += "err $it" }
        return out to code
    }

    @Test
    fun `forty runs of each d6 adventure are told as the old bot told them`() {
        // Given
        val expected = listOf(
            "goblin-ambush: 40 runs", "  Final scenes: {\"village\":24,\"safe-road\":16}", "  Party defeats: 0",
            "  Unvisited scenes: none", "  Failures: 0",
            "haunted-house: 40 runs", "  Final scenes: {\"escape\":22,\"doors-seal\":18}", "  Party defeats: 0",
            "  Unvisited scenes: none", "  Failures: 0",
        ) to 0

        // When
        val actual = ran("40")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ten runs of the goblin ambush from the night seeds are told as the old bot told them`() {
        // Given
        val expected = listOf(
            "goblin-ambush: 10 runs", "  Final scenes: {\"safe-road\":6,\"village\":4}", "  Party defeats: 0",
            "  Unvisited scenes: none", "  Failures: 0",
        ) to 0

        // When
        val actual = ran("10", "goblin-ambush", "--seed-prefix=night")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `seven runs of the haunted house from an empty prefix are told as the old bot told them`() {
        // Given
        val expected = listOf(
            "haunted-house: 7 runs", "  Final scenes: {\"escape\":4,\"doors-seal\":3}", "  Party defeats: 0",
            "  Unvisited scenes: none", "  Failures: 0",
        ) to 0

        // When
        val actual = ran("7", "haunted-house", "--seed-prefix=")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one run of the goblin ambush leaves the village unvisited as the old bot found`() {
        // Given
        val expected = listOf(
            "goblin-ambush: 1 runs", "  Final scenes: {\"safe-road\":1}", "  Party defeats: 0",
            "  Unvisited scenes: village", "  Failures: 0",
        ) to 0

        // When
        val actual = ran("1", "goblin-ambush", "--seed-prefix=a", "--seed-prefix=b")

        // Then
        assertEquals(expected, actual)
    }
}
