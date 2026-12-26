package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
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

    @Test
    fun `the lucky wizard is asked before the drake's jolt, the moment kept to rerun and nothing spent or rolled yet`() {
        // Given
        val fight = theJoltingDrakeFacing(aLuckyWizard())
        val expected = LuckOffer(PLAYER, Passive.Lucky.Test.Save, DndFrame.LegendaryMoment(PLAYER), 3) to emptyList<Occurrence<DndEvent>>()

        // When
        val stepped = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, noDice())
        val actual = stepped.next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision.resume to stepped.events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point on the jolt's save spends it, the jolt's uses once, and rolls with advantage`() {
        // Given
        val fight = theJoltingDrakeFacing(aLuckyWizard())
        val expected = listOf(luckSpentBy(PLAYER)) to Triple(JOLT_SPENT, listOf(17), listOf(3))

        // When
        val events = fight.played(DndFrame.LegendaryMoment(PLAYER), 3, 4, 2, 17, rules = WIZARD_AND_DRAKES, answering = { _, _ -> SPEND }).events
        val actual = events.filter { it == luckSpentBy(PLAYER) } to Triple(drakeSpent(events), naturalsOf(events), damagesTo(PLAYER, events))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling the jolt's save as it is spends no point and the jolt's uses once`() {
        // Given
        val fight = theJoltingDrakeFacing(aLuckyWizard())
        val expected = emptyList<Occurrence<DndEvent>>() to Triple(JOLT_SPENT, listOf(2), listOf(7))

        // When
        val events = fight.played(DndFrame.LegendaryMoment(PLAYER), 3, 4, 2, rules = WIZARD_AND_DRAKES, answering = { _, _ -> DECLINE }).events
        val actual = events.filter { it == luckSpentBy(PLAYER) } to Triple(drakeSpent(events), naturalsOf(events), damagesTo(PLAYER, events))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the moment rerun after the answer jolts the same foe it asked, not the companion beside it`() {
        // Given
        val fight = anArena(
            aLuckyWizard().copy(hp = 5) to Square(5, 5), anAlly(hp = 12) to Square(6, 5),
            aDrake(statBlock = JOLTING_DRAKE) to Square(5, 4),
        )
        val expected = PLAYER to listOf(PLAYER)

        // When
        val asked = (WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, noDice()).next.single() as Next.Ask).decision.resume as LuckOffer
        val rerun = WIZARD_AND_DRAKES.runFrame(asked.roll.lucked(Luck.Declined), fight, scripted(3, 4, 2)).events
        val actual = asked.bearer to rerun.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>().map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the moment the jolt queues next carries no luck`() {
        // Given
        val fight = theJoltingDrakeFacing(aLuckyWizard())
        val expected = DndFrame.LegendaryMoment(DRAKE)

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER, Luck.Spent), fight, scripted(3, 4, 2, 17)).next
            .filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.filterIsInstance<DndFrame.LegendaryMoment>().single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion spends its point on the jolt's save unasked`() {
        // Given
        val fight = anArena(aLuckyCompanion() to Square(5, 5), aDrake(statBlock = JOLTING_DRAKE) to Square(5, 4))
        val expected = listOf(Next.Run<DndFrame>(DndFrame.LegendaryMoment(ALLY, Luck.Spent)))

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky wizard whose wisdom saves have advantage already is not asked before the jolt`() {
        // Given
        val steady = ActiveEffect(
            ActiveEffect.Source.of("test:steady"), PLAYER, ActiveEffect.What.Changes(Modifier.AdvantageOnSavesWith(Ability.Wisdom)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theJoltingDrakeFacing(aLuckyWizard().copy(effects = listOf(steady)))

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, scripted(3, 4, 2, 17)).asked()

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `the moment rerun with a lucky companion's point spends it once and rolls its save with advantage`() {
        // Given
        val fight = anArena(aLuckyCompanion() to Square(5, 5), aDrake(statBlock = JOLTING_DRAKE) to Square(5, 4))
        val expected = listOf(luckSpentBy(ALLY)) to listOf(17)

        // When
        val events = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(ALLY, Luck.Spent), fight, scripted(3, 4, 2, 17)).events
        val actual = events.filter { it == luckSpentBy(ALLY) } to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky wizard with advantage on the jolt's save already spends no point on it`() {
        // Given
        val fight = theJoltingDrakeFacing(aLuckyWizard().copy(effects = listOf(steadyOn(Ability.Wisdom))))

        // When
        val actual = fight.played(DndFrame.LegendaryMoment(PLAYER), 3, 4, 2, 17, rules = WIZARD_AND_DRAKES).events.filter { it == luckSpentBy(PLAYER) }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a lucky wizard with advantage on wisdom saves is still asked before the shock's dexterity save`() {
        // Given
        val fight = anArena(aLuckyWizard().copy(effects = listOf(steadyOn(Ability.Wisdom))) to Square(5, 5), aDrake(statBlock = SHOCKING_DRAKE) to Square(5, 4))
        val expected = LuckOffer(PLAYER, Passive.Lucky.Test.Save, DndFrame.LegendaryMoment(PLAYER), 3)

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, noDice()).next
            .filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.resume

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake's rend asks no luck point, as it forces no save`() {
        // Given
        val fight = anArena(aLuckyWizard() to Square(5, 5), aDrake() to Square(5, 4))

        // When
        val actual = WIZARD_AND_DRAKES.runFrame(DndFrame.LegendaryMoment(PLAYER), fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>()

        // Then
        assertEquals(emptyList(), actual)
    }
}

