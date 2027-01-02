package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// The player damaged by a creature it can see within 60 feet, knowing Hellish Rebuke, is asked whether to cast it at
// that creature once the damage has landed; anyone else casts it at once. A goblin warrior's scimitar (+4, 1d6+2) hits
// the wizard on 5,9 from 5,8; a 4 on the d6 makes 6 damage.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

/** The wizard knowing Hellish Rebuke as its only levelled spell, at [level] with [hp] Hit Points. */
private fun aRebukingWizard(level: Int = 1, hp: Int = 20): Actor = aWizardOnlyKnowing(HELLISH_REBUKE, level, hp)

private fun theGoblinBeside(wizard: Actor = aRebukingWizard()): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

/** The goblin's scimitar hit on the wizard, as dealt. */
private val THE_HIT = DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None)

/** The 6 damage the goblin's scimitar dealt the wizard. */
private val SIX_FROM_THE_GOBLIN = Trigger.Damaged(PLAYER, GOBLIN, 6)

/** Hellish Rebuke cast with a slot of [slot]. */
private fun rebuking(slot: Int = 1) = Reaction.Cast(HELLISH_REBUKE.id, Spell.Level.of(slot))

private val REBUKE_OPTION = Option(Option.Id("cast:${HELLISH_REBUKE.id}"), "Cast ${HELLISH_REBUKE.id} (level 1 slot)")
private val LET_IT_PASS = Option(Option.Id("decline"), "Let it pass")

/** The offer the goblin's 6 damage makes the wizard in [fight], run once the damage has landed. */
private fun offeredIn(fight: DndState): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.OfferReaction(SIX_FROM_THE_GOBLIN), fight, noDice())

/** The mark of the one slot spent a turn. */
private val A_SLOT_SPENT = Actor.TurnMark.of("slotSpent")

private fun Played.own(): List<DndEvent> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

