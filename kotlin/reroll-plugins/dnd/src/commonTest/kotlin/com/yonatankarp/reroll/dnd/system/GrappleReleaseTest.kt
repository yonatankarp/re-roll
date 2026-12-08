package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A grapple ends as the fight is looked at, before whether it is over: when its grappler is gone, down or
// Incapacitated, or farther than 5 feet from the creature it holds. The fighter on 5,5, held by a goblin warrior.

private val PLAYER = ActorId.PLAYER
private val GRAPPLE = ActiveEffect.Source.of("tactic:grapple")
private val NOTHING = emptyList<Occurrence<DndEvent>>()

private fun DndState.lookedAt() = TACTIC_RULES.runFrame(DndFrame.CheckCombatEnd, this, noDice()).events

private fun released(held: ActorId, grappler: ActorId) = Occurrence.Own(DndEvent.EffectEnded(held, GRAPPLE, grappler))

private fun theFighterHeldBy(vararg grapplers: String) = thePlayer(SRD_FIGHTER, effects = grapplers.map { grappledBy(ActorId(it)) })

class GrappleReleaseTest {
    @Test
    fun `a grappler beside its hold keeps it`() {
        // Given
        val expected = NOTHING

        // When
        val actual = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 5), aGoblin() to Square(5, 4)).lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappler 10 feet off lets go`() {
        // Given
        val fight = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 6), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(20, 20))
        val expected = listOf(released(PLAYER, GOBLIN))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappler down lets go`() {
        // Given
        val fight = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(20, 20))
        val expected = listOf(released(PLAYER, GOBLIN))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappler stunned lets go`() {
        // Given
        val stunned = aGoblin(effects = listOf(given(Condition.Stunned, by = PLAYER)))
        val expected = listOf(released(PLAYER, GOBLIN))

        // When
        val actual = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 5), stunned to Square(5, 4)).lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappler gone from the run lets go`() {
        // Given
        val expected = listOf(released(PLAYER, ActorId("ghost")))

        // When
        val actual = anArena(theFighterHeldBy("ghost") to Square(5, 5), aGoblin() to Square(5, 4)).lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappler with no square stands beside its hold`() {
        // Given
        val expected = NOTHING

        // When
        val actual = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(GOBLIN).lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two grapples only the one gone too far ends`() {
        // Given
        val fight = anArena(
            theFighterHeldBy(GOBLIN.value, GOBLIN_2.value) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 9),
        )
        val expected = listOf(released(PLAYER, GOBLIN_2))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter dropped lets go of the goblin it held`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(9, 9),
            aGoblin(effects = listOf(grappledBy(PLAYER))) to Square(5, 4),
        )
        val expected = listOf(released(GOBLIN, PLAYER))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grapple ends before the fight is won`() {
        // Given
        val fight = anArena(theFighterHeldBy(GOBLIN.value) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4))
        val expected = listOf(
            released(PLAYER, GOBLIN),
            Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory)),
            Occurrence.Own(DndEvent.CombatEnded),
        )

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no place in the order is not looked at`() {
        // Given
        val outsider = aGoblin(ActorId("outsider"), effects = listOf(grappledBy(ActorId("ghost"))))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4)).withOutsider(outsider, Square(9, 9))
        val expected = NOTHING

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }
}
