package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The decisions the policy plays well enough to stand in for the player, as a bot that plays sensibly asks it to: all of
// a fight's (but the ability a mark hinders) and of making and growing a hero, and the gear between fights; never the
// choice of character nor a shop.
class TacticalTest {
    private val goblin = ActorId("goblin")

    private fun asked(resume: DndResume): Decision<DndFrame, DndResume> =
        Decision("asked", ActorId.PLAYER, "Asked.", listOf(Option(Option.Id("asked"), "Asked")), resume)

    @Test
    fun `each kind of decision is tactical or the players own as the policy can play it`() {
        // Given
        val decisions = listOf(
            THE_RULES.nextDecision(aNewRun()) to false,
            theSheetDecisionAfter(readyHero(ROGUE)) to true,
            asked(TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass))) to true,
            asked(MoveTo(ActorId.PLAYER, emptyList())) to true,
            asked(MissedAttack(ActorId.PLAYER, KnownAction.Id.UnarmedStrike, goblin)) to true,
            asked(InitiativeSwap(ActorId.PLAYER, listOf(ActorId("companion-1")))) to true,
            asked(PickTargets(ActorId.PLAYER, Picking.OfSpell(MAGIC_MISSILE.id, null), listOf(PickTargets.Candidate(goblin, 10)), 3, true, emptyList())) to true,
            asked(AimArea(ActorId.PLAYER, SLEEP.id, null, emptyList())) to true,
            asked(CHOOSING_THE_GOBLINS_COMMAND) to true,
            asked(ChooseGuidedSkill(ActorId.PLAYER, GUIDANCE.id, ActorId.PLAYER, Skill.entries)) to false,
            asked(ChooseHindrance(ActorId.PLAYER, HEXING, goblin, Ability.entries)) to false,
            aRunAs(SRD_FIGHTER).gearAtRestAsked() to true,
            aRunAs(SRD_FIGHTER).shownWares() to false,
            aRunAs(SRD_FIGHTER).withPlayerAt(1).shortRestAsked() to true,
            asked(LevelChoice(ActorId.PLAYER, emptyList(), Level.of(2), CharacterClass.Choice.Spells(1), listOf(Pick.LearnedSpell(SLEEP)))) to true,
        )
        val expected = decisions.map { (decision, tactical) -> decision?.resume?.let { it::class.simpleName } to tactical }

        // When
        val actual = decisions.map { (decision, _) -> decision?.resume?.let { it::class.simpleName } to decision?.let(THE_RULES::isTactical) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked for its tactics on the heros sheet the policy begins the adventure`() {
        // Given
        val sheet = theSheetDecisionAfter(readyHero(ROGUE))
        val expected = Option.Id("accept")

        // When
        val actual = THE_RULES_WITH_COMPANIONS.tactical(sheet, aNewRun(THE_RULES_WITH_COMPANIONS), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked for its tactics on alert's question as a fight starts the policy keeps the hero's place`() {
        // Given
        val party = DndState(listOf(thePlayer(SRD_FIGHTER), aCompanion(ActorId("companion-1"))))
        val swap = THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, party, seeded("start-0")).next.single()
        val expected = Option.Id("decline")

        // When
        val actual = when (swap) {
            is Next.Ask -> THE_RULES.tactical(swap.decision, party, noDice())
            is Next.Run -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked for its tactics at a shop the policy leaves it to the player`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val shop = run.shownWares()

        // When
        val actual = THE_RULES.tactical(shop, run, noDice())

        // Then
        assertNull(actual)
    }
}
