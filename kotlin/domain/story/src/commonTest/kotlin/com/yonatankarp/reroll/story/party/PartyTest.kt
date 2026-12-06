package com.yonatankarp.reroll.story.party

import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.story.fixtures.refusal
import kotlin.test.Test
import kotlin.test.assertEquals

private val OWN = listOf(Companion("Ash", "they/them"), Companion("Birch", "she/her"), Companion("Cole", "he/him"))

// The parties the oracle draws from, by the names it gives them. A party that says nothing is of four, from the
// game's own six companions.
private val PARTIES: Map<String, () -> Party> = mapOf(
    "default" to { Party() },
    "size 1" to { Party(size = 1) },
    "size 2" to { Party(size = 2) },
    "size 7" to { Party(size = 7) },
    "own, default size" to { Party(candidates = OWN) },
    "own, size 2" to { Party(2, OWN) },
    "own, size 3" to { Party(3, OWN) },
    "own, size 1" to { Party(1, OWN) },
)

/** The companions one party draws with dice of one seed, under the ids they play by, and what the dice rolled. */
private class Drawn(
    val seed: String,
    val party: String,
    val companions: List<Pair<String, Companion>>,
    val rolls: List<Dice.Roll>,
) {
    val name = "$seed, $party"
}

private fun drawn(seed: String, party: String, companions: List<Pair<String, Companion>>, rolls: List<Dice.Roll>) =
    Drawn(seed, party, companions, rolls)

