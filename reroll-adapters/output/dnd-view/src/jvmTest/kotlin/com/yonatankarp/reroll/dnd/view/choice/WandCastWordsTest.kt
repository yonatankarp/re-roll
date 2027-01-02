package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.A_HUMMING_WAND
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.WAND_RULEBOOK
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting from a charged item at the roadside: named "Use" with the charges the copy cast from has left of its most, as
// the sheet shows them. Hollis carries two humming wands, five of the first's seven charges spent. The shipped words
// name the wand by its id. A scroll keeps "Read", as `ScrollReadWordsTest` tells.

private val THE_WAND_VIEW = DndView(WAND_RULEBOOK, ShippedWords)

private val TWO_WANDS_ONE_SPENT: DndState = THE_ROADSIDE
    .apply(DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, listOf(A_HUMMING_WAND, A_HUMMING_WAND), emptyList()))
    .apply(DndEvent.ChargesSpent(ActorId.PLAYER, A_HUMMING_WAND, 0, 5))

// Casting the wand's spell from its [copy] at the first goblin.
private fun castingFrom(copy: Int) =
    TurnChoice.Read(A_HUMMING_WAND, "Humming Wand", TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN), copy)

private fun wordsOf(choice: TurnChoice): String =
    drawn(choice, state = TWO_WANDS_ONE_SPENT, view = THE_WAND_VIEW).flatMap { it.choices }.single().label

class WandCastWordsTest {
    @Test
    fun `casting from the spent wand names it with two of its seven charges left`() {
        // Given
        val expected = "Use $A_HUMMING_WAND (2 of 7 charges): Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsOf(castingFrom(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from the full second wand names it with seven of seven left`() {
        // Given
        val expected = "Use $A_HUMMING_WAND (7 of 7 charges): Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsOf(castingFrom(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wand's columns are headed by the same words`() {
        // Given
        val expected = "Use $A_HUMMING_WAND (2 of 7 charges)"

        // When
        val actual = figuresOf(castingFrom(0), TWO_WANDS_ONE_SPENT, THE_WAND_VIEW)?.name

        // Then
        assertEquals(expected, actual)
    }
}
