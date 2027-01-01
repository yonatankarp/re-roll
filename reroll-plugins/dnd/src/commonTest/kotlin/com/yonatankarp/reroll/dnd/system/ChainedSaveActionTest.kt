package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action at up to some foes (the chainer, ChainerFixture): its damage rolled once, then each foe's
// save in turn, the one it was aimed at first and the others nearest the chainer first. The chainer on 5,1, its turn;
// the fighter 40 feet south on 5,9, an ally 10 feet east of it on 7,9 and another ally 10 feet from the chainer on 3,3,
// none of them between the chainer and another, so no one has cover.

private val CHAINER = ActorId("chainer")
private val PLAYER = ActorId.PLAYER
private val BOLT_AT_THE_FIGHTER = Option.Id("monster:0|player")
private val CHAIN_AT_THE_FIGHTER = Option.Id("monster:1|player")
private val BOLT_AT_THE_NEAR_ALLY = Option.Id("monster:0|${ALLY_2.value}")
private val SEVEN_LIGHTNING = mapOf(DamageType.Lightning to 7)

private fun theChainer(statBlock: ContentId = A_CHAINER) = fighter(CHAINER, Actor.Side.Enemy, hp = 30, statBlock = statBlock)

private fun theChainerFacing(fighter: Actor = thePlayer(SRD_FIGHTER), nearAlly: Actor = anAlly(ALLY_2), statBlock: ContentId = A_CHAINER): DndState =
    anArena(theChainer(statBlock) to Square(5, 1), fighter to Square(5, 9), anAlly(ALLY) to Square(7, 9), nearAlly to Square(3, 3))

// The events of the chainer's [answer], on dice showing [faces].
private fun DndState.answering(answer: Option.Id, vararg faces: Int): Played =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces)

private fun dexterityOf(actor: Actor) = actor.saveBonus(Ability.Dexterity, ARENA_RULEBOOK)

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private val THE_ACTION_SPENT = own(DndEvent.BudgetSpent(CHAINER, Actor.Budget.Part.Action))