private val SPEND = Option.Id("luck")
private val DECLINE = Option.Id("decline")

/** The jolting drake's two uses spent on its Jolt, the first option it prints. */
private val JOLT_SPENT = legendarySpent(DRAKE, place = 0)

private fun theJoltingDrakeFacing(hero: Actor): DndState = anArena(hero to Square(5, 5), aDrake(statBlock = JOLTING_DRAKE) to Square(5, 4))

private fun drakeSpent(events: List<Occurrence<DndEvent>>): List<DndEvent> =
    events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filter { it is DndEvent.ResourceSpent && it.actor == DRAKE }

private fun damagesTo(actor: ActorId, events: List<Occurrence<DndEvent>>): List<Int> =
    events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>().filter { it.actor == actor }.map { it.amount }

private fun scripted(vararg faces: Int) = ScriptedDice(faces.toList())

// Advantage on [ability]'s saves for the player, from a made-up source.
private fun steadyOn(ability: Ability) = ActiveEffect(
    ActiveEffect.Source.of("test:steady"), PLAYER, ActiveEffect.What.Changes(Modifier.AdvantageOnSavesWith(ability)), ActiveEffect.Lasts.UntilEnded,
)

/** A drake made up whose one Legendary Action, Shock, forces a Dexterity save (DC 13, 2d6 Lightning, half on a success). */
private val SHOCKING_DRAKE: ContentId = requireNotNull(ContentId.parse("test:monster/shocking-drake"))

private val SHOCKING: Monster = Monster(
    15, 30, abilityScores(16, 12, 14, 6, 10, 8), 2, 1,
    listOf(
        action("Rend", 6, 5, printed("1d8", 3, DamageType.Slashing)),
        Monster.SaveAction("Shock", 120, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Lightning)), halved = true)),
    ),
    null, initiative = 1, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
    legendary = Monster.Legendary(3, listOf(Monster.Legendary.Option.Makes("Shock", makes = 1, oncePerRound = false, moves = false)), null),
)

/** The rules of a run with the SRD's fighter and wizard, its gear and monsters, the legendary drakes and the shocking drake. */
private val WIZARD_AND_DRAKES: DndSystem = DndSystem(
    when (val result = Rulebook.of(listOf(SRD_FIGHTER, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + LEGENDARY_DRAKES + (Monster.Id(SHOCKING_DRAKE) to SHOCKING), items = emptyMap())) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)
