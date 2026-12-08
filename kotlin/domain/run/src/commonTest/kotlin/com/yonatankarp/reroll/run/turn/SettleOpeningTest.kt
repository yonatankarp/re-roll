package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.ALERT
import com.yonatankarp.reroll.run.fixtures.COME_TO_THE_GATE
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.SALT
import com.yonatankarp.reroll.run.fixtures.STORM
import com.yonatankarp.reroll.run.fixtures.adjust
import com.yonatankarp.reroll.run.fixtures.beatFired
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resourceAdjusted
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.theCargo
import com.yonatankarp.reroll.run.fixtures.theGuard
import com.yonatankarp.reroll.run.fixtures.theWeather
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// The caravan with its cargo listed first and the riders: from `oasis` the cargo comes out salt, the weather a storm
// and the guard alert, so the guard's frame runs first, then the storm's, whose goto takes the caravan to the inn,
// where the riders' beat fires, and only then the salt's and coming to the gate.
private fun theCaravanWithTheRiders() = caravan(variants = listOf(theCargo(), theWeather(), theGuard()), riders = true)

class SettleOpeningTest {
    @Test
    fun `a settled opening starts with the run as it was opened`() {
        // Given
        val caravan = theCaravanWithTheRiders()
        val expected = Happened.OfRun(
            RunEvent.RunStarted(
                GameState(
                    RngState(592818419, 1302360290, 1878766062, -776551963),
                    listOf(COME_TO_THE_GATE, toDo(SALT), toDo(STORM), toDo(ALERT)),
                    caravan.begin(),
                    luck("player" to 2, "companion-1" to 2, "companion-2" to 0, "companion-3" to 0),
                ),
            ),
        )

        // When
        val actual = Game(D6System, caravan).started("oasis").events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the variants run last listed first and a beat fires where one of them leads before the next runs`() {
        // Given
        val game = Game(D6System, theCaravanWithTheRiders())
        val expected = listOf(
            popped,
            story(flagSet("alert")),
            popped,
            story(flagSet("storm")),
            pushed(toDo(goto("inn"))),
            popped,
            pushed(enterScene("inn")),
            popped,
            story(entered("inn")),
            pushed(DIRECTOR),
            popped,
            rolled(RngState(1300668634, -270974626, -2139430096, -776551962), 1 to 0),
            story(beatFired("riders")),
            pushed(enterScene("ambush")),
            popped,
            story(entered("ambush")),
            pushed(DIRECTOR),
            popped,
            popped,
            story(flagSet("salt")),
            pushed(toDo(adjust("water", -5))),
            popped,
            story(resourceAdjusted("water", 0)),
            popped,
            story(entered("gate")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.started("oasis").events.drop(1)

        // Then
        assertEquals(expected, actual)
    }

    // From `gate` the weather brings rain, the guard sleeps and the cargo is salt: the water drops to none and comes
    // back to one before the caravan comes to the gate, where no beat waits.
    @Test
    fun `an opening with no beat to fire does what each variant rolled and comes to the start scene`() {
        // Given
        val game = Game(D6System, caravan())
        val expected = listOf(
            popped,
            story(flagSet("salt")),
            pushed(toDo(adjust("water", -5))),
            popped,
            story(resourceAdjusted("water", 0)),
            popped,
            story(flagSet("asleep")),
            popped,
            story(flagSet("rain")),
            pushed(toDo(adjust("water", 1))),
            popped,
            story(resourceAdjusted("water", 1)),
            popped,
            story(entered("gate")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.started("gate").events.drop(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a settled opening stops on what the start scene offers`() {
        // Given
        val game = Game(D6System, theCaravanWithTheRiders())
        val expected = "scene scene:gate options 0,1"

        // When
        val actual = game.started("oasis").pending.shown()

        // Then
        assertEquals(expected, actual)
    }
}
