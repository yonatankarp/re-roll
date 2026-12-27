package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A milestone levels the player up: it awards the points its next level needs, so one number drives both ways of
// levelling.
class MilestoneTest {
    @Test
    fun `a milestone awards what the next level still needs`() {
        // Given
        val table = listOf(
            // points the level 1 fighter has, points awarded
            0 to 300,
            100 to 200,
            299 to 1,
        )
        val expected = table.map { (_, amount) -> listOf(Occurrence.Own(DndEvent.XpAwarded(amount))) }

        // When
        val actual = table.map { (xp, _) ->
            THE_RULES.applyEffect(DndEffect.LevelUp, aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = xp), noDice()).events
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a milestone awards at least a point when the points already reach the next level`() {
        // Given
        val table = listOf(300, 450)
        val expected = table.map {
            listOf(Occurrence.Own(DndEvent.XpAwarded(1))) to listOf(Next.Run(DndFrame.AdvanceParty))
        }

        // When
        val actual = table.map { xp ->
            val result = THE_RULES.applyEffect(DndEffect.LevelUp, aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = xp), noDice())
            result.events to result.next
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a milestone with points two levels ahead takes the party up twice`() {
        // Given
        val ahead = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = 1_000)
        val expected = List(2) { Next.Run(DndFrame.AdvanceParty) }

        // When
        val actual = THE_RULES.applyEffect(DndEffect.LevelUp, ahead, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a milestone at level 19 awards the points level 20 needs`() {
        // Given
        val nineteen = aPartyOf(thePlayerPlaying(fighterPregenWith(CHAMPION, fighterLevels = 19).built()), xp = 305_000)
        val expected = listOf(Occurrence.Own(DndEvent.XpAwarded(50_000))) to listOf(Next.Run(DndFrame.AdvanceParty))

        // When
        val result = THE_RULES.applyEffect(DndEffect.LevelUp, nineteen, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a milestone at level 20 does nothing`() {
        // Given
        val twenty = aPartyOf(thePlayerPlaying(fighterPregenWith(CHAMPION, fighterLevels = 20).built()), xp = 355_000)
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = THE_RULES.applyEffect(DndEffect.LevelUp, twenty, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }
}
