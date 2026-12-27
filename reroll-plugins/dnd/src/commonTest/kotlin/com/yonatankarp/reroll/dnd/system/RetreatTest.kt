package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// An encounter keeps its monsters as the party left them when it ran from their fight, until a Long Rest: met again,
// each goblin still standing has the Hit Points, the uses spent and the lasting effects it had, and the dead are not
// fielded. The fighter runs from the two roadside goblin warriors, its first goblin hurt and its second slain.

private val PLAYER = ActorId.PLAYER
private val FIRST = ROADSIDE_GOBLIN_1
private val SECOND = ROADSIDE_GOBLIN_2
private val ROADSIDE = Encounter.Id("roadside")
private val REARGUARD = Encounter.Id("rearguard")

/** How the party left the rearguard, a fight other than the roadside one: its goblin standing on 3 Hit Points. */
private val THE_REARGUARD_LEFT = Retreat(
    mapOf(ActorId("rearguard:goblin-warrior-1") to Retreat.Foe(3, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(0))),
    emptySet(),
)

/** The fighter having run from the rearguard as [THE_REARGUARD_LEFT] says. */
private fun aRunThatRanFromTheRearguard() = aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(REARGUARD, THE_REARGUARD_LEFT))

/** A use a day of the goblin's, spent. */
private val A_DAILY_USE = Actor.Resource.of("day:scimitar")

/** The fighter's curse on a goblin, Blinded for three more hours, which outlasts the fight. */
private val BLINDED_FOR_HOURS = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/blindness-deafness"), PLAYER, ActiveEffect.What.Has(Condition.Blinded),
    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Hours(3),
)

/** A goblin knocked Prone, which ends with the fight. */
private val PRONE = ActiveEffect(
    ActiveEffect.Source.ofTactic("shove"), PLAYER, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded,
)

/** What of a goblin lasts from fight to fight. */
private data class Lasting(val hp: Int, val tempHp: Int, val spent: Int, val effects: List<ActiveEffect>, val exhaustion: Int)

private fun Actor.lasting() = Lasting(hp, tempHp, spent[A_DAILY_USE], effects, exhaustion.levels)

/** The roadside fight on the seed named, the first goblin left on 4 of its 10 Hit Points with what [hurt] adds, the second slain. */
private fun theRoadsideFoughtAndHurt(vararg hurt: DndEvent) = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0").after(
    DndEvent.Damaged(FIRST, 6, critical = false, massive = false),
    DndEvent.Damaged(SECOND, 10, critical = false, massive = false),
    *hurt,
)

/** [this] fight once the party ran from it. */
private fun DndState.ranFrom(): DndState = after(fled(this, SRD_RULEBOOK))

/** The roadside fight, the party having run from it as [theRoadsideFoughtAndHurt] left it, then [between] happening. */
private fun theRoadsideMetAgain(vararg hurt: DndEvent, between: List<DndEvent> = emptyList()) =
    theRoadsideFoughtAndHurt(*hurt).ranFrom().after(*between.toTypedArray()).fighting(ROADSIDE_FIGHT, "start-0")

