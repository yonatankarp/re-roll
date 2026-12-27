package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A fighter, who casts no spell, handed what only a damaged save could hold: a spell of its own to pick targets for, aim,
// cast, move the mark of or weigh. Each is the rules' refusal, which the run turns into a damaged save's refused answer,
// never a plain fault. The fighter on 5,5, a goblin on 5,1.

private val FIRST = Spell.Level.of(1)

private val LOOKS = TurnChoice.Use.Looks.HitPoints(0)

private val MOVING_THE_MARK = TurnChoice.MoveMark(HUNTERS_MARK.id, GOBLIN, LOOKS)

private fun theFighterFacingAGoblin(): DndState =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 1)).atTurnOf(ActorId.PLAYER)

private fun theFighter() = theFighterFacingAGoblin().actors.getValue(ActorId.PLAYER)

private fun theJudge() = Judge(theFighterFacingAGoblin(), theFighter(), ARENA_RULEBOOK)

/** The words the rules refuse [played] in. */
private fun refused(played: () -> Unit): String? = assertFailsWith<Refusal> { played() }.message

class UnknownSpellRefusedTest {
    @Test
    fun `targets to pick for a spell the fighter doesn't know are refused`() {
        // When
        val actual = refused { theFighterFacingAGoblin().played(DndFrame.ChooseTargets(ActorId.PLAYER, MAGIC_MISSILE.id, FIRST, emptyList())) }

        // Then
        assertEquals("player knows no spell ${MAGIC_MISSILE.id}", actual)
    }

    @Test
    fun `an area to aim for a spell the fighter doesn't know is refused`() {
        // When
        val actual = refused { theFighterFacingAGoblin().played(DndFrame.AimingArea(ActorId.PLAYER, THUNDERWAVE.id, FIRST)) }

        // Then
        assertEquals("player knows no spell ${THUNDERWAVE.id}", actual)
    }

    @Test
    fun `a spell the fighter doesn't know cast at a goblin is refused for what it costs`() {
        // When
        val actual = refused { theFighterFacingAGoblin().played(DndFrame.CastAt(ActorId.PLAYER, MAGIC_MISSILE.id, FIRST, listOf(GOBLIN))) }

        // Then
        assertEquals("player knows no spell ${MAGIC_MISSILE.id}", actual)
    }

    @Test
    fun `a mark the fighter doesn't know moved to a goblin is refused`() {
        // When
        val actual = refused { theFighterFacingAGoblin().played(DndFrame.TakeAction(ActorId.PLAYER, MOVING_THE_MARK)) }

        // Then
        assertEquals("player knows no spell ${HUNTERS_MARK.id}", actual)
    }

    @Test
    fun `casting a spell the fighter doesn't know is refused its worth`() {
        // Given
        val casting = TurnChoice.Cast(MAGIC_MISSILE.id, TurnChoice.Cast.Aim.At(GOBLIN, LOOKS), FIRST)

        // When
        val actual = refused { theJudge().castWorth(theFighter(), casting) }

        // Then
        assertEquals("player knows no spell ${MAGIC_MISSILE.id}", actual)
    }

    @Test
    fun `moving a mark the fighter doesn't know is refused its worth`() {
        // When
        val actual = refused { theJudge().moveWorth(theFighter(), MOVING_THE_MARK) }

        // Then
        assertEquals("player knows no spell ${HUNTERS_MARK.id}", actual)
    }
}
