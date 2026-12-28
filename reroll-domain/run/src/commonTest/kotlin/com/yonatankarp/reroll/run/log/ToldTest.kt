package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.CREAKING_PORCH
import com.yonatankarp.reroll.fixtures.adventure.DARK_CELLAR
import com.yonatankarp.reroll.fixtures.adventure.ECHOING_HALL
import com.yonatankarp.reroll.fixtures.adventure.EMPTY_HALL
import com.yonatankarp.reroll.fixtures.adventure.OUTSIDE
import com.yonatankarp.reroll.fixtures.adventure.echoingHall
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.adventure.quietHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.run.fixtures.beatFired
import com.yonatankarp.reroll.run.fixtures.checkResolved
import com.yonatankarp.reroll.run.fixtures.clockAdvanced
import com.yonatankarp.reroll.run.fixtures.clueRevealed
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.own
import com.yonatankarp.reroll.run.fixtures.resourceAdjusted
import com.yonatankarp.reroll.run.fixtures.sceneId
import com.yonatankarp.reroll.run.fixtures.secretRevealed
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.turnsOf
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What the player is told of the scenes entered and of what the rule system said: the echoing hall from e1, and the
// house from hallway.
class ToldTest {
    private val hall = Game(D6System, echoingHall)
    private val house = Game(D6System, hauntedHouse)
    private val quiet = Game(D6System, quietHouse)

    @Test
    fun `a run told from its start tells of the hall as it reads on the first visit`() {
        // Given
        val start = hall.turnsOf("e1").single()
        val expected = listOf(Telling.Scene(EMPTY_HALL))

        // When
        val actual = hall.told(null, start.events)

        // Then
        assertEquals(expected, actual)
    }

