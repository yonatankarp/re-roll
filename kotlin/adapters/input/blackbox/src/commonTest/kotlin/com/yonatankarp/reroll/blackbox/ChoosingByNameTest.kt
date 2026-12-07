package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.named
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theCamp
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.blackbox.fixtures.theHut
import kotlin.test.Test
import kotlin.test.assertEquals

// A text names a choice by its id, as written, or else by its label in any case; never by its place.
class ChoosingByNameTest {
    private val gate = theGate()

    @Test
    fun `a text names the choice whose id it is`() {
        // Given
        val expected = Played.Shown(gate.screenAt("gate", listOf("Dawn breaks.", "The gate stands open.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(named("1")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text that is no id names the choice whose label it is in any case`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(named("tAKE THE ROAD")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id is matched before a label`() {
        // Given
        val hut = theHut()
        val expected = Played.Shown(hut.screenAt("inn", listOf("The inn is warm.")), null)

        // When
        val actual = aBlackBox(Opening(hut)).playedAfterAStart(named("rest")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id is matched only as it is written`() {
        // Given
        val hut = theHut()
        val expected = Played.Shown(hut.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(hut)).playedAfterAStart(named("REST")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text that names no choice is refused and changes nothing`() {
        // Given
        val names = listOf("3", "Run away", "")
        val expected = names.map { Played.Shown(gate.screenAt("gate", emptyList()), Refusal.NotAChoice) }

        // When
        val actual = names.map { aBlackBox(Opening(gate)).playedAfterAStart(named(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a label that names two choices is ambiguous and changes nothing`() {
        // Given
        val camp = theCamp()
        val expected = Played.Shown(camp.screenAt("camp", emptyList()), Refusal.Ambiguous)

        // When
        val actual = aBlackBox(Opening(camp)).playedAfterAStart(named("rest")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `either id of two choices labelled alike names its own`() {
        // Given
        val camp = theCamp()
        val expected = listOf(listOf("The inn is warm."), listOf("The night is long.", "The inn is warm."))
            .map { Played.Shown(camp.screenAt("inn", it), null) }

        // When
        val actual = listOf("short", "long").map { aBlackBox(Opening(camp)).playedAfterAStart(named(it)).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the story has ended no text is a choice`() {
        // Given
        val expected = Played.Shown(gate.screenAt("inn", emptyList()), Refusal.NotAChoice)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(named("2"), named("0")).last()

        // Then
        assertEquals(expected, actual)
    }
}
