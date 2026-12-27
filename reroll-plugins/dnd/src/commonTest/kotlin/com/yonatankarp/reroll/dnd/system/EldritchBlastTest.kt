package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Eldritch Blast: a ranged spell attack of 1d10 Force out to 120 feet, offered at each foe in range, with Disadvantage
// at a foe beside the caster, and a beam more, each its own attack roll at the same foe, at levels 5, 11 and 17. The
// warlock on 5,5, goblin warriors on 5,0 (25 feet off) and beside it, its turn first.

private val AT_THE_GOBLIN = TurnChoice.Use(CAST_ELDRITCH_BLAST, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

class EldritchBlastTest {
    @Test
    fun `it is offered at the goblin 25 feet off and at the one beside the warlock`() {
        // Given
        val fight = theCompanionAmong(aWarlock(), aGoblin() to Square(5, 0), aGoblin(GOBLIN_2) to Square(6, 5))
        val expected = listOf(Option.Id("${CAST_ELDRITCH_BLAST.key}|goblin"), Option.Id("${CAST_ELDRITCH_BLAST.key}|goblin-2"))

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(fight)).options.map { it.id }.filter { it.value.startsWith(CAST_ELDRITCH_BLAST.key) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its hit deals its d10 of force`() {
        // Given
        val fight = anArena(aWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Force)))

        // When
        val hit = DndFrame.ApplyHit(ALLY, CAST_ELDRITCH_BLAST, GOBLIN, critical = false, edge = Edge.None, slot = null)
        val actual = ARENA_RULES.runFrame(hit, fight, ScriptedDice(listOf(7))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin beside the warlock it has disadvantage, and keeps the lower d20`() {
        // Given
        val fight = anArena(aWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 4))
        val expected = listOf(15, 3)

        // When
        val actual = attacked(fight, ALLY, CAST_ELDRITCH_BLAST, GOBLIN, 15, 3, 7).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `below level 5 it makes one attack roll`() {
        // Given
        val fight = anArena(aWarlock(aWarlockBuild(level = 4)) to Square(5, 5), aGoblin() to Square(5, 0))
        val expected = listOf(DndFrame.AttackRoll(ALLY, CAST_ELDRITCH_BLAST, GOBLIN))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TakeAction(ALLY, AT_THE_GOBLIN), fight, noDice()).next
            .map { next ->
                when (next) {
                    is Next.Run -> next.frame
                    is Next.Ask -> null
                }
            }.filterIsInstance<DndFrame.AttackRoll>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 its two beams each make an attack roll at the goblin`() {
        // Given
        val fight = anArena(aWarlock(aWarlockBuild(level = 5)) to Square(5, 5), aGoblin() to Square(5, 0))
        val expected = List(2) { DndFrame.AttackRoll(ALLY, CAST_ELDRITCH_BLAST, GOBLIN) }

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TakeAction(ALLY, AT_THE_GOBLIN), fight, noDice()).next
            .map { next ->
                when (next) {
                    is Next.Run -> next.frame
                    is Next.Ask -> null
                }
            }.filterIsInstance<DndFrame.AttackRoll>()

        // Then
        assertEquals(expected, actual)
    }
}