class StrikeBackTest {
    @Test
    fun `the hit's damage is followed first by the offer to strike back`() {
        // Given
        val fight = theGoblinBeside()
        val expected: Next<DndFrame, DndResume> = Next.Run(DndFrame.OfferReaction(SIX_FROM_THE_GOBLIN))

        // When
        val actual = ARENA_RULES.runFrame(THE_HIT, fight, ScriptedDice(listOf(4))).next.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating wizard is offered to strike back before its concentration save`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().copy(concentratingOn = BLESSING))
        val expected = listOf(DndFrame.OfferReaction(SIX_FROM_THE_GOBLIN), DndFrame.ConcentrationSave(PLAYER, Dc.of(10)))

        // When
        val actual = ARENA_RULES.runFrame(THE_HIT, fight, ScriptedDice(listOf(4))).next
            .filterIsInstance<Next.Run<DndFrame>>().map { it.frame }
            .filter { it is DndFrame.OfferReaction || it is DndFrame.ConcentrationSave }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature knowing no strike back is offered nothing on a hit`() {
        // Given
        val fight = theGoblinBeside(aWizard(1))
        val expected = emptyList<DndFrame.OfferReaction>()

        // When
        val actual = ARENA_RULES.runFrame(THE_HIT, fight, ScriptedDice(listOf(4))).next
            .filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.filterIsInstance<DndFrame.OfferReaction>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage taken offers nothing`() {
        // Given
        val fight = theGoblinBeside()
        val expected: DndFrame.OfferReaction? = null

        // When
        val actual = fight.strikeBackOffer(PLAYER, GOBLIN, 0, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard is asked whether to rebuke once the damage has landed`() {
        // Given
        val fight = theGoblinBeside()
        val expected = Question(
            "dnd5.5e:reaction:player:damaged", PLAYER, "You take 6 damage. Use your Reaction?", listOf(REBUKE_OPTION, LET_IT_PASS),
        )

        // When
        val actual = offeredIn(fight).offer()?.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the offer holds the damage and rebuke with the lowest slot left`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard(level = 3).copy(spent = slotsSpent(1 to 4)))
        val expected = ReactionOffer(PLAYER, SIX_FROM_THE_GOBLIN, listOf(rebuking(slot = 2)))

        // When
        val actual = fight.played(THE_HIT, 4).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rebuking spends the reaction and the slot`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(
            DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction, HELLISH_REBUKE.id),
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.SpellSlot(1), 1),
        )

        // When
        val actual = fight.played(THE_HIT, 4, 5, 5, 2, answering = TAKING_THE_REACTION).own()
            .filter { it is DndEvent.BudgetSpent || it is DndEvent.ResourceSpent }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rebuking strikes the goblin alone with fire it failed to save against`() {
        // Given
        val fight = anArena(aRebukingWizard() to Square(5, 9), aGoblin() to Square(5, 8), aGoblin(GOBLIN_2) to Square(6, 8))
        val expected = listOf(GOBLIN to 10)

        // When
        val actual = fight.played(THE_HIT, 4, 5, 5, 2, answering = TAKING_THE_REACTION).own()
            .filterIsInstance<DndEvent.Damaged>().filter { it.actor != PLAYER }.map { it.actor to it.amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `letting it pass spends nothing, casts nothing and leaves nothing to happen next`() {
        // Given
        val fight = theGoblinBeside()
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = ARENA_RULES.runFrame(DndFrame.LetPass(PLAYER, SIX_FROM_THE_GOBLIN), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beyond 60 feet is not rebuked`() {
        // Given
        val fight = anArena(aRebukingWizard() to Square(5, 20), aGoblin() to Square(5, 7))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 60 feet away is rebuked`() {
        // Given
        val fight = anArena(aRebukingWizard() to Square(5, 20), aGoblin() to Square(5, 8))
        val expected = listOf(rebuking())

        // When
        val actual = (offeredIn(fight).offer()?.resume as? ReactionOffer)?.reactions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin the wizard can't see is not rebuked`() {
        // Given
        val fight = anArena(aRebukingWizard() to Square(5, 9), aGoblin(effects = listOf(given(Condition.Invisible, GOBLIN))) to Square(5, 8))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard dropped to 0 by the hit is not asked`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard(hp = 6))
        val expected: DndResume? = null

        // When
        val actual = fight.played(THE_HIT, 4).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose reaction is spent is not asked`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().copy(budget = Actor.Budget.Whole.copy(reaction = false)))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard kept from taking reactions is not asked`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().takingNoReactions())
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard is not asked`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard barred from spells is not asked`() {
        // Given
        val barred = ActiveEffect(ActiveEffect.Source.of("test:rage"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded)
        val fight = theGoblinBeside(aRebukingWizard().copy(effects = listOf(barred)))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mastered weapon's hit offers the strike back before its mastery`() {
        // Given: the fighter's greatsword (2d6 rolled twice, Savage Attacker, the higher kept, +3) deals 9 on 3s.
        val fighter = theFighterMastering("greatsword")
        val rival = Actor(
            RIVAL, Actor.Side.Enemy, fighter.hp, 0, fighter.deathSaves, emptyList(), fighter.exhaustion, Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, fighter.inventory, fighter.build, heroicInspiration = false, monster = null,
            pregen = fighter.pregen,
        )
        val fight = anArena(aRebukingWizard() to Square(5, 9), rival to Square(5, 8))
        val hit = DndFrame.ApplyHit(RIVAL, swinging("greatsword"), PLAYER, critical = false, edge = Edge.None)
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(PLAYER, RIVAL, 9))), Next.Run(DndFrame.MasteryHit(RIVAL, swinging("greatsword"), PLAYER, 9)),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = MASTERY_RULES.runFrame(hit, fight, ScriptedDice(listOf(3, 3, 3, 3))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with no slot left is not asked`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().copy(spent = slotsSpent(1 to 2)))
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on its own turn a wizard that spent its slot this turn is not asked`() {
        // Given
        val wizard = aRebukingWizard(level = 3).copy(usedThisTurn = listOf(A_SLOT_SPENT))
        val fight = theGoblinBeside(wizard)
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = offeredIn(fight).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the goblin's turn a wizard that spent a slot on its own is asked`() {
        // Given
        val wizard = aRebukingWizard(level = 3).copy(usedThisTurn = listOf(A_SLOT_SPENT))
        val fight = theGoblinBeside(wizard).onTurnOf(GOBLIN)
        val expected = listOf(rebuking())

        // When
        val actual = (offeredIn(fight).offer()?.resume as? ReactionOffer)?.reactions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion knowing rebuke casts it at once`() {
        // Given
        val wizard = aRebukingWizard()
        val companion = Actor(
            ALLY, Actor.Side.Party, wizard.hp, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
            pregen = wizard.pregen,
        )
        val fight = anArena(aWizard(1) to Square(5, 2), companion to Square(5, 9), aGoblin() to Square(5, 8))
        val trigger = Trigger.Damaged(ALLY, GOBLIN, 6)
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.React(ALLY, rebuking(), trigger)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.OfferReaction(trigger), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rebuking with no slot left, as a damaged save may offer, lets the damage pass`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard().copy(spent = slotsSpent(1 to 2)))
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, rebuking(), SIX_FROM_THE_GOBLIN), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rebuking with a slot other than the one the rules offer lets the damage pass`() {
        // Given
        val fight = theGoblinBeside(aRebukingWizard(level = 3))
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, rebuking(slot = 2), SIX_FROM_THE_GOBLIN), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature used to strike back, which no feature does, lets the damage pass`() {
        // Given
        val fight = theGoblinBeside()
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val feature = Reaction.Feature(Feature.Id(requireNotNull(ContentId.parse("test:feature/second-chance"))))
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, feature, SIX_FROM_THE_GOBLIN), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }
}
