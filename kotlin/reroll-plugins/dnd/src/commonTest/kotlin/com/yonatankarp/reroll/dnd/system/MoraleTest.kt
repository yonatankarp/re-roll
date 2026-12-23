package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.LeftFight.Way
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A monster its encounter says gives up leaves the fight as a turn ends, once its break is met: surrendering at once,
// or fleeing after the Opportunity Attacks of the foes beside it. A goblin warrior has 10 Hit Points. The player, the
// fighter, stands on 5,5 and has the turn; goblins stand far off unless a test puts one beside it.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("goblin-1")
private val SECOND = ActorId("goblin-2")
private val THIRD = ActorId("goblin-3")
private val CAPTAIN = ActorId("captain")

private fun fleesAt(at: Break) = FightPlan.Breaks(at, null)
private fun surrendersAt(at: Break) = FightPlan.Breaks(null, at)

/** The player on 5,5 with the turn, and each of [goblins] in a row far off, under the [breaks] their encounter set. */
private fun aFightWith(vararg goblins: Actor, breaks: Map<ActorId, FightPlan.Breaks>, index: Int = 0): DndState =
    anArena(
        thePlayer(SRD_FIGHTER) to Square(5, 5), *goblins.mapIndexed { place, it -> it to Square(20 + place * 2, 20) }.toTypedArray(),
        index = index, plan = FightPlan(emptyList(), breaks, emptyList()),
    )

/**
 * [first] run in [state] on dice showing [faces], and every frame it gives after it, depth first, until the turn passes
 * or the fight ends: what happened, and the state then.
 */
private fun ran(state: DndState, first: DndFrame, vararg faces: Int): Pair<List<DndEvent>, DndState> {
    val dice = ScriptedDice(faces.toList())
    var now = state
    val events = mutableListOf<DndEvent>()
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events.mapNotNull { (it as? Occurrence.Own)?.event }
        now = now.after(result.events)
        if (events.any { it == DndEvent.TurnAdvanced || it == DndEvent.CombatEnded }) break
        result.next.reversed().forEach { if (it is Next.Run) frames.addFirst(it.frame) }
    }
    return events to now
}

/** Who left the fight as the turn going on in [state] ended, and how. */
private fun leftAsTheTurnEnds(state: DndState): List<DndEvent.LeftFight> =
    ran(state, DndFrame.EndTurn).first.filterIsInstance<DndEvent.LeftFight>()