class ChainedSaveActionTest {
    @Test
    fun `a bolt at the fighter also forces the save of the foe nearest the chainer, against the damage rolled once`() {
        // Given
        val fighter = dexterityOf(thePlayer(SRD_FIGHTER))
        val ally = dexterityOf(anAlly(ALLY_2))
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Dexterity, 13, 2, 2 + fighter)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Lightning)),
            own(aSave(ALLY_2, Ability.Dexterity, 13, 20, 20 + ally)),
            own(DndEvent.Damaged(ALLY_2, 3, false, false, DamageType.Lightning)),
        )

        // When
        val actual = theChainerFacing().answering(BOLT_AT_THE_FIGHTER, 3, 4, 2, 20).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chain at the fighter leaps only to the foe within 10 feet of the fighter, though it may catch three`() {
        // Given
        val fighter = dexterityOf(thePlayer(SRD_FIGHTER))
        val ally = dexterityOf(anAlly(ALLY))
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Dexterity, 13, 2, 2 + fighter)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Lightning)),
            own(aSave(ALLY, Ability.Dexterity, 13, 2, 2 + ally)),
            own(DndEvent.Damaged(ALLY, 7, false, false, DamageType.Lightning)),
        )

        // When
        val actual = theChainerFacing().answering(CHAIN_AT_THE_FIGHTER, 3, 4, 2, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe the chainer cannot see is not caught by the bolt, which takes the next nearest`() {
        // Given
        val fighter = dexterityOf(thePlayer(SRD_FIGHTER))
        val ally = dexterityOf(anAlly(ALLY))
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Dexterity, 13, 2, 2 + fighter)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Lightning)),
            own(aSave(ALLY, Ability.Dexterity, 13, 2, 2 + ally)),
            own(DndEvent.Damaged(ALLY, 7, false, false, DamageType.Lightning)),
        )

        // When
        val unseen = anAlly(ALLY_2).copy(effects = listOf(given(Condition.Invisible, ALLY_2)))
        val actual = theChainerFacing(nearAlly = unseen).answering(BOLT_AT_THE_FIGHTER, 3, 4, 2, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe the sightless chainer cannot see is caught by its bolt, as the nearest`() {
        // Given
        val unseen = anAlly(ALLY_2).copy(effects = listOf(given(Condition.Invisible, ALLY_2)))
        val fighter = dexterityOf(thePlayer(SRD_FIGHTER))
        val ally = dexterityOf(unseen)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Dexterity, 13, 2, 2 + fighter)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Lightning)),
            own(aSave(ALLY_2, Ability.Dexterity, 13, 20, 20 + ally)),
            own(DndEvent.Damaged(ALLY_2, 3, false, false, DamageType.Lightning)),
        )

        // When
        val actual = theChainerFacing(nearAlly = unseen, statBlock = A_SIGHTLESS_CHAINER).answering(BOLT_AT_THE_FIGHTER, 3, 4, 2, 20).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky wizard caught second is asked once the first has saved, with a frame holding only the wizard`() {
        // Given
        val expected = LuckOffer(
            PLAYER, Passive.Lucky.Test.Save, DndFrame.SavesAgainstAction(CHAINER, 0, SEVEN_LIGHTNING, listOf(PLAYER), emptyList()), 3,
        )

        // When
        val fight = anArena(theChainer() to Square(5, 1), aLuckyWizard() to Square(5, 9), anAlly(ALLY_2) to Square(3, 3))
        val actual = fight.answering(BOLT_AT_THE_NEAR_ALLY, 3, 4, 20).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first foe's Luck choice is its own, so a lucky wizard caught after it is still asked before it saves`() {
        // Given
        val ally = dexterityOf(anAlly(ALLY_2))
        val expected = listOf(
            own(aSave(ALLY_2, Ability.Dexterity, 13, 2, 2 + ally)),
            own(DndEvent.Damaged(ALLY_2, 7, false, false, DamageType.Lightning)),
        )

        // When
        val fight = anArena(theChainer() to Square(5, 1), aLuckyWizard() to Square(5, 9), anAlly(ALLY_2) to Square(3, 3))
        val frame = DndFrame.SavesAgainstAction(CHAINER, 0, SEVEN_LIGHTNING, listOf(ALLY_2, PLAYER), emptyList(), Luck.Declined)
        val actual = ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(2))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating fighter caught first keeps its concentration before the rest save, who are held in a frame`() {
        // Given
        val fighter = dexterityOf(thePlayer(SRD_FIGHTER))
        val expected = listOf(
            own(aSave(PLAYER, Ability.Dexterity, 13, 2, 2 + fighter)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Lightning)),
        ) to listOf<Next<DndFrame, DndResume>>(
            Next.Run(DndFrame.ConcentrationSave(PLAYER, Dc.of(10))),
            Next.Run(DndFrame.SavesAgainstAction(CHAINER, 0, SEVEN_LIGHTNING, listOf(ALLY_2), emptyList())),
        )

        // When
        val fight = theChainerFacing(fighter = thePlayer(SRD_FIGHTER).copy(concentratingOn = BLESSING))
        val frame = DndFrame.SavesAgainstAction(CHAINER, 0, SEVEN_LIGHTNING, listOf(PLAYER, ALLY_2), emptyList())
        val result = ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(2)))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action taken up again forces the saves of the foes it still holds, then lets go of what it released`() {
        // Given
        val ally = dexterityOf(anAlly(ALLY))
        val expected = listOf(
            own(aSave(ALLY, Ability.Dexterity, 13, 2, 2 + ally)),
            own(DndEvent.Damaged(ALLY, 7, false, false, DamageType.Lightning)),
        ) to listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.CheckCombatEnd))

        // When
        val frame = DndFrame.SavesAgainstAction(CHAINER, 0, SEVEN_LIGHTNING, listOf(ALLY), listOf(DndFrame.CheckCombatEnd))
        val result = ARENA_RULES.runFrame(frame, theChainerFacing(), ScriptedDice(listOf(2)))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }
}
