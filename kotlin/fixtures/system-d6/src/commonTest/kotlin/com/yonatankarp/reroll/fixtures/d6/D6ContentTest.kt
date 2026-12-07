package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun id(text: String) = requireNotNull(ContentId.parse(text))

class D6ContentTest {
    // An encounter has at least one foe.
    @Test
    fun `an encounter needs a foe`() {
        // Given
        val expected = "Encounter roadside needs a foe"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            D6Encounter(Encounter.Id("roadside"), emptyList())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter keeps its foes when the callers list changes`() {
        // Given
        val foes = mutableListOf(id("a:foe/x"))
        val encounter = D6Encounter(Encounter.Id("roadside"), foes)
        val expected = listOf(id("a:foe/x"))

        // When
        foes.clear()
        val actual = encounter.foes

        // Then
        assertEquals(expected, actual)
    }

    // What an encounter names is its foes, each as often and in the order it lists them.
    @Test
    fun `an encounter names its foes`() {
        // Given
        val roadside = D6Encounter(
            Encounter.Id("roadside"),
            listOf(id("d6-base:foe/wolf"), id("d6-base:foe/bandit"), id("d6-base:foe/bandit")),
        )
        val expected = listOf(id("d6-base:foe/wolf"), id("d6-base:foe/bandit"), id("d6-base:foe/bandit"))

        // When
        val actual = roadside.references

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gaining luck names no content`() {
        // Given
        val expected = emptyList<ContentId>()

        // When
        val actual = GainLuck(2).references

        // Then
        assertEquals(expected, actual)
    }

    // GainLuck's amount and HasLuck's atLeast are both 1 or more.
    @Test
    fun `luck is counted from one`() {
        // Given
        val expectedGains = mapOf(
            0 to "Luck is gained one or more at a time, not 0",
            -1 to "Luck is gained one or more at a time, not -1",
        )
        val expectedAsks = mapOf(
            0 to "Having at least 0 luck is always true",
            -1 to "Having at least -1 luck is always true",
        )

        // When
        val actualGains = expectedGains.keys.associateWith { amount ->
            assertFailsWith<IllegalArgumentException> { GainLuck(amount) }.message
        }
        val actualAsks = expectedAsks.keys.associateWith { atLeast ->
            assertFailsWith<IllegalArgumentException> { HasLuck(atLeast) }.message
        }

        // Then
        assertEquals(expectedGains, actualGains)
        assertEquals(expectedAsks, actualAsks)
    }

    @Test
    fun `a foe names the trick it plays and nothing when it plays none and a trick names nothing`() {
        // Given
        val expected = listOf(listOf(id("a:trick/dirty")), emptyList(), emptyList())

        // When
        val actual = listOf(
            D6Entry.Foe(id("a:foe/goblin"), null, id("a:trick/dirty")),
            D6Entry.Foe(id("a:foe/ghost"), null, null),
            D6Entry.Trick(id("a:trick/dirty"), null),
        ).map { it.references }

        // Then
        assertEquals(expected, actual)
    }
}
