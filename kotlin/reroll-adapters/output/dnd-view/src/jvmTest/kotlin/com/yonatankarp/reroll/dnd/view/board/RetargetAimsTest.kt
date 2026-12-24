package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand's longsword attack lost at the roadside, asked where it goes now: each goblin it may go to answers it on
// the board, on its own square, and a goblin it cannot go to says why.

private val LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** The roadside board while Hollis is asked where the lost longsword attack goes, among the goblins [candidates]. */
private fun theBoardAskingWhereTheAttackGoes(candidates: List<ActorId>): Combat? {
    val choosing = ChooseRetarget(ActorId.PLAYER, LONGSWORD, null, null, false, candidates)
    val asked = Decision<DndFrame, DndResume>("dnd5.5e:retarget:player", ActorId.PLAYER, "Where does the attack go now?", choosing.options, choosing)
    return THE_VIEW.combat(Pending.OfSystem(asked), THE_ROADSIDE)
}

private fun Combat?.of(id: ActorId): Combat.Fighter = this?.fighters.orEmpty().first { it.id == id }

private val THE_FIRST_GOBLINS_SQUARE = Combat.Square(9, 4)
private val THE_SECOND_GOBLINS_SQUARE = Combat.Square(9, 6)
private val BOTH_GOBLINS = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2)
private val THE_FIRST_GOBLIN_ALONE = listOf(ROADSIDE_GOBLIN_1)

class RetargetAimsTest {
    @Test
    fun `each goblin the attack may go to answers it on its own square, said as listed, in the order offered`() {
        // Given
        val expected = listOf(
            Triple(THE_FIRST_GOBLINS_SQUARE, listOf(Option.Id(ROADSIDE_GOBLIN_1.value)), "Longsword: Goblin Warrior 1 (unhurt)"),
            Triple(THE_SECOND_GOBLINS_SQUARE, listOf(Option.Id(ROADSIDE_GOBLIN_2.value)), "Longsword: Goblin Warrior 2 (unhurt)"),
        )

        // When
        val actual = theBoardAskingWhereTheAttackGoes(BOTH_GOBLINS)?.board?.spots.orEmpty().map { Triple(it.square, it.answers, it.said) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attack lands on the goblins square alone, costing nothing, so a click there takes it rather than picking the goblin`() {
        // Given
        val expected = setOf(THE_SECOND_GOBLINS_SQUARE) to null

        // When
        val actual = theBoardAskingWhereTheAttackGoes(BOTH_GOBLINS)?.board?.spots.orEmpty()
            .first { it.square == THE_SECOND_GOBLINS_SQUARE }.let { it.area to it.cost }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the attack cannot go to has no square that answers`() {
        // Given
        val expected = listOf(THE_FIRST_GOBLINS_SQUARE)

        // When
        val actual = theBoardAskingWhereTheAttackGoes(THE_FIRST_GOBLIN_ALONE)?.board?.spots.orEmpty().map { it.square }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin the attack may go to holds that answer on its token`() {
        // Given
        val expected = listOf(listOf(Option.Id(ROADSIDE_GOBLIN_1.value)), listOf(Option.Id(ROADSIDE_GOBLIN_2.value)))

        // When
        val actual = theBoardAskingWhereTheAttackGoes(BOTH_GOBLINS).let { board ->
            listOf(board.of(ROADSIDE_GOBLIN_1).aimedAt, board.of(ROADSIDE_GOBLIN_2).aimedAt)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the attack cannot go to says it is out of the attacks reach, with no word of moving closer`() {
        // Given
        val expected = "Goblin Warrior 2 is out of the attack's reach."

        // When
        val actual = theBoardAskingWhereTheAttackGoes(THE_FIRST_GOBLIN_ALONE).of(ROADSIDE_GOBLIN_2).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the attack may go to says nothing of why`() {
        // Given
        val expected = null

        // When
        val actual = theBoardAskingWhereTheAttackGoes(THE_FIRST_GOBLIN_ALONE).of(ROADSIDE_GOBLIN_1).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking where the attack goes ends no turn and picks no targets`() {
        // Given
        val expected = null to null

        // When
        val actual = theBoardAskingWhereTheAttackGoes(BOTH_GOBLINS).let { it?.endTurn to it?.picking }

        // Then
        assertEquals(expected, actual)
    }
}
