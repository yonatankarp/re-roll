package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** A decision as a test compares it: what it asks, of whom, and the options it offers, in order. */
private data class Asked(val id: String, val actor: ActorId, val prompt: String, val options: List<Option>)

private fun DndSystem.asks(state: DndState): Asked? =
    nextDecision(state)?.let { Asked(it.id, it.actor, it.prompt, it.options) }

class ChooseCharacterTest {
    @Test
    fun `a player with no character is asked to choose one of the pregens in the rulebook's order`() {
        // Given
        val expected = Asked(
            "dnd5.5e:chooseCharacter",
            ActorId.PLAYER,
            "Choose your character.",
            listOf(
                Option(Option.Id("srd52:pregen/cleric"), "Human Cleric"),
                Option(Option.Id("srd52:pregen/fighter"), "Human Fighter"),
                Option(Option.Id("srd52:pregen/rogue"), "Human Rogue"),
                Option(Option.Id("srd52:pregen/wizard"), "Human Wizard"),
            ),
        )

        // When
        val actual = THE_RULES.asks(aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choice offers whatever pregens the run's rulebook holds`() {
        // Given
        val rules = DndSystem(rulebookOf(SRD_WIZARD, SRD_FIGHTER))
        val expected = listOf(
            Option(Option.Id("srd52:pregen/wizard"), "Human Wizard"),
            Option(Option.Id("srd52:pregen/fighter"), "Human Fighter"),
        )

        // When
        val actual = rules.asks(aNewRun(rules))?.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player with a character is asked nothing`() {
        // Given
        val chosen = aRunAs(SRD_ROGUE)

        // When
        val actual = THE_RULES.asks(chosen)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a run with no player is asked nothing`() {
        // Given
        val nobody = DndState(emptyList())

        // When
        val actual = THE_RULES.asks(nobody)

        // Then
        assertNull(actual)
    }

    @Test
    fun `answering with a pregen runs the choice of that pregen`() {
        // Given
        val choice = requireNotNull(THE_RULES.nextDecision(aNewRun()))
        val expected = SRD_ROGUE

        // When
        val actual = when (val frame = choice.answered(optionFor(SRD_ROGUE))) {
            is DndFrame.CharacterChosen -> frame.pregen
            is DndFrame.TakeAction, is DndFrame.Move, is DndFrame.Stay, is DndFrame.AttackRoll, is DndFrame.ApplyHit, is DndFrame.Leap,
            is DndFrame.Reroll,
            is DndFrame.KeepTheMiss, is DndFrame.SwapInitiative, DndFrame.KeepPlace, is DndFrame.React, is DndFrame.LetPass, is DndFrame.OfferReaction, is DndFrame.SavesAgainst, is DndFrame.SavesAgainstAction, is DndFrame.Burst, is DndFrame.AfterAction, is DndFrame.FinishMove, is DndFrame.Escape,
            is DndFrame.ThrowWeapon, is DndFrame.TakeForm, is DndFrame.Guide, is DndFrame.MasteryHit, is DndFrame.MasteryMiss, is DndFrame.ApplyMiss,
            DndFrame.EndTurn, is DndFrame.TurnEndDamage, DndFrame.FinishTurn, is DndFrame.LegendaryMoment, DndFrame.PassTurn,
            DndFrame.CheckCombatEnd, is DndFrame.GearStep, is DndFrame.Equip, DndFrame.CarryOn, is DndFrame.ShopStep,
            is DndFrame.Buy, is DndFrame.Sell, DndFrame.LeaveShop, is DndFrame.GearAtRest, is DndFrame.Stow, is DndFrame.Attune,
            is DndFrame.Unattune, is DndFrame.CastBetween,
            is DndFrame.ShortRestStep, is DndFrame.SpendHitDie, is DndFrame.GearWhileResting, is DndFrame.CompanionsSpend,
            is DndFrame.FinishRest, is DndFrame.PrepareStep, is DndFrame.PreparePick, is DndFrame.PrepareReplace,
            is DndFrame.ChooseTargets, is DndFrame.CastAt, is DndFrame.Dart, is DndFrame.SureDone,
            is DndFrame.ChooseFeatureTargets, is DndFrame.UseFeatureOn, is DndFrame.ChooseReadTargets, is DndFrame.ReadAt, is DndFrame.UsedUp,
            is DndFrame.AimingArea, is DndFrame.CastInArea, is DndFrame.GiveCommand, is DndFrame.GiveCondition, is DndFrame.Hinder, is DndFrame.FleeFrom,
            is DndFrame.ConcentrationSave,
            DndFrame.ChooseSomethingElse, DndFrame.AdvanceParty, is DndFrame.BuildStep, is DndFrame.StartSheet,
            is DndFrame.ChangeSheet,
            -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that names no pregen on offer is refused`() {
        // Given
        val choice = requireNotNull(THE_RULES.nextDecision(aNewRun()))
        val notOffered = Option.Id("srd52:pregen/bard")
        val expected = "Not a character on offer: srd52:pregen/bard"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { choice.resume.answered(notOffered) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the choice of character is never the policy's to answer`() {
        // Given
        val run = aNewRun()
        val choice = requireNotNull(THE_RULES.nextDecision(run))
        val expected = "The player chooses their own character"

        // When
        val actual = assertFailsWith<IllegalStateException> { THE_RULES.policy(choice, run, noDice()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