// "the companions drawn" rows of oracle-story8.ts, as it prints them for Kotlin.
private val DRAWN = listOf(
    // <drawn>
    drawn(
        "oracle:world", "default",
        listOf(
            "companion-1" to Companion("Bram", "they/them"), "companion-2" to Companion("Tobin", "he/him"),
            "companion-3" to Companion("Oren", "he/him"),
        ),
        listOf(Dice.Roll(6, 4), Dice.Roll(5, 1), Dice.Roll(4, 1)),
    ),
    drawn("oracle:world", "size 1", emptyList(), emptyList()),
    drawn("oracle:world", "size 2", listOf("companion-1" to Companion("Bram", "they/them")), listOf(Dice.Roll(6, 4))),
    drawn(
        "oracle:world", "size 7",
        listOf(
            "companion-1" to Companion("Bram", "they/them"), "companion-2" to Companion("Tobin", "he/him"),
            "companion-3" to Companion("Oren", "he/him"), "companion-4" to Companion("Sera", "she/her"),
            "companion-5" to Companion("Ivy", "she/her"), "companion-6" to Companion("Lys", "she/her"),
        ),
        listOf(Dice.Roll(6, 4), Dice.Roll(5, 1), Dice.Roll(4, 1), Dice.Roll(3, 0), Dice.Roll(2, 1), Dice.Roll(1, 0)),
    ),
    drawn(
        "oracle:world", "own, default size",
        listOf(
            "companion-1" to Companion("Birch", "she/her"), "companion-2" to Companion("Cole", "he/him"),
            "companion-3" to Companion("Ash", "they/them"),
        ),
        listOf(Dice.Roll(3, 1), Dice.Roll(2, 1), Dice.Roll(1, 0)),
    ),
    drawn(
        "oracle:world", "own, size 2", listOf("companion-1" to Companion("Birch", "she/her")), listOf(Dice.Roll(3, 1)),
    ),
    drawn(
        "oracle:world", "own, size 3",
        listOf("companion-1" to Companion("Birch", "she/her"), "companion-2" to Companion("Cole", "he/him")),
        listOf(Dice.Roll(3, 1), Dice.Roll(2, 1)),
    ),
    drawn("oracle:world", "own, size 1", emptyList(), emptyList()),
    drawn(
        "seed-2:world", "default",
        listOf(
            "companion-1" to Companion("Ivy", "she/her"), "companion-2" to Companion("Bram", "they/them"),
            "companion-3" to Companion("Tobin", "he/him"),
        ),
        listOf(Dice.Roll(6, 5), Dice.Roll(5, 4), Dice.Roll(4, 1)),
    ),
    drawn("seed-2:world", "size 1", emptyList(), emptyList()),
    drawn("seed-2:world", "size 2", listOf("companion-1" to Companion("Ivy", "she/her")), listOf(Dice.Roll(6, 5))),
    drawn(
        "seed-2:world", "size 7",
        listOf(
            "companion-1" to Companion("Ivy", "she/her"), "companion-2" to Companion("Bram", "they/them"),
            "companion-3" to Companion("Tobin", "he/him"), "companion-4" to Companion("Oren", "he/him"),
            "companion-5" to Companion("Sera", "she/her"), "companion-6" to Companion("Lys", "she/her"),
        ),
        listOf(Dice.Roll(6, 5), Dice.Roll(5, 4), Dice.Roll(4, 1), Dice.Roll(3, 1), Dice.Roll(2, 0), Dice.Roll(1, 0)),
    ),
    drawn(
        "seed-2:world", "own, default size",
        listOf(
            "companion-1" to Companion("Cole", "he/him"), "companion-2" to Companion("Birch", "she/her"),
            "companion-3" to Companion("Ash", "they/them"),
        ),
        listOf(Dice.Roll(3, 2), Dice.Roll(2, 1), Dice.Roll(1, 0)),
    ),
    drawn("seed-2:world", "own, size 2", listOf("companion-1" to Companion("Cole", "he/him")), listOf(Dice.Roll(3, 2))),
    drawn(
        "seed-2:world", "own, size 3",
        listOf("companion-1" to Companion("Cole", "he/him"), "companion-2" to Companion("Birch", "she/her")),
        listOf(Dice.Roll(3, 2), Dice.Roll(2, 1)),
    ),
    drawn("seed-2:world", "own, size 1", emptyList(), emptyList()),
    drawn(
        "ford:world", "default",
        listOf(
            "companion-1" to Companion("Tobin", "he/him"), "companion-2" to Companion("Oren", "he/him"),
            "companion-3" to Companion("Sera", "she/her"),
        ),
        listOf(Dice.Roll(6, 1), Dice.Roll(5, 1), Dice.Roll(4, 0)),
    ),
    drawn("ford:world", "size 1", emptyList(), emptyList()),
    drawn("ford:world", "size 2", listOf("companion-1" to Companion("Tobin", "he/him")), listOf(Dice.Roll(6, 1))),
    drawn(
        "ford:world", "size 7",
        listOf(
            "companion-1" to Companion("Tobin", "he/him"), "companion-2" to Companion("Oren", "he/him"),
            "companion-3" to Companion("Sera", "she/her"), "companion-4" to Companion("Ivy", "she/her"),
            "companion-5" to Companion("Bram", "they/them"), "companion-6" to Companion("Lys", "she/her"),
        ),
        listOf(Dice.Roll(6, 1), Dice.Roll(5, 1), Dice.Roll(4, 0), Dice.Roll(3, 2), Dice.Roll(2, 1), Dice.Roll(1, 0)),
    ),
    drawn(
        "ford:world", "own, default size",
        listOf(
            "companion-1" to Companion("Birch", "she/her"), "companion-2" to Companion("Ash", "they/them"),
            "companion-3" to Companion("Cole", "he/him"),
        ),
        listOf(Dice.Roll(3, 1), Dice.Roll(2, 0), Dice.Roll(1, 0)),
    ),
    drawn("ford:world", "own, size 2", listOf("companion-1" to Companion("Birch", "she/her")), listOf(Dice.Roll(3, 1))),
    drawn(
        "ford:world", "own, size 3",
        listOf("companion-1" to Companion("Birch", "she/her"), "companion-2" to Companion("Ash", "they/them")),
        listOf(Dice.Roll(3, 1), Dice.Roll(2, 0)),
    ),
    drawn("ford:world", "own, size 1", emptyList(), emptyList()),
    // </drawn>
)

