package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private fun DndState.policyAtShortRest(): Option.Id = THE_RULES.decidePolicy(shortRestAsked(), this, noDice())

private fun DndState.policyAtGearAtRest(): Option.Id = THE_RULES.decidePolicy(gearAtRestAsked(), this, noDice())

class RestPolicyTest {
    @Test
    fun `a hurt character spends a hit die`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 5)
        val expected = Option.Id("spend")

        // When
        val actual = run.policyAtShortRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt character spends a hit die before changing gear`() {
        // Given
        val longsword = listOf(SrdItems.longsword)
        val run = aRunAs(SRD_CLERIC).withFound(longsword, stowed = longsword).withPlayerAt(hp = 3)
        val expected = Option.Id("spend")

        // When
        val actual = run.policyAtShortRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear that makes the character better is changed at rest`() {
        // Given
        val longsword = listOf(SrdItems.longsword)
        val run = aRunAs(SRD_CLERIC).withFound(longsword, stowed = longsword)
        val expected = Option.Id("gear")

        // When
        val actual = run.policyAtShortRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear that makes the character no better is left, and the rest finished`() {
        // Given
        val scaleMail = listOf(SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(scaleMail, stowed = scaleMail)
        val expected = Option.Id("finish")

        // When
        val actual = run.policyAtShortRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at rest the better weapon is put on`() {
        // Given
        val longsword = listOf(SrdItems.longsword)
        val run = aRunAs(SRD_CLERIC).withFound(longsword, stowed = longsword)
        val expected = Option.Id("equip:${SrdItems.longsword}")

        // When
        val actual = run.policyAtGearAtRest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at rest nothing worn is taken off, and with nothing better the gear is done`() {
        // Given
        val dagger = listOf(SrdItems.dagger)
        val run = aRunAs(SRD_FIGHTER).withFound(dagger, stowed = dagger)
        val expected = Option.Id("done")

        // When
        val actual = run.policyAtGearAtRest()

        // Then
        assertEquals(expected, actual)
    }
}
