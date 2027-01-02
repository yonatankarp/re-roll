package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A walk that leaves a foe's reach provokes its Opportunity Attack: the foe spends its Reaction and attacks, before the
// walk finishes, with the first action it knows that is not a spell and reaches 10 feet or less, of those whose reach
// the walk leaves. Foes provoke in the Initiative order. The fighter on 5,5 and a goblin warrior beside it on 5,4,
// the first creature's turn, on open ground of 30 by 30.

private val PLAYER = ActorId.PLAYER

/** What [actor] walking to [to] in this fight gives: what happened, and the frames to run next. */
private fun DndState.walking(actor: ActorId, to: Square) =
    TACTIC_RULES.runFrame(DndFrame.Move(actor, to), this, noDice()).let { it.events to it.next }

/**
 * What a walk to [to] of [feet] through [path] gives once [attacks], each a foe and its action, are provoked from
 * [mover] on [from].
 */
private fun provoking(
    mover: ActorId,
    to: Square,
    feet: Int,
    vararg attacks: Pair<ActorId, KnownAction.Id>,
    from: Square = Square(5, 5),
    path: List<Square>,
) =
    emptyList<Occurrence<DndEvent>>() to
        attacks.map { (foe, action) -> Next.Run(DndFrame.AttackRoll(foe, action, mover, opportunity = true, provokedFrom = from)) } +
        Next.Run(DndFrame.FinishMove(mover, to, feet, path = path)) + Next.Run(DndFrame.CheckCombatEnd)

private fun theFighterBeside(goblin: Actor) = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), goblin to Square(5, 4))

class OpportunityAttackTest {
    @Test
    fun `a goblin the fighter knocked prone, not charmed, still strikes as it steps away`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER)))
        val expected = provoking(PLAYER, Square(5, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(prone).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter has charmed lets it step away`() {
        // Given
        val charmed = aGoblin(effects = listOf(given(Condition.Charmed, by = PLAYER)))
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(charmed).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping out of a goblin's reach is slashed at before it gets there`() {
        // Given
        val expected = provoking(PLAYER, Square(5, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(aGoblin()).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping round a goblin and still beside it provokes nothing`() {
        // Given
        val expected = provoking(PLAYER, Square(6, 5), 5, path = through("5,5 6,5"))

        // When
        val actual = theFighterBeside(aGoblin()).walking(PLAYER, Square(6, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping round a goblin and then away provokes it`() {
        // Given
        val expected = provoking(PLAYER, Square(7, 3), 10, GOBLIN to SCIMITAR, path = through("5,5 6,4 7,3"))

        // When
        val actual = theFighterBeside(aGoblin()).walking(PLAYER, Square(7, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking the cheapest way past a goblin, which keeps out of its reach, provokes nothing`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 8), aGoblin() to Square(6, 5))
        val expected = provoking(PLAYER, Square(5, 2), 30, path = through("5,8 4,7 3,6 2,5 3,4 4,3 5,2"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter that disengaged provokes nothing`() {
        // Given
        val disengaged = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Disengage, by = PLAYER)))
        val fight = anArena(disengaged to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter provokes nothing`() {
        // Given
        val invisible = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Invisible, by = PLAYER)))
        val fight = anArena(invisible to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that hid but is outlined provokes the goblin beside it`() {
        // Given
        val outlined = thePlayer(SRD_FIGHTER, effects = hiding(PLAYER) + outlinedBy())
        val fight = anArena(outlined to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its reaction spent makes no opportunity attack`() {
        // Given
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(aGoblin().copy(budget = REACTION_SPENT)).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept from taking reactions makes no opportunity attack`() {
        // Given
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(aGoblin().takingNoReactions()).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin makes no opportunity attack`() {
        // Given
        val stunned = aGoblin(effects = listOf(given(Condition.Stunned, by = PLAYER)))
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(stunned).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin makes no opportunity attack`() {
        // Given
        val blinded = aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER)))
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(blinded).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points makes no opportunity attack`() {
        // Given
        val expected = provoking(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))

        // When
        val actual = theFighterBeside(aGoblin(hp = 0)).walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping out of the range of a goblin with only its shortbow provokes nothing`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 20), anArcherGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 21), 5, path = through("5,20 5,21"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 21))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping out of both goblins' reach provokes each, in the order the walk leaves them`() {
        // Given: the walk to 7,5 goes by 6,4, leaving the reach of the second goblin, on 5,6, first
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 6),
        )
        val expected = provoking(PLAYER, Square(7, 5), 10, GOBLIN_2 to SCIMITAR, GOBLIN to SCIMITAR, path = through("5,5 6,4 7,5"))

        // When
        val actual = fight.walking(PLAYER, Square(7, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping out of one goblin's reach and staying in the other's provokes only the one left`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(4, 6),
        )
        val expected = provoking(PLAYER, Square(6, 4), 5, GOBLIN_2 to SCIMITAR, path = through("5,5 6,4"))

        // When
        val actual = fight.walking(PLAYER, Square(6, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 10 to 15 feet of a goblin reaching 10 feet provokes it`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aPikeGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 5, GOBLIN to SCIMITAR, from = Square(5, 6), path = through("5,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 5 to 10 feet of a goblin reaching 10 feet provokes nothing`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aPikeGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 6), 5, path = through("5,5 5,6"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 10 to 15 feet of a goblin with a scimitar and a glaive provokes the glaive`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aGlaiveGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 5, GOBLIN to GLAIVE, from = Square(5, 6), path = through("5,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 5 to 10 feet of a goblin with a scimitar and a glaive provokes the scimitar, listed first`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGlaiveGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 6), 5, GOBLIN to SCIMITAR, path = through("5,5 5,6"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }
}
