package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private fun content(id: String) = requireNotNull(ContentId.parse(id))

private const val THE_TRICK = "{ id: 'a:trick/t', name: T }"

// The foe a:foe/x, a menace of 4 that plays the trick a:trick/t, and the foes [twins] after it, with the trick.
private fun anAdventureOfTwins(vararg twins: String) =
    anAdventure(mapOf(FOES to items("{ id: 'a:foe/x', name: X, menace: 4, trick: 'a:trick/t' }", *twins), TRICKS to items(THE_TRICK)))

// An entry may play as another: it is read once every plugin is, from what it writes and, for what it leaves out but
// its id, what it replaces and its library, from that entry. One that plays as no entry, as one of a plugin its own
// does not require, or as one of another kind, is told so and read no further.
class PlaysAsTest {
    @Test
    fun `an entry that plays as no entry is told so whatever it names`() {
        // Given
        val names = listOf("'a:foe/none'", "'a:foe'", "'a:foe/k'")
        val expected = names.map { inAdventure(FOES, "a:foe/k: plays as unknown entry \"${it.trim('\'')}\"") }

        // When
        val actual = names.map { anAdventureOfTwins("{ id: 'a:foe/k', name: K, menace: 1, playsAs: $it }").told() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `entries that play as each other are each told they play as no entry`() {
        // Given
        val storage = anAdventureOfTwins("{ id: 'a:foe/k', name: K, playsAs: 'a:foe/j' }", "{ id: 'a:foe/j', name: J, playsAs: 'a:foe/k' }")
        val expected = inAdventure(
            FOES,
            "a:foe/k: plays as unknown entry \"a:foe/j\"",
            "a:foe/j: plays as unknown entry \"a:foe/k\"",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as one of another kind is told so`() {
        // Given
        val storage = anAdventureOfTwins("{ id: 'a:foe/k', name: K, menace: 1, playsAs: 'a:trick/t' }")
        val expected = inAdventure(FOES, "a:foe/k: plays as a different kind")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // The kind is what lies between the id's first colon and its first slash, or up to its last character with no
    // slash, so an id written wrong is told it plays as another kind, or, where that kind is the same, read and refused.
    @Test
    fun `the kind of an entry that plays as another is read from its id as written`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:b:foe/k', name: K, menace: 1, playsAs: 'a:foe/x' }",
            "{ id: 'a:foe', name: K, menace: 1, playsAs: 'a:foe/x' }",
            "{ id: 'foe/k', name: K, menace: 1, playsAs: 'a:foe/x' }",
        )
        val expected = inAdventure(
            FOES,
            "a:b:foe/k: plays as a different kind",
            "a:foe: plays as a different kind",
            "3.id: must look like plugin:kind/name",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry takes what it leaves out from the one it plays as and keeps what it writes`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:foe/k', name: K, playsAs: 'a:foe/x' }",
            "{ id: 'a:foe/r', name: R, playsAs: 'a:foe/x', replaces: 'a:foe/x', library: [h] }",
        )
        val trick = content("a:trick/t")
        val expected = listOf(
            D6Entry.Foe(content("a:foe/k"), null, trick),
            D6Entry.Foe(content("a:foe/r"), content("a:foe/x"), trick),
        )

        // When
        val actual = storage.playing("a:foe/k", "a:foe/x")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry does not take what the one it plays as replaces`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:foe/y', name: Y, menace: 2, replaces: 'a:foe/x', library: [h] }",
            "{ id: 'a:foe/k', name: K, playsAs: 'a:foe/y' }",
        )
        val expected = listOf(D6Entry.Foe(content("a:foe/k"), null, null), D6Entry.Foe(content("a:foe/y"), content("a:foe/x"), null))

        // When
        val actual = storage.playing("a:foe/k", "a:foe/x")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as one that plays as another is read whatever order they are written in`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:foe/k', name: K, playsAs: 'a:foe/j' }",
            "{ id: 'a:foe/j', name: J, playsAs: 'a:foe/i' }",
            "{ id: 'a:foe/i', name: I, playsAs: 'a:foe/x' }",
        )
        val trick = content("a:trick/t")
        val expected = listOf("a:foe/k", "a:foe/j", "a:foe/i").map { D6Entry.Foe(content(it), null, trick) }

        // When
        val actual = storage.playing("a:foe/k", "a:foe/j", "a:foe/i")

        // Then
        assertEquals(expected, actual)
    }

    // j is read first, so k, playing as j and too strong, is read and told in the same pass, before m, too weak.
    @Test
    fun `an entry that plays as one read earlier in the same pass is read in that pass`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:foe/j', name: J, playsAs: 'a:foe/x' }",
            "{ id: 'a:foe/k', menace: 9, playsAs: 'a:foe/j' }",
            "{ id: 'a:foe/m', menace: 0, playsAs: 'a:foe/x' }",
        )
        val expected = inAdventure(FOES, "2.menace: must be at most 6", "3.menace: must be at least 1")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // p2 is read in the first pass and is too weak; p3 plays as a trick; p1, waiting on p2, which was not read, and p0,
    // playing as none, are told last, in the order written.
    @Test
    fun `entries that play as others are told after every file is read and in the order they are read`() {
        // Given
        val storage = anAdventure(
            mapOf(
                FOES to items(
                    "{ id: 'a:foe/x', name: X, menace: 4, trick: 'a:trick/t' }", "{ id: 'a:foe/p0', playsAs: 'a:foe/none' }",
                    "{ id: 'a:foe/p1', menace: 9, playsAs: 'a:foe/p2' }", "{ id: 'a:foe/p2', menace: 0, playsAs: 'a:foe/x' }",
                    "{ id: 'a:foe/p3', playsAs: 'a:trick/t' }", "{ id: 'a:foe/bad' }",
                ),
                "foes/g.yaml" to items("{ id: 'a:foe/g' }"),
                TRICKS to items(THE_TRICK),
            ),
        )
        val expected = inAdventure(
            FOES,
            "5.name: missing, expected text",
            "5.menace: missing, expected a number",
        ) + inAdventure(
            "foes/g.yaml",
            "0.name: missing, expected text",
            "0.menace: missing, expected a number",
        ) + inAdventure(
            FOES,
            "3.menace: must be at least 1",
            "a:foe/p3: plays as a different kind",
            "a:foe/p0: plays as unknown entry \"a:foe/none\"",
            "a:foe/p1: plays as unknown entry \"a:foe/p2\"",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry whose id is not text is named by how its id reads`() {
        // Given
        val ids = listOf(
            "", "id: 3, ", "id: 1.5, ", "id: 1e20, ", "id: 100000000000000000000, ", "id: -1e20, ", "id: 1e21, ",
            "id: 0.000001, ", "id: 0.0000001, ", "id: 5e-324, ", "id: -0.0, ", "id: .inf, ", "id: -.inf, ", "id: .nan, ",
            "id: true, ", "id: ~, ", "id: '', ", "id: { a: 1 }, ", "id: [a, ~, 2], ", "id: 'a:foe', ", "id: 'a:fo/', ",
        )
        val expected = inAdventure(
            FOES,
            *listOf(
                "an entry with no id", "3", "1.5", "100000000000000000000", "100000000000000000000",
                "-100000000000000000000", "1e+21", "0.000001", "1e-7", "4.9e-324", "0", ".inf", "-.inf", ".nan", "true",
                "an entry whose id is empty", "an entry whose id is empty", "an entry whose id is a map",
                "an entry whose id is a list", "a:foe", "a:fo/",
            ).map { "$it: plays as a different kind" }.toTypedArray(),
        )

        // When
        val actual = anAdventureOfTwins(*ids.map { "{ ${it}playsAs: 'a:foe/x' }" }.toTypedArray()).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry whose id is a list holding an id of the kind it plays as has no kind`() {
        // Given
        val storage = anAdventureOfTwins("{ id: ['a:foe/k'], name: K, menace: 1, playsAs: 'a:foe/x' }")
        val expected = inAdventure(FOES, "an entry whose id is a list: plays as a different kind")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as another is held to its plugin its folder and its id as any entry is`() {
        // Given
        val storages = listOf(
            anAdventureOfTwins("{ id: 'b:foe/k', name: K, playsAs: 'a:foe/x' }"),
            anAdventureOfTwins(
                "{ id: 'a:foe/x', name: K, playsAs: 'a:foe/x' }", "{ id: 'a:foe/k', name: K, menace: 1 }",
                "{ id: 'a:foe/k', playsAs: 'a:foe/x' }",
            ),
            anAdventure(
                mapOf(
                    FOES to items("{ id: 'a:foe/x', name: X, menace: 4, trick: 'a:trick/t' }"),
                    TRICKS to items(THE_TRICK, "{ id: 'a:foe/k', playsAs: 'a:foe/x' }", "{ id: 'a:trick/u', playsAs: 'a:foe/x' }"),
                ),
            ),
        )
        val expected = listOf(
            inAdventure(FOES, "id \"b:foe/k\" must start with \"a:foe/\""),
            inAdventure(FOES, "duplicate id \"a:foe/x\"", "duplicate id \"a:foe/k\""),
            inAdventure(TRICKS, "1: unknown keys \"menace\", \"trick\"", "a:trick/u: plays as a different kind"),
        )

        // When
        val actual = storages.map { it.told() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as one its plugin may not declare is told it plays as no entry`() {
        // Given
        val storage = anAdventureOfTwins("{ id: 'b:foe/y', name: Y, menace: 2 }", "{ id: 'a:foe/k', name: K, playsAs: 'b:foe/y' }")
        val expected = inAdventure(FOES, "id \"b:foe/y\" must start with \"a:foe/\"", "a:foe/k: plays as unknown entry \"b:foe/y\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // Filled from the second a:foe/y, a:foe/k would name a trick no plugin has.
    @Test
    fun `an entry that plays as an id declared twice is filled from the first`() {
        // Given
        val storage = anAdventureOfTwins(
            "{ id: 'a:foe/y', name: Y, menace: 2 }",
            "{ id: 'a:foe/y', name: Y, menace: 2, trick: 'a:trick/none' }",
            "{ id: 'a:foe/k', name: K, playsAs: 'a:foe/y' }",
        )
        val expected = inAdventure(FOES, "duplicate id \"a:foe/y\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }
}
