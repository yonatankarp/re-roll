package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A gnoll warrior's Rampage (1/Day), a Bonus Action: right after it deals damage to a creature that is already Bloodied
// (at half its Hit Point maximum or less before the damage), it moves up to half its Speed and makes one Rend attack.
// The gnoll on 5,4, on its turn, hits a fighter of 12 Hit Points at most on 5,5 with its Rend for 1d6 + 2.

private val GNOLL = ActorId("gnoll")
private val PLAYER = ActorId.PLAYER
private val RAMPAGE_SPENT = listOf(
    DndEvent.BudgetSpent(GNOLL, Actor.Budget.Part.BonusAction),
    DndEvent.ResourceSpent(GNOLL, Actor.Resource.of(RAMPAGES.name), 1),
)

private fun aGnoll(budget: Actor.Budget = Actor.Budget.Whole) =
    fighter(GNOLL, Actor.Side.Enemy, hp = 27, budget = budget, statBlock = RAMPAGING_GNOLL)

/** The gnoll's turn, it on 5,4 and the fighter at [hp] on 5,5, with [others] on theirs. */
private fun aGnollBeside(hp: Int, vararg others: Pair<Actor, Square>, gnoll: Actor = aGnoll()) =
    anArena(gnoll to Square(5, 4), anAlly(hp = hp) to Square(5, 5), *others)

/** The gnoll's Rend hitting [target], its 1d6 showing [face]: what it adds besides the damage and what it tells, and what comes next. */
private fun DndState.rendHits(face: Int, target: ActorId = ALLY): Pair<List<DndEvent>, List<Next<DndFrame, DndResume>>> {
    val result = RAMPAGE_RULES.runFrame(DndFrame.ApplyHit(GNOLL, REND, target, false, Edge.None), this, ScriptedDice(listOf(face)))
    return result.events.mapNotNull { (it as? Occurrence.Own)?.event }.filter { it !is DndEvent.Damaged } to result.next
}

/** The gnoll's Rend at [target] played through, every frame it queues run in turn, its dice showing [faces]: each roll reported. */
private fun DndState.rendPlayedThrough(target: ActorId, vararg faces: Int): List<DndEvent.RollReported> {
    val dice = ScriptedDice(faces.toList())
    val frames = ArrayDeque<DndFrame>(listOf(DndFrame.AttackRoll(GNOLL, REND, target)))
    var now = this
    val reported = mutableListOf<DndEvent.RollReported>()
    while (frames.isNotEmpty()) {
        val result = RAMPAGE_RULES.runFrame(frames.removeFirst(), now, dice)
        reported += result.events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.RollReported }
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> error("Asked ${next.decision.id}")
            }
        }
    }
    return reported
}

private val LOOK = Next.Run(DndFrame.CheckCombatEnd)

private val NO_RAMPAGE = emptyList<DndEvent>() to listOf<Next<DndFrame, DndResume>>(LOOK)