class RetreatTest {
    @Test
    fun `a goblin hurt before the party ran is met again with the hit points, temporary hit points, uses and exhaustion it had`() {
        // Given
        val expected = Lasting(hp = 4, tempHp = 3, spent = 1, effects = emptyList(), exhaustion = 1)

        // When
        val actual = theRoadsideMetAgain(
            DndEvent.TempHpGained(FIRST, 3), DndEvent.ResourceSpent(FIRST, A_DAILY_USE, 1), DndEvent.ExhaustionChanged(FIRST, 1),
        ).actors.getValue(FIRST).lasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin keeps the curse that outlasts the fight and loses the prone that ends with it`() {
        // Given
        val expected = listOf(BLINDED_FOR_HOURS)

        // When
        val actual = theRoadsideMetAgain(DndEvent.EffectAdded(FIRST, PRONE), DndEvent.EffectAdded(FIRST, BLINDED_FOR_HOURS))
            .actors.getValue(FIRST).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin slain before the party ran is not fielded again`() {
        // Given
        val expected = listOf(PLAYER, FIRST)

        // When
        val actual = theRoadsideMetAgain().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that fled the fight before the party ran is not fielded again`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0").after(DndEvent.LeftFight(SECOND, DndEvent.LeftFight.Way.Fled))
        val expected = listOf(PLAYER, FIRST)

        // When
        val actual = fight.ranFrom().fighting(ROADSIDE_FIGHT, "start-0").combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin raised past its maximum by an effect that ends with the fight is kept at its maximum`() {
        // Given
        val raised = ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/aid"), FIRST, ActiveEffect.What.Changes(Modifier.MaxHpBonus(5)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-0")
            .after(DndEvent.EffectAdded(FIRST, raised), DndEvent.Healed(FIRST, 4))
        val expected = 10

        // When
        val actual = fight.ranFrom().fighting(ROADSIDE_FIGHT, "start-0").actors.getValue(FIRST).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest between the fights meets the hurt goblin fresh and keeps the slain one gone`() {
        // Given
        val expected = listOf(aFreshGoblin(FIRST))

        // When
        val actual = theRoadsideMetAgain(
            DndEvent.ResourceSpent(FIRST, A_DAILY_USE, 1), DndEvent.EffectAdded(FIRST, BLINDED_FOR_HOURS),
            between = listOf(DndEvent.RestFinished(Rest.Long, 8)),
        ).actors.values.filter { it.side == Actor.Side.Enemy }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest between the fights gives the hurt goblin nothing back`() {
        // Given
        val expected = listOf(PLAYER, FIRST) to Lasting(hp = 4, tempHp = 0, spent = 1, effects = emptyList(), exhaustion = 0)

        // When
        val again = theRoadsideMetAgain(
            DndEvent.ResourceSpent(FIRST, A_DAILY_USE, 1), between = listOf(DndEvent.RestFinished(Rest.Short, 1)),
        )
        val actual = again.combat?.order to again.actors.getValue(FIRST).lasting()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hours between the fights run down the goblin's curse`() {
        // Given
        val expected = listOf(BLINDED_FOR_HOURS.copy(lingers = ActiveEffect.Lingers.Hours(1)))

        // When
        val actual = theRoadsideMetAgain(DndEvent.EffectAdded(FIRST, BLINDED_FOR_HOURS), between = listOf(DndEvent.TimePassed(2)))
            .actors.getValue(FIRST).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `running from the fight met again keeps the goblin slain the first time gone`() {
        // Given
        val again = theRoadsideMetAgain()
        val expected = listOf(PLAYER, FIRST)

        // When
        val actual = again.ranFrom().fighting(ROADSIDE_FIGHT, "start-0").combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `winning the fight met again forgets how the party left it`() {
        // Given
        val won = theRoadsideMetAgain().after(DndEvent.Damaged(FIRST, 4, critical = false, massive = false))
        val expected = emptyMap<Encounter.Id, Retreat>()

        // When
        val actual = won.after(THE_RULES.runFrame(DndFrame.CheckCombatEnd, won, noDice()).events).retreats

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest leaves a fight with every monster gone with no one to field, and it is won with its loot once`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(REARGUARD, Retreat(emptyMap(), emptySet())), DndEvent.RestFinished(Rest.Long, 8))
            .fighting(REARGUARD_FIGHT, "start-0")
        val expected = Triple(listOf(PLAYER), Encounter.Outcome.Victory, 1)

        // When
        val events = THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events
        val actual = Triple(
            fight.combat?.order,
            events.firstNotNullOfOrNull { ((it as? Occurrence.Told)?.event as? NarrativeEvent.EncounterEnded)?.outcome },
            events.count { (it as? Occurrence.Own)?.event is DndEvent.TreasureFound },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept on more hit points than its stat block has is fielded at its maximum`() {
        // Given
        val kept = Retreat(mapOf(FIRST to Retreat.Foe(500, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(0))), emptySet())
        val expected = 10

        // When
        val actual = aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(ROADSIDE, kept)).fighting(ROADSIDE_FIGHT, "start-0")
            .actors.getValue(FIRST).hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight lost that the adventure carries on from keeps no record of its monsters`() {
        // Given
        val defeatContinues = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = true)
        val ranFrom = theRoadsideFoughtAndHurt().ranFrom()
        val fight = ranFrom.after(THE_RULES.startEncounter(ROADSIDE_FIGHT, defeatContinues, ranFrom, seeded("start-0")).events)
        val lost = fight.after(DndEvent.Damaged(PLAYER, fight.actors.getValue(PLAYER).hp, critical = false, massive = false))
        val expected = emptyMap<Encounter.Id, Retreat>()

        // When
        val actual = lost.after(THE_RULES.runFrame(DndFrame.CheckCombatEnd, lost, noDice()).events).retreats

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `winning one fight forgets only how the party left that one`() {
        // Given
        val won = aRunThatRanFromTheRearguard().fighting(ROADSIDE_FIGHT, "start-0").ranFrom().fighting(ROADSIDE_FIGHT, "start-0")
            .after(DndEvent.Damaged(FIRST, 10, critical = false, massive = false), DndEvent.Damaged(SECOND, 10, critical = false, massive = false))
        val expected = mapOf(REARGUARD to THE_REARGUARD_LEFT)

        // When
        val actual = won.after(THE_RULES.runFrame(DndFrame.CheckCombatEnd, won, noDice()).events).retreats

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `running from one fight keeps how the party left another`() {
        // Given
        val fight = aRunThatRanFromTheRearguard().fighting(ROADSIDE_FIGHT, "start-0")
        val expected = setOf(REARGUARD, ROADSIDE) to THE_REARGUARD_LEFT

        // When
        val retreats = fight.ranFrom().retreats
        val actual = retreats.keys to retreats[REARGUARD]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest between the fights runs the goblin's curse down by its hour`() {
        // Given
        val expected = listOf(BLINDED_FOR_HOURS.copy(lingers = ActiveEffect.Lingers.Hours(2)))

        // When
        val actual = theRoadsideMetAgain(DndEvent.EffectAdded(FIRST, BLINDED_FOR_HOURS), between = listOf(DndEvent.RestFinished(Rest.Short, 1)))
            .actors.getValue(FIRST).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run that ran from a fight is not the same as one that never did`() {
        // Given
        val never = aRunAs(SRD_FIGHTER)

        // When
        val ran = aRunThatRanFromTheRearguard()

        // Then
        assertNotEquals(never, ran)
    }
}
