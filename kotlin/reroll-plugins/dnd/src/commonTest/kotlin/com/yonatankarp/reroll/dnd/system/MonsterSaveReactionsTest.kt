package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action (the saver, SaverFixture, on 5,1) at a hero 20 feet south on 5,5: the hero is asked
// about a Luck Point before its save, as before a save spell's, and strikes back with Hellish Rebuke right after the
// damage, as after a save spell's. The Lash: 2d6 Psychic, Wisdom DC 13, half on a success; the Spark: none on a success.

private val SAVER = ActorId("saver")
private val PLAYER = ActorId.PLAYER
private val LASH = Option.Id("monster:1|player")
private val SPARK = Option.Id("monster:2|player")

private fun theSaverFacing(hero: Actor): DndState =
    anArena(fighter(SAVER, Actor.Side.Enemy, hp = 30, statBlock = A_SAVER) to Square(5, 1), hero to Square(5, 5))

/** The saver's turn step making the save action [answer]. */
private fun DndState.taking(answer: Option.Id): DndFrame.TakeAction =
    requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer) as DndFrame.TakeAction

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

private val ASKED_ON_A_SAVE = Question(
    "dnd5.5e:luck:player:save", PLAYER, "Spend a Luck Point for Advantage on this saving throw? 3 left.",
    listOf(Option(Option.Id("luck"), "Spend a Luck Point"), Option(Option.Id("decline"), "Roll as it is")),
)

class MonsterSaveReactionsTest {
    @Test
    fun `the lucky wizard is asked before the lash's save, nothing paid or rolled yet`() {
        // Given
        val fight = theSaverFacing(aLuckyWizard())
        val expected = ASKED_ON_A_SAVE to emptyList<Occurrence<DndEvent>>()

        // When
        val stepped = ARENA_RULES.runFrame(fight.taking(LASH), fight, noDice())
        val actual = stepped.asked() to stepped.events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point rolls the save with advantage, the higher of a 2 and a 17 counting`() {
        // Given
        val fight = theSaverFacing(aLuckyWizard())
        val expected = true to listOf(17)

        // When
        val events = fight.played(fight.taking(LASH).lucked(Luck.Spent), 3, 4, 2, 17).events
        val actual = (luckSpentBy(PLAYER) in events) to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling as it is spends nothing and rolls one d20`() {
        // Given
        val fight = theSaverFacing(aLuckyWizard())
        val expected = false to listOf(2)

        // When
        val events = fight.played(fight.taking(LASH).lucked(Luck.Declined), 3, 4, 2).events
        val actual = (luckSpentBy(PLAYER) in events) to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated lucky wizard is not asked, the save rolled as it is`() {
        // Given
        val dazed = aLuckyWizard().copy(effects = listOf(given(Condition.Incapacitated, SAVER)))
        val fight = theSaverFacing(dazed)
        val expected = null to listOf(2)

        // When
        val stepped = ARENA_RULES.runFrame(fight.taking(LASH), fight, scripted(3, 4, 2))
        val actual = stepped.asked() to naturalsOf(stepped.events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky wizard whose wisdom saves have advantage already is not asked`() {
        // Given
        val steady = ActiveEffect(
            ActiveEffect.Source.of("test:steady"), PLAYER, ActiveEffect.What.Changes(Modifier.AdvantageOnSavesWith(Ability.Wisdom)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theSaverFacing(aLuckyWizard().copy(effects = listOf(steady)))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(LASH), fight, scripted(3, 4, 2, 17)).asked()

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `a lucky companion spends its point on the save unasked`() {
        // Given
        val fight = anArena(fighter(SAVER, Actor.Side.Enemy, hp = 30, statBlock = A_SAVER) to Square(5, 1), aLuckyCompanion() to Square(5, 5))
        val frame = DndFrame.TakeAction(SAVER, TurnChoice.Use(KnownAction.Id.Printed(1), ALLY, fight.actors.getValue(ALLY).looks(ARENA_RULEBOOK)))
        val expected = listOf(Next.Run<DndFrame>(frame.lucked(Luck.Spent)))

        // When
        val actual = ARENA_RULES.runFrame(frame, fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard knowing hellish rebuke is offered it at the saver right after the lash's damage`() {
        // Given
        val fight = theSaverFacing(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20))
        val expected = Next.Run<DndFrame>(DndFrame.OfferReaction(Trigger.Damaged(PLAYER, SAVER, 7)))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(LASH), fight, scripted(3, 4, 2)).next.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked to rebuke the saver once the lash lands`() {
        // Given
        val fight = theSaverFacing(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20))
        val expected: Trigger = Trigger.Damaged(PLAYER, SAVER, 7)

        // When
        val actual = (fight.played(fight.taking(LASH), 3, 4, 2).asked as? ReactionOffer)?.trigger

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spark the wizard saves against deals nothing and offers no rebuke`() {
        // Given
        val fight = theSaverFacing(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(SPARK), fight, scripted(2, 3, 4, 20)).next.filterIsInstance<Next.Run<DndFrame>>()
            .any { it.frame is DndFrame.OfferReaction }

        // Then
        assertEquals(false, actual)
    }

    @Test
    fun `a fighter knowing no rebuke is offered nothing after the lash`() {
        // Given
        val fight = theSaverFacing(thePlayer(SRD_FIGHTER))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(LASH), fight, scripted(3, 4, 2)).next.filterIsInstance<Next.Run<DndFrame>>()
            .any { it.frame is DndFrame.OfferReaction }

        // Then
        assertEquals(false, actual)
    }

    @Test
    fun `a concentrating wizard is offered the rebuke before its concentration save`() {
        // Given
        val fight = theSaverFacing(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20).copy(concentratingOn = BLESSING))
        val expected = listOf(DndFrame.OfferReaction(Trigger.Damaged(PLAYER, SAVER, 7)), DndFrame.ConcentrationSave(PLAYER, Dc.of(10)))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(LASH), fight, scripted(3, 4, 2)).next
            .filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky wizard whose dexterity saves have advantage already is not asked before the spark`() {
        // Given
        val steady = ActiveEffect(
            ActiveEffect.Source.of("test:steady"), PLAYER, ActiveEffect.What.Changes(Modifier.AdvantageOnSavesWith(Ability.Dexterity)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theSaverFacing(aLuckyWizard().copy(effects = listOf(steady)))

        // When
        val actual = ARENA_RULES.runFrame(fight.taking(SPARK), fight, scripted(2, 3, 4, 2, 17)).asked()

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `a wizard knowing hellish rebuke is offered it at a drake whose jolt's needle hurt it`() {
        // Given
        val fight = anArena(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20) to Square(5, 5), aDrake(statBlock = JOLTING_DRAKE) to Square(5, 4))
        val expected = Next.Run<DndFrame>(DndFrame.OfferReaction(Trigger.Damaged(PLAYER, DRAKE, 7)))

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, scripted(3, 4, 2)).next.first()

        // Then
        assertEquals(expected, actual)
    }
}

private fun scripted(vararg faces: Int) = ScriptedDice(faces.toList())

/** The rules of a run with the SRD's fighter and wizard, its gear and monsters, and the legendary drakes. */
private val WIZARD_AND_DRAKES: DndSystem = DndSystem(
    when (val result = Rulebook.of(listOf(SRD_FIGHTER, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + LEGENDARY_DRAKES, items = emptyMap())) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)
