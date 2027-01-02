package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.system.A_STINGING_VIAL
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.aFlaskRulebook
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TEXTS
import com.yonatankarp.reroll.dnd.view.SHIPPED_TOKENS
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand (Dexterity 13, Proficiency Bonus +2, so a DC of 11) throwing a made-up stinging vial at the roadside's
// first goblin, beside the scroll read there: named by the vial, among the items, its small print the vial's own text,
// and its columns the throw's range, save and damage.

private const val ITS_TEXT = "Thrown, it stings."

private val THE_VIAL_VIEW = DndView(
    aFlaskRulebook(),
    WordsOf(SHIPPED_NAMES + (A_STINGING_VIAL.toString() to "Stinging Vial"), SHIPPED_TEXTS + (A_STINGING_VIAL.toString() to ITS_TEXT), tokens = SHIPPED_TOKENS),
)

private val AT_THE_GOBLIN = TurnChoice.UseItem(ActorId.PLAYER, A_STINGING_VIAL, "Stinging Vial", TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN))

class FlaskThrownWordsTest {
    @Test
    fun `throwing names the vial and the foe it is thrown at`() {
        // Given
        val expected = "Use Stinging Vial: Goblin Warrior 1 (unhurt)"

        // When
        val actual = drawn(AT_THE_GOBLIN, TurnChoice.Pass, view = THE_VIAL_VIEW).flatMap { it.choices }.first().label

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `throwing is drawn among the items`() {
        // Given
        val expected = listOf("Items" to listOf("item:$A_STINGING_VIAL|${ROADSIDE_GOBLIN_1.value}"), "Other" to listOf("pass"))

        // When
        val actual = drawn(AT_THE_GOBLIN, TurnChoice.Pass, view = THE_VIAL_VIEW).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its small print is the vial's text`() {
        // Given
        val expected = ITS_TEXT

        // When
        val actual = smallPrintOf(AT_THE_GOBLIN, view = THE_VIAL_VIEW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its columns are the throw's range, the thrower's save dc and the damage`() {
        // Given
        val expected = ChoiceGroup.Choice.Figures("Use Stinging Vial", "20 ft", ChoiceGroup.Choice.Odds.Save(11, "Dex"), "2d6 acid")

        // When
        val actual = figuresOf(AT_THE_GOBLIN, view = THE_VIAL_VIEW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's vial thrown at hollis hides its save dc`() {
        // Given
        val choice = TurnChoice.UseItem(ROADSIDE_GOBLIN_1, A_STINGING_VIAL, "Stinging Vial", TurnChoice.Cast.Aim.At(ActorId.PLAYER, UNHURT_GOBLIN))
        val expected = ChoiceGroup.Choice.Figures("Use Stinging Vial", "20 ft", null, "2d6 acid")

        // When
        val actual = figuresOf(choice, view = THE_VIAL_VIEW, actor = ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }
}
