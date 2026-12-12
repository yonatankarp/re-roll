package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.adjustAttitude
import com.yonatankarp.reroll.run.fixtures.advance
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.run.fixtures.beatFired
import com.yonatankarp.reroll.run.fixtures.checkResolved
import com.yonatankarp.reroll.run.fixtures.clockAdvanced
import com.yonatankarp.reroll.run.fixtures.clueRevealed
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.reveal
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.secretRevealed
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The house on Mere Lane under the d6 system, each turn after the answer given to the one before.
class SettleHauntedHouseTest {
    private val game = Game(D6System, hauntedHouse)

    // After the opening's own event, the ghost's mood is set, then the hallway is entered, where no beat waits.
    @Test
    fun `a settled opening sets the ghosts mood before the party enters the hallway`() {
        // Given
        val expected = listOf(
            popped,
            story(flagSet("ghost-furious")),
            popped,
            story(entered("hallway")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.started("hallway").events.drop(1)

        // Then
        assertEquals(expected, actual)
    }

    // The dread has risen and the player has a luck, so the director rolls for the footsteps' beat at the door.
    @Test
    fun `rising dread with luck to spare cuts the story to the footsteps above`() {
        // Given
        val hallway = game.started("hallway")
        val expected = listOf(
            pushed(resolveChoice("hallway", "0")),
            popped,
            pushed(toDo(advance("rising-dread", 1), goto("cellar-door"))),
            popped,
            story(clockAdvanced("rising-dread", 1)),
            pushed(toDo(goto("cellar-door"))),
            popped,
            pushed(enterScene("cellar-door")),
            popped,
            story(entered("cellar-door")),
            pushed(DIRECTOR),
            popped,
            rolled(RngState(1038684743, 1333790509, 119831898, 28093767), 1 to 0),
            story(beatFired("footsteps")),
            pushed(enterScene("footsteps-above")),
            popped,
            story(entered("footsteps-above")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(hallway, "0").events

        // Then
        assertEquals(expected, actual)
    }

    // The player set out with no luck, so the rule system says the footsteps' beat cannot fire and nothing is rolled.
    @Test
    fun `rising dread with no luck to spare cuts to nothing`() {
        // Given
        val hallway = game.started("dread")
        val expected = listOf(
            pushed(resolveChoice("hallway", "0")),
            popped,
            pushed(toDo(advance("rising-dread", 1), goto("cellar-door"))),
            popped,
            story(clockAdvanced("rising-dread", 1)),
            pushed(toDo(goto("cellar-door"))),
            popped,
            pushed(enterScene("cellar-door")),
            popped,
            story(entered("cellar-door")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(hallway, "0").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `talking the caretaker round reveals her letter on the way to the cellar door`() {
        // Given
        val hallway = game.started("letter")
        val expected = listOf(
            pushed(resolveChoice("hallway", "1")),
            popped,
            pushed(toDo(adjustAttitude("caretaker", 1), reveal("buried-letter"), goto("cellar-door"))),
            popped,
            story(attitudeAdjusted("caretaker", 0)),
            pushed(toDo(reveal("buried-letter"), goto("cellar-door"))),
            popped,
            story(secretRevealed("buried-letter")),
            story(clueRevealed("buried-letter", "Fresh mortar dust on the caretaker's sleeves.")),
            pushed(toDo(goto("cellar-door"))),
            popped,
            pushed(enterScene("cellar-door")),
            popped,
            story(entered("cellar-door")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(hallway, "1").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lock forced cleanly gets the party out onto the lane`() {
        // Given
        val door = game.answering(game.started("ash"), "0", "0").last()
        val expected = listOf(
            pushed(resolveChoice("cellar-door", "0")),
            popped,
            rolled(RngState(-911459252, -2122913704, -821932614, -1022915631), 6 to 5),
            story(checkResolved("hit")),
            pushed(toDo(goto("escape"))),
            popped,
            pushed(enterScene("escape")),
            popped,
            story(entered("escape")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answered(door, "0").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lock forced at a cost raises the dread on the way out`() {
        // Given
        val door = game.answering(game.started("hallway"), "0", "0").last()
        val expected = listOf(
            pushed(resolveChoice("cellar-door", "0")),
            popped,
            rolled(RngState(1336395566, 1078487082, 978758474, 28093768), 6 to 3),
            story(checkResolved("mixed")),
            pushed(toDo(advance("rising-dread", 1), goto("escape"))),
            popped,
            story(clockAdvanced("rising-dread", 2)),
            pushed(toDo(goto("escape"))),
            popped,
            pushed(enterScene("escape")),
            popped,
            story(entered("escape")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answered(door, "0").events

        // Then
        assertEquals(expected, actual)
    }

    // The miss gives the game master an opening: the director waits under the sealing doors and finds no beat there.
    @Test
    fun `a lock that will not give seals the doors`() {
        // Given
        val door = game.answered(game.started("dread"), "0")
        val expected = listOf(
            pushed(resolveChoice("cellar-door", "0")),
            popped,
            rolled(RngState(-395964026, 734176613, -550911219, -1826273792), 6 to 0),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            story(checkResolved("miss")),
            pushed(DIRECTOR),
            pushed(toDo(goto("doors-seal"))),
            popped,
            pushed(enterScene("doors-seal")),
            popped,
            story(entered("doors-seal")),
            pushed(DIRECTOR),
            popped,
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answered(door, "0").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each turn in the house stops on the decision that comes next`() {
        // Given
        val hallway = game.started("hallway")
        val expected = listOf(
            "scene scene:hallway options 0,1",
            "scene scene:footsteps-above options 0",
            "scene scene:cellar-door options 0",
            "none",
        )

        // When
        val actual = (listOf(hallway) + game.answering(hallway, "0", "0", "0")).map { it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }
}
