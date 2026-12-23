package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.HOLLIS_SWINGS
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// What Hollis Brand's turn at the roadside offers on the fighters' tokens: each option on the one it is aimed at, those
// aimed at no one in particular on Hollis's own, and why a goblin has nothing on it; and the option that ends the turn.

/** The roadside board while [resume] asks Hollis, offering [options]. */
private fun theBoardWhile(resume: DndResume, options: List<Option>): Combat? =
    THE_VIEW.combat(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", ActorId.PLAYER, "Asked", options, resume)), THE_ROADSIDE)

/** The roadside board on Hollis's turn offering [choices]. */
private fun aTurnOffering(vararg choices: TurnChoice): Combat? =
    theBoardWhile(TurnOf(ActorId.PLAYER, choices.toList()), choices.map { it.option })

private fun Combat?.of(id: ActorId): Combat.Fighter = this?.fighters.orEmpty().first { it.id == id }

private val CURE_WOUNDS = spellId("cure-wounds")
private val BLESS = spellId("bless")
private val HELP_AT_THE_FIRST_GOBLIN = TurnChoice.HelpAttack(ROADSIDE_GOBLIN_1)
private val DODGE = TurnChoice.Dodge(TurnChoice.Spending.Action)
private val STUDY_THE_FIRST_GOBLIN = TurnChoice.Study(ROADSIDE_GOBLIN_1, Skill.Nature)

class AimsTest {
    @Test
    fun `every option aimed at a goblin is on its token, in the order offered`() {
        // Given
        val expected = listOf(HOLLIS_SWINGS.option.id, HELP_AT_THE_FIRST_GOBLIN.option.id)

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS, TurnChoice.Pass, HELP_AT_THE_FIRST_GOBLIN).of(ROADSIDE_GOBLIN_1).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing aimed at another goblin is on a goblins token`() {
        // Given
        val expected = emptyList<Option.Id>()

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS, TurnChoice.Pass).of(ROADSIDE_GOBLIN_2).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is aimed at hollis or at no one in particular is on hollis's own token`() {
        // Given
        val healing = TurnChoice.Cast(CURE_WOUNDS, TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(12)))
        val blessing = TurnChoice.Cast(BLESS, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))
        val expected = listOf(DODGE, healing, blessing, TurnChoice.Pass).map { it.option.id }

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS, DODGE, healing, blessing, TurnChoice.Pass).of(ActorId.PLAYER).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking and studying are on no token, as walking is answered on the board and study stays in the list`() {
        // Given
        val expected = listOf(emptyList<Option.Id>(), emptyList(), emptyList())

        // When
        val actual = aTurnOffering(TurnChoice.Move(30), STUDY_THE_FIRST_GOBLIN).let { board ->
            listOf(ActorId.PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2).map { board.of(it).aimedAt }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of reach of the attacks on the other says it is out of reach`() {
        // Given
        val expected = "Goblin Warrior 2 is out of reach. Move closer first."

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS, TurnChoice.Pass).of(ROADSIDE_GOBLIN_2).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that can only be studied says it is out of reach`() {
        // Given
        val expected = "Goblin Warrior 1 is out of reach. Move closer first."

        // When
        val actual = aTurnOffering(STUDY_THE_FIRST_GOBLIN, TurnChoice.Pass).of(ROADSIDE_GOBLIN_1).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on a turn with no attack left says so`() {
        // Given
        val expected = "You have no attack left this turn."

        // When
        val actual = aTurnOffering(TurnChoice.Move(30), TurnChoice.Pass).of(ROADSIDE_GOBLIN_1).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis with nothing on its token says nothing of why`() {
        // Given
        val expected = null

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS).of(ActorId.PLAYER).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin says nothing of why while nothing is asked`() {
        // Given
        val expected = null

        // When
        val actual = THE_VIEW.combat(THE_ROADSIDE).of(ROADSIDE_GOBLIN_1).whyNot

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn ends by passing`() {
        // Given
        val expected = TurnChoice.Pass.option.id

        // When
        val actual = aTurnOffering(HOLLIS_SWINGS, TurnChoice.Pass)?.endTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn that cannot be passed has nothing to end it`() {
        // Given
        val expected = null

        // When
        val actual = aTurnOffering(TurnChoice.DeathSave)?.endTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether to swap initiative is all on hollis's own token, and ends no turn`() {
        // Given
        val swap = InitiativeSwap(ActorId.PLAYER, listOf(ActorId("companion-1")))
        val expected = swap.options.map { it.id } to null

        // When
        val actual = theBoardWhile(swap, swap.options).let { it.of(ActorId.PLAYER).aimedAt to it?.endTurn }

        // Then
        assertEquals(expected, actual)
    }
}
