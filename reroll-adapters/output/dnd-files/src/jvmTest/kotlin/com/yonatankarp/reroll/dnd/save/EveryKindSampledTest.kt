package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// Every kind of the D&D rules' own events, steps, questions and story effects is among the samples a save holds, so a
// kind added to the rules is saved and read back, in the golden save or among the effects approved since
// (EVERY_APPROVED_EFFECT), before any player's save holds it.
class EveryKindSampledTest {
    @Test
    fun `every kind of event the rules tell is among the events saved`() {
        // Given
        val expected = kindsOf(DndEvent::class.java)

        // When
        val actual = kindsAmong(EVERY_EVENT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of step the rules run is among the steps saved`() {
        // Given
        val expected = kindsOf(DndFrame::class.java)

        // When
        val actual = kindsAmong(EVERY_FRAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of question the rules ask is among the questions saved`() {
        // Given
        val expected = kindsOf(DndResume::class.java)

        // When
        val actual = kindsAmong(EVERY_RESUME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of effect a story makes the rules do is among the effects saved`() {
        // Given
        val expected = kindsOf(DndEffect::class.java)

        // When
        val actual = kindsAmong(EVERY_EFFECT_OF_A_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of every closed set a saved value holds is among the values saved`() {
        // Given
        val held = kindsHeldBy(listOf(EVERY_KIND, EVERY_APPROVED_EFFECT))
        val expected = emptyMap<String, Set<String>>()

        // When
        val actual = (sealedTypesHeldBy(held) - NEVER_WRITTEN)
            .associate { type -> type.name to (kindsOf(type) - held).map { it.name }.toSet() }
            .filterValues { it.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the closed sets inside what a save holds are walked into`() {
        // Given
        val expected = setOf(
            ActiveEffect.What::class.java, Modifier::class.java, TurnChoice::class.java,
            DndEvent.RollReported.Against::class.java, DndEvent.RollReported.Against.Check.Made::class.java,
            OriginPick::class.java,
        )

        // When
        val actual = sealedTypesHeldBy(kindsHeldBy(EVERY_KIND)).intersect(expected)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /**
         * The closed sets a saved value holds that the save never writes: what a hero's features grant and the
         * formulas of the rulebook, read with the rulebook's content by id; and the run's own inputs, which save-json's
         * test of every kind covers.
         */
        val NEVER_WRITTEN = setOf(Passive::class.java, Formula.Term::class.java, Input::class.java)
    }
}
