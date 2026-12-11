package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Command at a goblin: what it spends, the goblin's Wisdom save against DC 13, and the cleric asked which
// command a failed save leaves, before the fight is looked at and the action is done.

class CommandCastTest {
    @Test
    fun `a goblin failing its save leaves the cleric to pick its command`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = COMMAND_PAID + theGoblinSavingAgainstCommand(3, 2) to CHOOSING_THE_GOBLINS_COMMAND

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 3).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving leaves nothing to pick`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = COMMAND_PAID + theGoblinSavingAgainstCommand(15, 14) to null

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 15).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly saves`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = COMMAND_PAID + theGoblinSavingAgainstCommand(14, 13)

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 14).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the dc is commanded`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = CHOOSING_THE_GOBLINS_COMMAND

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 13).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric is asked the goblin's command, offered halt and grovel, before the fight is looked at`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = listOf(
            Next.Ask(THE_GOBLINS_COMMAND_ASKED), Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(ActorId.PLAYER)),
        )

        // When
        val actual = ARENA_RULES.runFrame(COMMAND_AT_THE_GOBLIN, fight, ScriptedDice(listOf(3))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the command answered is given to the goblin`() {
        // Given
        val expected = theGoblinGiven(GROVEL)

        // When
        val actual = CHOOSING_THE_GOBLINS_COMMAND.answered(Option.Id("Grovel"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose turn comes later this round is halted until it ends`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, halted(round = 1))))

        // When
        val actual = fight.played(theGoblinGiven(HALT)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose turn has passed this round is halted until its turn next round ends`() {
        // Given
        val fight = theClericFacingAGoblin(order = listOf(GOBLIN, ActorId.PLAYER, GOBLIN_2))
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, halted(round = 2))))

        // When
        val actual = fight.played(theGoblinGiven(HALT)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovelling goblin falls prone and then is halted`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = listOf(GROVELLING, halted()).map { Occurrence.Own(DndEvent.EffectAdded(GOBLIN, it)) }

        // When
        val actual = fight.played(theGoblinGiven(GROVEL)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion commanding a goblin picks halt, the first offered`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = Option.Id("Halt")

        // When
        val actual = ARENA_RULES.decidePolicy(THE_GOBLINS_COMMAND_ASKED, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered at each goblin in reach`() {
        // Given
        val fight = theClericFacingAGoblin()
        val expected = listOf(castingOption(COMMAND_KEY, GOBLIN), castingOption(COMMAND_KEY, GOBLIN_2))

        // When
        val actual = fight.castingOffered(COMMAND_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