class MoraleTest {
    @Test
    fun `a monster written to flee once hurt fights on at its full hit points`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 10), breaks = mapOf(FIRST to fleesAt(Break.AtHp(9))))
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster written to flee once hurt flees as the turn ends once it has lost a hit point`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 9), breaks = mapOf(FIRST to fleesAt(Break.AtHp(9))))
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied goblin flees and one above half its hit points stays`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 5), aGoblin(SECOND, hp = 6),
            breaks = mapOf(FIRST to fleesAt(Break.Bloodied()), SECOND to fleesAt(Break.Bloodied())),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin surrenders at the hit points written while the other fights on`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 3), aGoblin(SECOND),
            breaks = mapOf(FIRST to surrendersAt(Break.AtHp(3))),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that would both surrender and flee surrenders`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 2), aGoblin(SECOND),
            breaks = mapOf(FIRST to FightPlan.Breaks(Break.Bloodied(), Break.AtHp(2))),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one goblin of a line bloodied sends the whole line fleeing, one after the other`() {
        // Given
        val group = fleesAt(Break.Bloodied(group = true))
        val fight = aFightWith(
            aGoblin(FIRST, hp = 10), aGoblin(SECOND, hp = 4), aGoblin(CAPTAIN, statBlock = GUARD_CAPTAIN),
            breaks = mapOf(FIRST to group, SECOND to group),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Fled), DndEvent.LeftFight(SECOND, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin breaking alone is not given up by the rest of its line`() {
        // Given
        val alone = surrendersAt(Break.AtHp(4))
        val fight = aFightWith(aGoblin(FIRST, hp = 10), aGoblin(SECOND, hp = 4), breaks = mapOf(FIRST to alone, SECOND to alone))
        val expected = listOf(DndEvent.LeftFight(SECOND, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin waiting on two of its kind to fall fights on while one is down`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 0), aGoblin(SECOND), aGoblin(THIRD),
            breaks = mapOf(THIRD to fleesAt(Break.Falls(listOf(GOBLIN_WARRIOR), count = 2))),
        )
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin waiting on two of its kind to fall flees once two are down`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 0), aGoblin(SECOND, hp = 0), aGoblin(THIRD), aGoblin(CAPTAIN, statBlock = GUARD_CAPTAIN),
            breaks = mapOf(THIRD to fleesAt(Break.Falls(listOf(GOBLIN_WARRIOR), count = 2))),
        )
        val expected = listOf(DndEvent.LeftFight(THIRD, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin waiting on a goblin and the captain to fall fights on while only the goblin is down`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 0), aGoblin(SECOND), aGoblin(CAPTAIN, statBlock = GUARD_CAPTAIN),
            breaks = mapOf(SECOND to fleesAt(Break.Falls(listOf(GOBLIN_WARRIOR, GUARD_CAPTAIN)))),
        )
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin waiting on a goblin and the captain to fall flees once both are down`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 0), aGoblin(SECOND), aGoblin(CAPTAIN, hp = 0, statBlock = GUARD_CAPTAIN), aGoblin(THIRD),
            breaks = mapOf(SECOND to fleesAt(Break.Falls(listOf(GOBLIN_WARRIOR, GUARD_CAPTAIN)))),
        )
        val expected = listOf(DndEvent.LeftFight(SECOND, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place that would flee surrenders`() {
        // Given
        val held = aGoblin(FIRST, hp = 4, effects = listOf(given(Condition.Restrained, PLAYER)))
        val fight = aFightWith(held, aGoblin(SECOND), breaks = mapOf(FIRST to fleesAt(Break.Bloodied())))
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose own turn ends gives up only as the next turn ends`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 3), aGoblin(SECOND), breaks = mapOf(FIRST to fleesAt(Break.AtHp(3))), index = 1)
        val expected = emptyList<DndEvent.LeftFight>() to listOf(DndEvent.LeftFight(FIRST, Way.Fled))

        // When
        val (events, next) = ran(fight, DndFrame.EndTurn)
        val actual = events.filterIsInstance<DndEvent.LeftFight>() to leftAsTheTurnEnds(next)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin surrendering leaves the order with the turn kept by whoever has it`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 3), aGoblin(SECOND), breaks = mapOf(FIRST to surrendersAt(Break.AtHp(3))), index = 2)
        val expected = listOf(PLAYER, SECOND) to SECOND

        // When
        val after = fight.after(listOf(Occurrence.Own(DndEvent.LeftFight(FIRST, Way.Surrendered))))
        val actual = after.combat?.order to after.combat?.current

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin leaving ends what it laid on the player`() {
        // Given
        val frightening = given(Condition.Frightened, FIRST)
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(frightening)) to Square(5, 5), aGoblin(FIRST, hp = 3) to Square(20, 20),
            aGoblin(SECOND) to Square(22, 20),
            plan = FightPlan(emptyList(), mapOf(FIRST to surrendersAt(Break.AtHp(3))), emptyList()),
        )
        val expected = listOf(
            DndEvent.EffectEnded(PLAYER, frightening.source, FIRST), DndEvent.LeftFight(FIRST, Way.Surrendered),
        )

        // When
        val actual = ran(fight, DndFrame.EndTurn).first.takeWhile { it !is DndEvent.TurnAdvanced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin leaving stops concentrating on its spell`() {
        // Given
        val fight = aFightWith(
            aGoblin(FIRST, hp = 3).copy(concentratingOn = BLESSING), aGoblin(SECOND),
            breaks = mapOf(FIRST to surrendersAt(Break.AtHp(3))),
        )
        val expected = listOf(DndEvent.ConcentrationEnded(FIRST), DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val actual = ran(fight, DndFrame.EndTurn).first.takeWhile { it !is DndEvent.TurnAdvanced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin fleeing from beside the player is given an opportunity attack it gets away from`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(FIRST, hp = 4) to Square(5, 4), aGoblin(SECOND) to Square(20, 20),
            plan = FightPlan(emptyList(), mapOf(FIRST to fleesAt(Break.Bloodied())), emptyList()),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Fled)) to true

        // When
        val (events, after) = ran(fight, DndFrame.EndTurn, 1)
        val actual = events.filterIsInstance<DndEvent.LeftFight>() to (after.actors.getValue(PLAYER).budget.reaction == false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack that drops a fleeing goblin keeps it down in the fight`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(FIRST, hp = 4) to Square(5, 4), aGoblin(SECOND) to Square(20, 20),
            plan = FightPlan(emptyList(), mapOf(FIRST to fleesAt(Break.Bloodied())), emptyList()),
        )
        val expected = Triple(emptyList<DndEvent.LeftFight>(), 0, true)

        // When
        val (events, after) = ran(fight, DndFrame.EndTurn, 19, 6, 6, 6, 6, 6, 6)
        val actual = Triple(
            events.filterIsInstance<DndEvent.LeftFight>(), after.actors.getValue(FIRST).hp, FIRST in after.combat?.order.orEmpty(),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is won once every foe left in it gives up, each leaving first`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 0), aGoblin(SECOND, hp = 3), breaks = mapOf(SECOND to surrendersAt(Break.AtHp(3))))
        val expected = listOf(DndEvent.LeftFight(SECOND, Way.Surrendered), DndEvent.CombatEnded)

        // When
        val actual = ran(fight, DndFrame.CheckCombatEnd).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that gives up makes no reaction while the fight goes on`() {
        // Given
        val fight = aFightWith(aGoblin(FIRST, hp = 3), aGoblin(SECOND), breaks = mapOf(FIRST to fleesAt(Break.AtHp(3))))
        val expected = listOf(DndEvent.BudgetSpent(FIRST, Actor.Budget.Part.Reaction))

        // When
        val actual = ran(fight, DndFrame.CheckCombatEnd).first

        // Then
        assertEquals(expected, actual)
    }
}
