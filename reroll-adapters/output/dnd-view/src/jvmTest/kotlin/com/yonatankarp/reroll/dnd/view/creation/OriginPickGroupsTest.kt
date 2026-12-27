package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The picks a human rogue's origin asks on the sheet, each under whoever asks it.

class OriginPickGroupsTest {
    @Test
    fun `a human's own picks come under the human and those of the feat it took under the feat`() {
        // Given
        val view = DndView(THE_RULEBOOK_WITH_EVERY_SPECIES, ShippedWords)
        val playing = Playing(aNewRun(THE_RULES_WITH_EVERY_SPECIES), rules = THE_RULES_WITH_EVERY_SPECIES, view = view)
        playing.answer(requireNotNull(playing.next()), "ready:${ROGUE.id}")
        playing.answer(requireNotNull(playing.next()), "species:${HUMAN.id}")
        playing.answer(requireNotNull(playing.next()), "at:skills")
        val skills = requireNotNull(playing.next())
        val expected = listOf("Human: a skill", "Human: a feat", "Skilled: a skill")

        // When
        val actual = view.creation(Pending.OfSystem(skills), playing.state)?.groups.orEmpty().map { it.title }.takeLast(3)

        // Then
        assertEquals(expected, actual)
    }
}
