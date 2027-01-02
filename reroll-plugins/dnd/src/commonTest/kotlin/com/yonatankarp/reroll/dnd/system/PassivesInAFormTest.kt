package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Passive.MagicalAttacks.Scope
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a class feature's passive does for a character in a form (#238 lane IT): kept where the form keeps its features,
// gone where it keeps none, as `FormFixture.kt` tells of the druid in the SRD wolf's form. The druid's class lists no
// spells, so a scroll is read only by a passive, and it carries nothing but the scroll, in no armour.

private val KEEPS_NONE = emptySet<Kept>()

// The druid in the wolf's form keeping [keeps], its class granting a feature of [passive].
private fun theDruidInAWolfWith(passive: Passive, keeps: Set<Kept>): Actor {
    val gift = Feature(featureId("test-kept-gift"), "Kept Gift", listOf(passive), null, emptyList())
    return theDruidIn(WOLF_FORM, keeps, build = aDruid(others = listOf(gift)))
}

// The scrolls the druid in the wolf's form reads, carrying only the Spell Scroll of Magic Missile.
private fun scrollsReadKeeping(keeps: Set<Kept>): List<ContentId> =
    carrying(theDruidInAWolfWith(Passive.AnyScroll, keeps), A_SCROLL).scrollsToRead(SCROLL_RULEBOOK).map { it.first }

// Whether the wolf's Bite is a nonmagical attack for the druid whose class makes its natural weapons magical.
private fun bitesNonmagicallyKeeping(keeps: Set<Kept>): Boolean =
    theDruidInAWolfWith(Passive.MagicalAttacks(Scope.NaturalWeapons), keeps).attacksNonmagically(KnownAction.Id.Printed(0), FORMS_RULEBOOK)

class PassivesInAFormTest {
    @Test
    fun `a druid in a form that keeps its features attunes to as many items as its class feature allows`() {
        // Given
        val expected = 4

        // When
        val actual = theDruidInAWolfWith(Passive.AttunementSlots(4), WILD_SHAPED).attunementLimit

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a form that keeps no features attunes to three items`() {
        // Given
        val expected = 3

        // When
        val actual = theDruidInAWolfWith(Passive.AttunementSlots(4), KEEPS_NONE).attunementLimit

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a form that keeps its features reads a scroll off its lists`() {
        // Given
        val expected = listOf(A_SCROLL)

        // When
        val actual = scrollsReadKeeping(WILD_SHAPED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a form that keeps no features reads no scroll off its lists`() {
        // Given
        val expected = emptyList<ContentId>()

        // When
        val actual = scrollsReadKeeping(KEEPS_NONE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a form that keeps its features bites magically`() {
        // Given
        val expected = false

        // When
        val actual = bitesNonmagicallyKeeping(WILD_SHAPED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a form that keeps no features bites nonmagically`() {
        // Given
        val expected = true

        // When
        val actual = bitesNonmagicallyKeeping(KEEPS_NONE)

        // Then
        assertEquals(expected, actual)
    }
}
