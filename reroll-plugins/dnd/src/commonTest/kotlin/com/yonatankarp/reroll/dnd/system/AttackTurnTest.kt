package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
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

// Taking an attack on a turn: the action is spent, the attack is rolled, and then whether the fight is over is asked;
// the turn is asked again with what is left. The fighter (longsword +5) on 5,5 and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER

private fun aFighterBesideAGoblin() = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))

private val SWINGING_AT_THE_GOBLIN = TurnChoice.Use(LONGSWORD, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

/** What [answer] on [state]'s turn comes to as the engine plays it, on d20s showing [faces], and the state after. */
private fun DndState.answered(answer: Option.Id, vararg faces: Int): Pair<List<Occurrence<DndEvent>>, DndState> {
    val dice = ScriptedDice(faces.toList())
    val frames = ArrayDeque(listOf(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer)))
    var now = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> error("Asked ${next.decision.id}")
            }
        }
    }
    return events to now
}

private val SPENT = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

class AttackTurnTest {
    @Test
    fun `choosing to swing at the goblin takes that attack`() {
        // Given
        val turn = requireNotNull(ARENA_RULES.nextDecision(aFighterBesideAGoblin()))
        val expected = DndFrame.TakeAction(PLAYER, SWINGING_AT_THE_GOBLIN)

        // When
        val actual = turn.answered(Option.Id("weapon:srd52:item/longsword|goblin"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack spends the action, then is rolled, then asks whether the fight is over and the turn goes on`() {
        // Given
        val expected = listOf(SPENT) to listOf(
            Next.Run(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN)), Next.Run(DndFrame.CheckCombatEnd),
            Next.Run(DndFrame.AfterAction(PLAYER)),
        )

        // When
        val result = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, SWINGING_AT_THE_GOBLIN), aFighterBesideAGoblin(), noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack played through is the action spent, the roll reported, the hit dealt and the goblin sapped`() {
        // Given: Savage Attacker rolls the longsword's d8 twice, 3 and 5, and keeps the 5, plus 3
        val sapped = ActiveEffect(
            ActiveEffect.Source.of("mastery:sap"), PLAYER, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
            ActiveEffect.Lasts.UntilCastersNextTurn,
        )
        val expected = listOf(
            SPENT, reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT),
            Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("savage-attacker"))),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 8, critical = false, massive = false, type = DamageType.Slashing)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, sapped)),
        )

        // When
        val actual = aFighterBesideAGoblin().answered(Option.Id("weapon:srd52:item/longsword|goblin"), 12, 3, 5).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's attack spends its action too`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            reported(GOBLIN, SCIMITAR, 16, 20, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 6, critical = false, massive = false, type = DamageType.Slashing)),
        )

        // When
        val actual = fight.answered(Option.Id("monster:0|player"), 16, 4).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip spends the action and nothing more`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 10), aGoblin() to Square(5, 4))
        val expected = listOf(
            SPENT, reported(PLAYER, CAST_FIRE_BOLT, 12, 17, GOBLIN, 15, A_HIT),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, critical = false, massive = false, type = DamageType.Fire)),
        )

        // When
        val actual = fight.answered(Option.Id("spell:srd52:spell/fire-bolt|goblin"), 12, 7).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after an attack the turn is asked again with its action spent`() {
        // Given
        val expected = Question(
            "dnd5.5e:turn:player:1:b0", PLAYER, "Round 1: player's turn (12 HP).",
            listOf(SECOND_WIND_OPTION, Option(Option.Id("move"), "Move (30 ft left)"), TurnChoice.Pass.option),
        )

        // When
        val after = aFighterBesideAGoblin().answered(Option.Id("weapon:srd52:item/longsword|goblin"), 2).second
        val actual = requireNotNull(ARENA_RULES.nextDecision(after)).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack after moving keeps the feet moved in the turn asked again`() {
        // Given
        val moved = aFighterBesideAGoblin().standing(PLAYER, Square(5, 5), moved = 10)
        val expected = "dnd5.5e:turn:player:1:b10"

        // When
        val after = moved.answered(Option.Id("weapon:srd52:item/longsword|goblin"), 12, 3, 5).second
        val actual = requireNotNull(ARENA_RULES.nextDecision(after)).id

        // Then
        assertEquals(expected, actual)
    }
}
