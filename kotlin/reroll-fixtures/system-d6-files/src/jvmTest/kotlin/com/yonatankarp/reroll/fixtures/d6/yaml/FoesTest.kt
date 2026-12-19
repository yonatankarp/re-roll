package com.yonatankarp.reroll.fixtures.d6.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A foe is a map of an id, what it may replace, play as or reprint, the library headings it may describe, a name, a
// menace from 1 to 6 and a trick it may play, read in that order whatever order they are written in, and of no other
// key. Every thing wrong with it is told at its place in its file.
class FoesTest {
    @Test
    fun `an item that is no map is no foe and a map with nothing written is told each key a foe must have`() {
        // Given
        val storage = anAdventureWith(FOES, "3", "[a]", "x", "~", "true", "{}")
        val expected = inAdventure(
            FOES,
            "0: expected a map, found a number",
            "1: expected a map, found a list",
            "2: expected a map, found text",
            "3: expected a map, found null",
            "4: expected a map, found true or false",
            "5.id: missing, expected text",
            "5.name: missing, expected text",
            "5.menace: missing, expected a number",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes keys are told in the order d6 reads them whatever order they are written in and unknown keys last`() {
        // Given
        val storage = anAdventureWith(
            FOES,
            "{ zeta: 1, id: 5, replaces: ~, playsAs: 3, reprint: Bad, library: [1, ok, 2], name: 2, menace: 2.5, " +
                "trick: x, alpha: 2 }",
            "{ trick: x, menace: 2.5, name: 2, library: [1, ok, 2], reprint: Bad, playsAs: 3, replaces: ~, id: 5 }",
        )
        val expected = inAdventure(
            FOES,
            "0.id: expected text, found a number",
            "0.replaces: expected text, found null",
            "0.playsAs: expected text, found a number",
            "0.reprint: must look like plugin:kind/name",
            "0.library.0: expected text, found a number",
            "0.library.2: expected text, found a number",
            "0.name: expected text, found a number",
            "0.menace: must be a whole number",
            "0.trick: must look like plugin:kind/name",
            "0: unknown keys \"zeta\", \"alpha\"",
            "1.id: expected text, found a number",
            "1.replaces: expected text, found null",
            "1.playsAs: expected text, found a number",
            "1.reprint: must look like plugin:kind/name",
            "1.library.0: expected text, found a number",
            "1.library.2: expected text, found a number",
            "1.name: expected text, found a number",
            "1.menace: must be a whole number",
            "1.trick: must look like plugin:kind/name",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // A menace is a whole number from 1 to 6, written as the core schema writes one: in decimal with a sign or none, a
    // point or an exponent, in hex after 0x or in octal after 0o. One far past either bound is told only that bound.
    @Test
    fun `a foes menace is a whole number from one to six`() {
        // Given
        val expected: List<Pair<String, List<String>>> = listOf(
            "0" to listOf("0.menace: must be at least 1"),
            "7" to listOf("0.menace: must be at most 6"),
            "3000000000" to listOf("0.menace: must be at most 6"),
            "2.5e9" to listOf("0.menace: must be at most 6"),
            "-1" to listOf("0.menace: must be at least 1"),
            "-3000000000" to listOf("0.menace: must be at least 1"),
            "'2'" to listOf("0.menace: expected a number, found text"),
            ".nan" to listOf("0.menace: expected a number, found .nan"),
            ".inf" to listOf("0.menace: expected a number, found .inf"),
            "-.inf" to listOf("0.menace: expected a number, found -.inf"),
            "true" to listOf("0.menace: expected a number, found true or false"),
            "~" to listOf("0.menace: expected a number, found null"),
            "[]" to listOf("0.menace: expected a number, found a list"),
            "1.0" to emptyList(),
            "1" to emptyList(),
            "6" to emptyList(),
            "0x3" to emptyList(),
            "0o5" to emptyList(),
            "+3" to emptyList(),
            "3." to emptyList(),
            "1e0" to emptyList(),
            "0x7" to listOf("0.menace: must be at most 6"),
            "0o0" to listOf("0.menace: must be at least 1"),
            ".5" to listOf("0.menace: must be a whole number"),
            "1_0" to listOf("0.menace: expected a number, found text"),
            "0b11" to listOf("0.menace: expected a number, found text"),
            "-0x3" to listOf("0.menace: expected a number, found text"),
            "0X3" to listOf("0.menace: expected a number, found text"),
            "0o8" to listOf("0.menace: expected a number, found text"),
        )

        // When
        val actual = expected.map { (menace, _) ->
            menace to anAdventureWith(FOES, "{ id: 'a:foe/m', name: M, menace: $menace }").told().map { it.message }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keys a foe may leave out are told only when written wrong`() {
        // Given
        val storage = anAdventure(
            mapOf(
                FOES to items(
                    "{ id: 'a:foe/l0', name: L, menace: 1, library: x }",
                    "{ id: 'a:foe/l1', name: L, menace: 1, library: [] }",
                    "{ id: 'a:foe/l2', name: L, menace: 1, library: ['phb/1#h', ''] }",
                    "{ id: 'a:foe/l3', name: L, menace: 1, library: ~ }",
                    "{ id: 'a:foe/r0', name: R, menace: 1, reprint: 'b:foe/x' }",
                    "{ id: 'a:foe/r1', name: R, menace: 1, reprint: 3 }",
                    "{ id: 'a:foe/t0', name: T, menace: 1, trick: 'a:trick/t' }",
                    "{ id: 'a:foe/t1', name: T, menace: 1, trick: ~ }",
                    "{ id: 'a:foe/t2', name: T, menace: 1, trick: [x] }",
                    "{ id: 'a:foe/p0', name: P, menace: 1, replaces: 3 }",
                    "{ id: 'a:foe/p1', name: P, menace: 1, replaces: 'bad' }",
                    "{ id: 'a:foe/p2', name: P, menace: 1, playsAs: ~ }",
                    "{ id: 'a:foe/l4', name: L, menace: 1, library: '' }",
                ),
                TRICKS to items("{ id: 'a:trick/t', name: T }"),
            ),
        )
        val expected = inAdventure(
            FOES,
            "0.library: expected a list, found text",
            "3.library: expected a list, found null",
            "5.reprint: expected text, found a number",
            "7.trick: expected text, found null",
            "8.trick: expected text, found a list",
            "9.replaces: expected text, found a number",
            "10.replaces: must look like plugin:kind/name",
            "11.playsAs: expected text, found null",
            "12.library: expected a list, found text",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes name is any text`() {
        // Given
        val storage = anAdventureWith(
            FOES,
            "{ id: 'a:foe/n0', name: '', menace: 1 }",
            "{ id: 'a:foe/n1', name: '  ', menace: 1 }",
            "{ id: 'a:foe/n2', name: [x], menace: 1 }",
            "{ id: 'a:foe/n3', name: ~, menace: 1 }",
        )
        val expected = inAdventure(
            FOES,
            "2.name: expected text, found a list",
            "3.name: expected text, found null",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keys a foe does not know are told as one in the order written`() {
        // Given
        val storage = anAdventureWith(
            FOES,
            "{ id: 'a:foe/u0', name: U, menace: 1, x: 1 }",
            "{ id: 'a:foe/u1', name: U, menace: 1, zeta: 1, alpha: 2, mid: 3 }",
        )
        val expected = inAdventure(FOES, "0: unknown key \"x\"", "1: unknown keys \"zeta\", \"alpha\", \"mid\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // An id is plugin:kind/name; one of another plugin than the foe's is told so by whoever reads the plugin.
    @Test
    fun `a foes id must look like a content id`() {
        // Given
        val notAnId = "0.id: must look like plugin:kind/name"
        val expected: List<Pair<String, List<String>>> = listOf(
            "A:foe/x" to listOf(notAnId),
            "a:foe2/x" to listOf(notAnId),
            "a:foe/-x" to listOf(notAnId),
            "a:foe/X" to listOf(notAnId),
            "a:Foe/x" to listOf(notAnId),
            ".a:foe/x" to listOf(notAnId),
            "a:-foe/x" to listOf(notAnId),
            "a:foe/x/y" to listOf(notAnId),
            "" to listOf(notAnId),
            "a:foe/" to listOf(notAnId),
            "a:foe" to listOf(notAnId),
            "a1.b-c:foe/x" to listOf("id \"a1.b-c:foe/x\" must start with \"a:foe/\""),
            "a:foe/x-" to emptyList(),
            "a:foe/1-2" to emptyList(),
        )

        // When
        val actual = expected.map { (id, _) ->
            id to anAdventureWith(FOES, "{ id: '$id', name: I, menace: 1 }").told().map { it.message }
        }

        // Then
        assertEquals(expected, actual)
    }

    // What a foe names is the trick it plays, which the run must hold.
    @Test
    fun `a trick a foe plays that the run does not hold is told in the foes file`() {
        // Given
        val storage = anAdventure(
            mapOf(
                FOES to items(
                    "{ id: 'a:foe/x', name: X, menace: 2, trick: 'a:trick/gone' }",
                    "{ id: 'a:foe/y', name: Y, menace: 2, trick: 'a:trick/t' }",
                ),
                TRICKS to items("{ id: 'a:trick/t', name: T }"),
            ),
        )
        val expected = inAdventure(FOES, "unknown reference \"a:trick/gone\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // What an entry replaces is not one of the entries it names.
    @Test
    fun `a foe that replaces no entry is told only that`() {
        // Given
        val storage = anAdventureWith(FOES, A_FOE, "{ id: 'a:foe/y', name: Y, menace: 1, replaces: 'a:foe/none' }")
        val expected = inAdventure(FOES, "a:foe/y: replaces unknown entry \"a:foe/none\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }
}
