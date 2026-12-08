package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.run.fixtures.ALERT
import com.yonatankarp.reroll.run.fixtures.ASLEEP
import com.yonatankarp.reroll.run.fixtures.CLEAR
import com.yonatankarp.reroll.run.fixtures.COME_TO_THE_GATE
import com.yonatankarp.reroll.run.fixtures.RAIN
import com.yonatankarp.reroll.run.fixtures.SALT
import com.yonatankarp.reroll.run.fixtures.SILK
import com.yonatankarp.reroll.run.fixtures.STORM
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.fixtures.theCargo
import com.yonatankarp.reroll.run.fixtures.theGuard
import com.yonatankarp.reroll.run.fixtures.theNightWatch
import com.yonatankarp.reroll.run.fixtures.theWeather
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningStackTest {
    // The caravan lists the weather, the guard and the cargo, and each is rolled for in that order. The stack is
    // listed from the bottom: coming to the gate waits under the weather's frame, which waits under the guard's,
    // which waits under the cargo's, so the cargo's runs first, then the guard's, then the weather's, and the gate is
    // come to last. Each variant's frame is its own, so all one does is done before the next one's runs.
    @Test
    fun `a run waits on what each variant rolled with the last listed on top and coming to the start scene below`() {
        // Given
        val game = Game(D6System, caravan())
        val expected = mapOf(
            "gate" to listOf(COME_TO_THE_GATE, toDo(RAIN), toDo(ASLEEP), toDo(SALT)),
            "oasis" to listOf(COME_TO_THE_GATE, toDo(RAIN), toDo(ALERT), toDo(SILK)),
            "dune" to listOf(COME_TO_THE_GATE, toDo(CLEAR), toDo(ASLEEP), toDo(SALT)),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.stack }

        // Then
        assertEquals(expected, actual)
    }

    // The caravan with its cargo listed first: the cargo is rolled for first and waits at the bottom of the three.
    @Test
    fun `variants listed in another order are rolled for and waited on in that order`() {
        // Given
        val game = Game(D6System, caravan(variants = listOf(theCargo(), theWeather(), theGuard())))
        val expected = mapOf(
            "oasis" to listOf(COME_TO_THE_GATE, toDo(SALT), toDo(STORM), toDo(ALERT)),
            "wind" to listOf(COME_TO_THE_GATE, toDo(SILK), toDo(RAIN), toDo(ALERT)),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.stack }

        // Then
        assertEquals(expected, actual)
    }

    // The guard and the night watch both sleep: what each rolled waits on the stack, though they do the same.
    @Test
    fun `two variants that roll the same both wait on what they rolled`() {
        // Given
        val game = Game(D6System, caravan(variants = listOf(theGuard(), theNightWatch())))
        val expected = listOf(COME_TO_THE_GATE, toDo(ASLEEP), toDo(ASLEEP))

        // When
        val actual = game.opening(Seed("wind"), emptyMap()).state.stack

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure with one variant waits on what it rolled and then on coming to the start scene`() {
        // Given
        val game = Game(D6System, caravan(variants = listOf(theWeather())))
        val expected = listOf(COME_TO_THE_GATE, toDo(RAIN))

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state.stack

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure whose world never differs only waits to come to the start scene`() {
        // Given
        val game = Game(D6System, caravan(variants = emptyList()))
        val expected = listOf(COME_TO_THE_GATE)

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state.stack

        // Then
        assertEquals(expected, actual)
    }
}