private fun named(count: Int) = List(count) { Companion("N$it", "they/them") }

class PartyTest {
    // rollCompanions in engine/story/companions.ts: one roll for each place beside the player's, below the number
    // of companions not yet drawn, so nobody comes twice; the first drawn is companion-1. A party of one rolls
    // nothing.
    @Test
    fun `a companion is drawn for every place beside the players and nobody twice`() {
        // Given
        val expected = DRAWN.associate { it.name to (it.companions to it.rolls) }

        // When
        val actual = DRAWN.associate { row ->
            val dice = SeededDice(RngState.fromSeed(row.seed))
            val companions = PARTIES.getValue(row.party)().companions(dice)
            row.name to (companions.map { (id, companion) -> id.value to companion } to dice.rolls)
        }

        // Then
        assertEquals(expected, actual)
    }

    // "what a party may be" rows: AdventureInfoSchema's `party` (size 1 to 8; companions, when named, at least one
    // and at least one fewer than the size). TypeScript reports every issue at once and Kotlin the first, in its
    // own words; null is a party TypeScript accepts. Eight is too many for the game's own six companions.
    @Test
    fun `a party is of one to eight and names enough companions to fill it`() {
        // Given
        val few = "names fewer companions than it needs"
        val none = "A party that names its companions names at least one"
        val expected = mapOf(
            "size -1" to "A party is of 1 to 8, not -1",
            "size 0" to "A party is of 1 to 8, not 0",
            "size 1" to null,
            "size 2" to null,
            "size 4" to null,
            "size 7" to null,
            "size 8" to "A party of 8 $few",
            "size 9" to "A party is of 1 to 8, not 9",
            "0 companions, default size" to none,
            "1 companions, default size" to "A party of 4 $few",
            "2 companions, default size" to "A party of 4 $few",
            "3 companions, default size" to null,
            "4 companions, default size" to null,
            "size 1, 0 companions" to none,
            "size 1, 1 companions" to null,
            "size 2, 1 companions" to null,
            "size 3, 1 companions" to "A party of 3 $few",
            "size 3, 2 companions" to null,
            "size 8, 6 companions" to "A party of 8 $few",
            "size 8, 7 companions" to null,
            "size 8, 8 companions" to null,
            "nothing said" to null,
        )
        val sizes = listOf(-1, 0, 1, 2, 4, 7, 8, 9)
        val both = listOf(1 to 0, 1 to 1, 2 to 1, 3 to 1, 3 to 2, 8 to 6, 8 to 7, 8 to 8)
        val parties: Map<String, () -> Party> =
            sizes.associate { size -> "size $size" to { Party(size = size) } } +
                (0..4).associate { "$it companions, default size" to { Party(candidates = named(it)) } } +
                both.associate { (size, count) -> "size $size, $count companions" to { Party(size, named(count)) } } +
                ("nothing said" to { Party() })

        // When
        val actual = parties.mapValues { (_, party) -> refusal { party() } }

        // Then
        assertEquals(expected, actual)
    }

    // With Ash gone from the caller's list the party of four would be one short; with Dara first, she would be
    // drawn where Birch is ("oracle:world, own, default size" row).
    @Test
    fun `keeps its companions when the callers list changes`() {
        // Given
        val candidates = OWN.toMutableList()
        val party = Party(candidates = candidates)
        val expected = listOf(Companion("Birch", "she/her"), Companion("Cole", "he/him"), Companion("Ash", "they/them"))

        // When
        candidates.removeFirst()
        candidates.add(0, Companion("Dara", "she/her"))
        candidates.add(1, Companion("Edda", "she/her"))
        val actual = party.companions(SeededDice(RngState.fromSeed("oracle:world"))).values.toList()

        // Then
        assertEquals(expected, actual)
    }
}