class RampageTest {
    @Test
    fun `a hit on a fighter already Bloodied sets off the Rampage, and the gnoll rends it again where it stands`() {
        // Given
        val expected = RAMPAGE_SPENT to listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY)), LOOK)

        // When
        val actual = aGnollBeside(hp = 6).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `played through, the Rampage's Rend is made right after the hit that set it off, and only once`() {
        // Given: the player, a fighter of 12 Hit Points at most, at 6 beside the gnoll; the first Rend hits on a 15 for
        // 1 + 2, the Rampage's Rend hits on a 15 too, at the fighter it left on 3
        val expected = listOf(GNOLL to PLAYER, GNOLL to PLAYER)

        // When
        val actual = anArena(aGnoll() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 6) to Square(5, 5))
            .rendPlayedThrough(PLAYER, 15, 1, 15, 1)
            .map { it.actor to (it.against as DndEvent.RollReported.Against.Attack).target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that only now Bloodies the fighter sets off nothing`() {
        // Given
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 7).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once its Rampage is used for the day a hit on a Bloodied fighter sets off nothing`() {
        // Given
        val used = aGnollBeside(hp = 6).apply(DndEvent.ResourceSpent(GNOLL, Actor.Resource.of(RAMPAGES.name), 1))
        val expected = NO_RAMPAGE

        // When
        val actual = used.rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its Bonus Action spent a hit on a Bloodied fighter sets off nothing`() {
        // Given
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 6, gnoll = aGnoll(Actor.Budget.Whole.without(Actor.Budget.Part.BonusAction))).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off its own turn a hit on a Bloodied fighter sets off nothing`() {
        // Given
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 6).onTurnOf(ALLY).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss on a Bloodied fighter sets off nothing`() {
        // Given: a natural 1 misses
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = RAMPAGE_RULES.runFrame(DndFrame.AttackRoll(GNOLL, REND, ALLY), aGnollBeside(hp = 6), ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the Bloodied fighter dropped it moves to rend the most hurt foe, provoking the one whose reach it leaves`() {
        // Given: a corridor north of the gnoll, walled on columns 4 and 6, the hurt ally at its end on 5,1 and another
        // fighter on 4,5 beside the gnoll; the only square beside the hurt ally is 5,2, 10 feet away
        val expected = RAMPAGE_SPENT to listOf(
            Next.Run(DndFrame.AttackRoll(ALLY_2, UNARMED_STRIKE, GNOLL, opportunity = true, provokedFrom = Square(5, 4))),
            Next.Run(DndFrame.FinishMove(GNOLL, Square(5, 2), 0, path = through("5,4 5,3 5,2"))),
            LOOK,
            Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY_3)),
            LOOK,
        )
        val corridor = walledOn(*(0..3).flatMap { y -> listOf(Square(4, y), Square(6, y)) }.toTypedArray())

        // When
        val actual = anArena(
            aGnoll() to Square(5, 4), anAlly(hp = 1) to Square(5, 5), anAlly(ALLY_2) to Square(4, 5),
            anAlly(ALLY_3, hp = 3) to Square(5, 1), terrain = corridor,
        ).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no foe in reach within half its Speed it keeps its Bonus Action and the use`() {
        // Given: the Bloodied fighter dropped and the only other foe on 12,4, every square beside it 30 feet off, past
        // the 15 feet the gnoll may move
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 1, anAlly(ALLY_2) to Square(12, 4)).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnoll held in place rends only a foe it reaches where it stands`() {
        // Given: Grappled, the gnoll's Speed is 0, so the dropped fighter leaves only the foe on 5,2, out of reach
        val held = aGnoll().copy(effects = listOf(given(Condition.Grappled, by = ALLY_2)))
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 1, anAlly(ALLY_2) to Square(5, 2), gnoll = held).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `between foes as hurt it rends the one it reaches where it stands, though another comes first in the order`() {
        // Given: the Bloodied fighter dropped; a fighter of 12 on 5,1, first in the order, is reached only by moving, and
        // another of 12 on 4,5 where the gnoll stands
        val expected = RAMPAGE_SPENT to listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY_3)), LOOK)

        // When
        val actual = anArena(
            aGnoll() to Square(5, 4), anAlly(hp = 1) to Square(5, 5), anAlly(ALLY_2) to Square(5, 1),
            anAlly(ALLY_3) to Square(4, 5),
        ).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `between foes as hurt and reached from as near it rends the one first in the order`() {
        // Given: the Bloodied fighter dropped; two fighters of 12 beside the gnoll, the one on 6,5 first in the order
        val expected = RAMPAGE_SPENT to listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY_3)), LOOK)

        // When
        val actual = anArena(
            aGnoll() to Square(5, 4), anAlly(hp = 1) to Square(5, 5), anAlly(ALLY_3) to Square(6, 5),
            anAlly(ALLY_2) to Square(4, 5),
        ).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a dying fighter sets off the Rampage, and the gnoll rends a foe still standing`() {
        // Given: the fighter on 5,5 at 0 Hit Points, another fighter of 12 on 4,5
        val expected = RAMPAGE_SPENT to listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY_2)), LOOK)

        // When
        val actual = aGnollBeside(hp = 0, anAlly(ALLY_2) to Square(4, 5)).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed gnoll moves up to half its slowed Speed, too short to reach a foe 15 feet off`() {
        // Given: Slowed, the gnoll walks 20 feet, so it may move 10; the Bloodied fighter dropped, the only other foe is
        // on 5,0, and every square beside it is 15 feet away
        val slowed = aGnoll().copy(effects = listOf(slowedBy(ALLY_2)))
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 1, anAlly(ALLY_2) to Square(5, 0), gnoll = slowed).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `unslowed, the gnoll moves 15 feet to rend the foe beyond the slowed one's reach`() {
        // Given: as the slowed gnoll's fight, the gnoll walking its 30 feet, to 4,1, the first of the squares beside the foe
        // 15 feet away
        val expected = RAMPAGE_SPENT to listOf(
            Next.Run(DndFrame.FinishMove(GNOLL, Square(4, 1), 0, path = through("5,4 4,3 3,2 4,1"))), LOOK, Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY_2)), LOOK,
        )

        // When
        val actual = aGnollBeside(hp = 1, anAlly(ALLY_2) to Square(5, 0)).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Bloodied fighter concentrating tries to keep its Concentration before the Rampage's Rend`() {
        // Given: the Rend's 1 + 2 damage calls for a DC 10 Constitution save
        val concentrating = anAlly(hp = 6).copy(concentratingOn = ActiveEffect.Source.of("test:spell"))
        val expected = RAMPAGE_SPENT to listOf(
            Next.Run(DndFrame.ConcentrationSave(ALLY, Dc.of(10))), Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY)), LOOK,
        )

        // When
        val actual = anArena(aGnoll() to Square(5, 4), concentrating to Square(5, 5)).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnoll a command halts takes no Bonus Action, so a hit on a Bloodied fighter sets off nothing`() {
        // Given
        val halted = aGnoll().copy(
            effects = listOf(
                ActiveEffect(ActiveEffect.Source.of("test:effect"), ALLY, ActiveEffect.What.Changes(Modifier.Halted), ActiveEffect.Lasts.UntilEnded),
            ),
        )
        val expected = NO_RAMPAGE

        // When
        val actual = aGnollBeside(hp = 6, gnoll = halted).rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnoll in a gnoll's form, its own Rampage used, rampages with the form's and spends the form's use`() {
        // Given
        val form = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), GNOLL,
            ActiveEffect.What.Changes(Modifier.Form(Monster.Id(RAMPAGING_GNOLL), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val gnoll = fighter(GNOLL, Actor.Side.Enemy, hp = 27, effects = listOf(form), statBlock = RAMPAGING_GNOLL)
        val used = aGnollBeside(hp = 6, gnoll = gnoll).apply(DndEvent.ResourceSpent(GNOLL, Actor.Resource.of(RAMPAGES.name), 1))
        val expected = listOf(
            DndEvent.BudgetSpent(GNOLL, Actor.Budget.Part.BonusAction),
            DndEvent.ResourceSpent(GNOLL, Actor.Resource.of("form:test:monster/rampaging-gnoll:day:rampage"), 1),
        ) to listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ALLY)), LOOK)

        // When
        val actual = used.rendHits(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gnoll's own rampage use and a gnoll's form's are both told as its rampage`() {
        // Given
        val form = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), GNOLL,
            ActiveEffect.What.Changes(Modifier.Form(Monster.Id(RAMPAGING_GNOLL), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val inForm = fighter(GNOLL, Actor.Side.Enemy, hp = 27, effects = listOf(form), statBlock = RAMPAGING_GNOLL)
        val expected = listOf("Rampage", "Rampage")

        // When
        val actual = listOf(
            aGnoll().actionSpending(Actor.Resource.of(RAMPAGES.name), RAMPAGE_RULEBOOK),
            inForm.actionSpending(Actor.Resource.of("form:test:monster/rampaging-gnoll:day:rampage"), RAMPAGE_RULEBOOK),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that dealt no damage to a Bloodied fighter sets off nothing`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aGnollBeside(hp = 6).rampaged(GNOLL, ALLY, emptyList(), RAMPAGE_RULEBOOK).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit holding a party-side zombie at the 1 hit point it had sets off the Rampage`() {
        // Given: 1 + 2 on the Rend, DC 8, which 10 + 3 reaches; none of it leaves the Bloodied zombie's 1 Hit Point, yet it
        // took it
        val fight = anArena(aGnoll() to Square(5, 4), aZombie(hp = 1, side = Actor.Side.Party) to Square(5, 5))
        val dice = ScriptedDice(listOf(1, 10))
        val expected = listOf(Next.Run(DndFrame.AttackRoll(GNOLL, REND, ZOMBIE)), LOOK) to emptyList<Int>()

        // When
        val actual = RAMPAGE_RULES.runFrame(DndFrame.ApplyHit(GNOLL, REND, ZOMBIE, false, Edge.None), fight, dice).next to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
