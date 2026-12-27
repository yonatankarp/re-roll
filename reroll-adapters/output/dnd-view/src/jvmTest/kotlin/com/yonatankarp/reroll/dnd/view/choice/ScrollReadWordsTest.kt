package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Reading the Spell Scroll of Magic Missile at the roadside, as recorded: named by the scroll, among the
// items, its small print the scroll's own text, its columns the darts', and its darts picked under its name.

private val SCROLL = srdItem("spell-scroll-magic-missile")
private val AT_THE_GOBLIN = TurnChoice.Read(SCROLL, "Spell Scroll (Magic Missile)", TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN))

class ScrollReadWordsTest {
    @Test
    fun `reading names the scroll and the foe its darts go at`() {
        // Given
        val expected = "Read Spell Scroll (Magic Missile): Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsFor(AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reading is drawn among the items`() {
        // Given
        val expected = listOf("Items" to listOf("item:$SCROLL|${ROADSIDE_GOBLIN_1.value}"), "Other" to listOf("pass"))

        // When
        val actual = drawn(AT_THE_GOBLIN, TurnChoice.Pass).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its small print is the scroll's text`() {
        // Given
        val expected = textOf("srd52:item/spell-scroll-magic-missile")

        // When
        val actual = smallPrintOf(AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its columns are the scroll's spell's, read at the spell's own level`() {
        // Given
        val expected = ChoiceGroup.Choice.Figures("Read Spell Scroll (Magic Missile)", "120 ft", null, "3 × 1d4+1 force")

        // When
        val actual = figuresOf(AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed the scroll is read under its name`() {
        // Given
        val picking = PickTargets(
            ActorId.PLAYER, Picking.OfScroll(SCROLL), listOf(PickTargets.Candidate(ROADSIDE_GOBLIN_1, 7)), 3, darts = true,
            picked = List(3) { ROADSIDE_GOBLIN_1 },
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:targets:player:1", ActorId.PLAYER, "Pick", picking.options, picking)
        val expected = listOf(
            "cast" to "Cast Read Spell Scroll (Magic Missile) (3 of 3)",
            "-${ROADSIDE_GOBLIN_1.value}" to "Take one back from Goblin Warrior 1",
            "back" to "Choose something else",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}