    // Waiting goes back into the hall, and the story cuts to it again: two visits, each told as it read then.
    @Test
    fun `waiting in the hall the first time tells of it echoing twice`() {
        // Given
        val turns = hall.turnsOf("e1", "0")
        val expected = listOf(Telling.Scene(ECHOING_HALL), Telling.Scene(ECHOING_HALL))

        // When
        val actual = hall.told(turns[0].state, turns[1].events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `waiting in the hall again tells of it echoing once`() {
        // Given
        val turns = hall.turnsOf("e1", "0", "0")
        val expected = listOf(Telling.Scene(ECHOING_HALL))

        // When
        val actual = hall.told(turns[1].state, turns[2].events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving the hall tells of the outside alone`() {
        // Given
        val turns = hall.turnsOf("e1", "1")
        val expected = listOf(Telling.Scene(OUTSIDE))

        // When
        val actual = hall.told(turns[0].state, turns[1].events)

        // Then
        assertEquals(expected, actual)
    }

    // From bot-3 the dread rises at the cellar door, and the story cuts to the footsteps above.
    @Test
    fun `trying the cellar door as the dread rises tells of the door and then of the footsteps`() {
        // Given
        val turns = house.turnsOf("bot-3", "0")
        val expected = listOf(
            Telling.Scene("The door is warm to the touch, and something knocks back."),
            Telling.Scene("Slow footsteps cross the floor above, though the house has no upstairs."),
        )

        // When
        val actual = house.told(turns[0].state, turns[1].events)

        // Then
        assertEquals(expected, actual)
    }

    // From bot-3 talking the caretaker round reveals the buried letter, whose clue in the hallway is found before the
    // story cuts to the cellar door.
    @Test
    fun `talking to the caretaker tells of the clue found and then of the door`() {
        // Given
        val turns = house.turnsOf("bot-3", "1")
        val expected = listOf(
            Telling.Clue("Fresh mortar dust on the caretaker's sleeves."),
            Telling.Scene("The door is warm to the touch, and something knocks back."),
        )

        // When
        val actual = house.told(turns[0].state, turns[1].events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what happened with no run before it cannot be told unless it starts one`() {
        // Given
        val turns = hall.turnsOf("e1", "0")
        val expected = "Events with no run before them start one"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { hall.told(null, turns[1].events) }.message

        // Then
        assertEquals(expected, actual)
    }

    // Each row is one thing happening in the hallway of the house, told on its own.
    @Test
    fun `of all that can happen only entering a scene finding a clue and what the rule system says are told`() {
        // Given
        val hallway = house.turnsOf("hallway").single().state
        val happenings = mapOf(
            "a scene entered" to story(StoryEvent.SceneEntered(sceneId("cellar-door"))),
            "a flag set" to story(flagSet("ghost-mournful")),
            "a clock advanced" to story(clockAdvanced("rising-dread", 1)),
            "an attitude adjusted" to story(attitudeAdjusted("caretaker", 0)),
            "a resource adjusted" to story(resourceAdjusted("lamp-oil", 1)),
            "a secret revealed" to story(secretRevealed("buried-letter")),
            "a clue revealed" to story(clueRevealed("buried-letter", "Fresh mortar dust on the caretaker's sleeves.")),
            "a beat fired" to story(beatFired("footsteps")),
            "a check resolved" to story(checkResolved("hit")),
            "the adventure ended" to story(adventureEnded(EndReason.Ending)),
            "a frame pushed" to Happened.OfRun(RunEvent.FramePushed(DIRECTOR)),
            "a frame popped" to Happened.OfRun(RunEvent.FramePopped),
            "the rule system's own event" to own("player", 1),
            "the rule system telling of a chance for the director" to
                Happened.OfSystem(Occurrence.Told(NarrativeEvent.GmOpportunity)),
        )
        val expected = mapOf(
            "a scene entered" to listOf(Telling.Scene("The door is warm to the touch, and something knocks back.")),
            "a flag set" to emptyList(),
            "a clock advanced" to emptyList(),
            "an attitude adjusted" to emptyList(),
            "a resource adjusted" to emptyList(),
            "a secret revealed" to emptyList(),
            "a clue revealed" to listOf(Telling.Clue("Fresh mortar dust on the caretaker's sleeves.")),
            "a beat fired" to emptyList(),
            "a check resolved" to emptyList(),
            "the adventure ended" to emptyList(),
            "a frame pushed" to emptyList(),
            "a frame popped" to emptyList(),
            "the rule system's own event" to listOf(Telling.Said(Occurrence.Own(luckChanged("player", 1)), hallway.system)),
            "the rule system telling of a chance for the director" to
                listOf(Telling.Said(Occurrence.Told(NarrativeEvent.GmOpportunity), hallway.system)),
        )

        // When
        val actual = happenings.mapValues { (_, happened) -> house.told(hallway, listOf(happened)) }

        // Then
        assertEquals(expected, actual)
    }

    // Luck gained in the hallway from bot-3 is said against the luck there was before it, and the cellar door entered
    // after it is told after it.
    @Test
    fun `what the rule system says is told with its state from before it and in the order it happened`() {
        // Given
        val hallway = house.turnsOf("bot-3").single().state
        val gained = Occurrence.Own(luckChanged("player", 1))
        val happenings = listOf(Happened.OfSystem(gained), story(StoryEvent.SceneEntered(sceneId("cellar-door"))))
        val expected = listOf(
            Telling.Said(gained, hallway.system),
            Telling.Scene("The door is warm to the touch, and something knocks back."),
        )

        // When
        val actual = house.told(hallway, happenings)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene entered while it reads as nothing is not told`() {
        // Given
        // Into the porch, waiting there, on into the cellar, waiting there, and out to the garden the story ends in.
        val turns = quiet.turnsOf("e1", "0", "1", "0", "1")
        val expected = listOf(Telling.Scene(CREAKING_PORCH), Telling.Scene(DARK_CELLAR))

        // When
        val actual = quiet.told(null, turns.flatMap { it.events })

        // Then
        assertEquals(expected, actual)
    }
}
