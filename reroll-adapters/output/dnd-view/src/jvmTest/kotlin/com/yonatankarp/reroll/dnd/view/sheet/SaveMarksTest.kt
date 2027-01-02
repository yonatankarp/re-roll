package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.system.SLIPPERY_MIND
import com.yonatankarp.reroll.dnd.system.aRangerBuiltWith
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The saving throws a sheet marks proficient: the class's, and those a feature gives too. Hollis Brand as a ranger,
// proficient in Strength and Dexterity.

private fun savesMarked(vararg features: Feature): List<String> =
    THE_VIEW.party(HOLLIS_CHOSEN.withHollis(build = aRangerBuiltWith(*features))).first { it.actor == ActorId.PLAYER }
        .sections.first { it.title == "Saving throws" }.rows.filter { it.marked }.map { it.label }

class SaveMarksTest {
    @Test
    fun `a sheet marks the saves of the character's class`() {
        // Given
        val expected = listOf("Strength", "Dexterity")

        // When
        val actual = savesMarked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet marks the saves slippery mind gives beside them`() {
        // Given
        val expected = listOf("Strength", "Dexterity", "Wisdom", "Charisma")

        // When
        val actual = savesMarked(SLIPPERY_MIND)

        // Then
        assertEquals(expected, actual)
    }
}
