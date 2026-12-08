package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.Skirmish
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.anArenaFight
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.effects
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.sceneId
import com.yonatankarp.reroll.run.fixtures.setFlag
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.startEncounter
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The arena under a skirmish that routs the party as the fight starts: it tells of the party's defeat, unless the
// adventure has planned for a defeat in the fight, when it ends the encounter in one.
class PartyDefeatedTest {
    private val routed = anArenaFight(Skirmish(routs = true))

    @Test
    fun `a party defeated as the fight starts ends the adventure in defeat once what comes next is put off`() {
        // Given
        val start = routed.started("s")
        val expected = listOf(
            pushed(resolveChoice("start", "0")),
            popped,
            pushed(toDo(startEncounter("fight"), goto("end"))),
            popped,
            system(Occurrence.Told(NarrativeEvent.PartyDefeated)),
            pushed(afterEncounter("fight", goto("end"))),
            story(adventureEnded(EndReason.Defeat)),
        )

        // When
        val actual = routed.answered(start, "0").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated stops the run with the rest of the choice still stacked`() {
        // Given
        val start = routed.started("s")
        val expected = listOf(afterEncounter("fight", goto("end")))

        // When
        val actual = routed.answered(start, "0").state.stack

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated leaves the run waiting on nothing`() {
        // Given
        val start = routed.started("s")
        val expected = "none"

        // When
        val actual = routed.answered(start, "0").pending.shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party defeated leaves the story in the scene the fight began in`() {
        // Given
        val start = routed.started("s")
        val expected = sceneId("start")

        // When
        val actual = routed.answered(start, "0").state.story.scene

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter lost without the party defeated goes on into what the adventure planned for the loss`() {
        // Given
        val planned = anArenaFight(Skirmish(routs = true), effects(setFlag("routed"), goto("end")))
        val start = planned.started("s")
        val expected = listOf(
            pushed(resolveChoice("start", "0")),
            popped,
            pushed(toDo(startEncounter("fight"), goto("end"))),
            popped,
            system(Occurrence.Told(ended("fight", Encounter.Outcome.Defeat))),
            pushed(afterEncounter("fight", goto("end"))),
            popped,
            pushed(toDo(setFlag("routed"), goto("end"))),
            popped,
            story(flagSet("routed")),
            pushed(toDo(goto("end"))),
            popped,
            pushed(enterScene("end")),
            popped,
            story(entered("end")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = planned.answered(start, "0").events

        // Then
        assertEquals(expected, actual)
    }
}
