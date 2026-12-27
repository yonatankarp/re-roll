package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player whose attack misses while it has Heroic Inspiration is asked whether to spend it on a reroll. The fighter
// (longsword +5) on 5,5 at a goblin warrior (Armor Class 15) beside it on 5,4.

private val PLAYER = ActorId.PLAYER

private fun anInspiredFighter(): Actor = thePlayer(SRD_FIGHTER).copy(heroicInspiration = true)

private fun DndState.swingAt(target: ActorId, vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, target), this, ScriptedDice(faces.toList()))

private fun SystemResult<DndEvent, DndFrame, DndResume>.asked() = when (val next = next.single()) {
    is Next.Ask -> next.decision
    is Next.Run -> error("Ran ${next.frame}")
}

/** What a frame gave, as a test compares it: its events and what comes next. */
private fun SystemResult<DndEvent, DndFrame, DndResume>.shown() = events to next

private fun nothingNext(vararg events: Occurrence<DndEvent>) = events.toList() to emptyList<Next<DndFrame, DndResume>>()

private val REROLL = Option(Option.Id("reroll"), "Reroll with Heroic Inspiration")
private val KEEP = Option(Option.Id("decline"), "Keep the miss")

class InspirationRerollTest {
    @Test
    fun `an inspired player who misses is asked whether to reroll, after the miss is reported`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(reported(PLAYER, LONGSWORD, 2, 7, GOBLIN, 15, A_MISS)) to
            Question(
                "dnd5.5e:inspiration:player", PLAYER, "player misses. Spend Heroic Inspiration to reroll?",
                listOf(REROLL, KEEP),
            )

        // When
        val result = fight.swingAt(GOBLIN, 2)
        val actual = result.events to result.asked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rerolling spends the inspiration and rolls the attack again`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val asked = fight.swingAt(GOBLIN, 2).asked()
        val expected = listOf(Occurrence.Own(DndEvent.InspirationSpent(PLAYER)), reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS)) to
            listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val result = ARENA_RULES.runFrame(asked.answered(REROLL.id), fight, ScriptedDice(listOf(3)))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the inspiration spent, a second miss asks nothing more and is followed by the longsword's mastery`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
            .after(listOf(Occurrence.Own(DndEvent.InspirationSpent(PLAYER))))
        val expected = listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS)) to
            listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val actual = fight.swingAt(GOBLIN, 3).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping the miss keeps the inspiration and goes on to the longsword's mastery on a miss`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val asked = fight.swingAt(GOBLIN, 2).asked()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val actual = ARENA_RULES.runFrame(asked.answered(KEEP.id), fight, noDice()).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll is at the creature the attack went to`() {
        // Given: the goblin aimed at is down, so the attack went to the other
        val fight = anArena(
            anInspiredFighter() to Square(5, 5), aGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4),
        )
        val expected = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN_2)

        // When
        val actual = fight.swingAt(GOBLIN, 2).asked().answered(REROLL.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll of an opportunity attack is still the opportunity attack, provoked from the same square`() {
        // Given: the goblin's turn, the fighter's Opportunity Attack at it as it sets out from 5,4
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4)).onTurnOf(GOBLIN)
        val missed = ARENA_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), fight, ScriptedDice(listOf(2)),
        )
        val expected = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4))

        // When
        val actual = missed.asked().answered(REROLL.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired player who hits is asked nothing, and the hit is dealt`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT)) to
            listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None)))

        // When
        val actual = fight.swingAt(GOBLIN, 12).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired creature other than the player is asked nothing when it misses`() {
        // Given
        val fight = anArena(
            anAlly().copy(heroicInspiration = true) to Square(5, 5), aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(25, 25),
        )
        val expected = nothingNext(reported(ALLY, UNARMED_STRIKE, 2, 7, GOBLIN, 15, A_MISS))

        // When
        val actual =
            ARENA_RULES.runFrame(DndFrame.AttackRoll(ALLY, UNARMED_STRIKE, GOBLIN), fight, ScriptedDice(listOf(2))).shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy rerolls`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val asked = fight.swingAt(GOBLIN, 2).asked()
        val expected = REROLL.id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll itself refuses an answer that is neither`() {
        // Given
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin() to Square(5, 4))
        val asked = fight.swingAt(GOBLIN, 2).asked()
        val expected = "Not an answer to a reroll: pass"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { asked.resume.answered(Option.Id("pass")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reroll whose goblin is down by then, with no foe in reach, is lost and spends no heroic inspiration`() {
        // Given: the goblin rerolled at down, none other standing
        val fight = anArena(anInspiredFighter() to Square(5, 5), aGoblin(hp = 0) to Square(5, 4))
        val expected = listOf(Occurrence.Own(DndEvent.AttackLost(PLAYER, LONGSWORD, GOBLIN, DndEvent.AttackLost.Why.Down)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(15))).events

        // Then
        assertEquals(expected, actual)
    }
}
