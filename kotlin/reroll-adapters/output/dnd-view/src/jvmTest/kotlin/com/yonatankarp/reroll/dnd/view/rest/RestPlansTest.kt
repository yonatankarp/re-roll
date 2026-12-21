package com.yonatankarp.reroll.dnd.view.rest

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import com.yonatankarp.reroll.dnd.rest.Rest as DndRest

// The rests at the camp in full: Hollis Brand, the fighter pregen, hurt or whole, and Corin Vale, the wizard pregen,
// with the spell slots a Long Rest gives back.

private val SHORT = Option.Id("rest:short")
private val LONG = Option.Id("rest:long")

class RestPlansTest {
    @Test
    fun `a short rest takes an hour and shows the hit points and hit dice each rests with`() {
        // Given
        val expected = Rest("Short rest", "1 hour", Icon.ShortRest, listOf("Hollis Brand, 5 of 12 HP and 1 of 1 Hit Dice (d10)"))

        // When
        val actual = THE_VIEW.rest(SHORT, HOLLIS_CHOSEN.withHollis(hp = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest takes eight hours and shows the hit points, hit dice and spell slots each comes back to`() {
        // Given
        val expected = Rest("Long rest", "8 hours", Icon.LongRest, listOf("Corin Vale, back to 8 HP, 1 of 1 Hit Dice (d6) and 2 of 2 spell slots"))

        // When
        val actual = THE_VIEW.rest(LONG, aRunAs(SRD_WIZARD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest shows the hit dice a member spent coming back`() {
        // Given
        val spent = HOLLIS_CHOSEN.withHollis(hp = 5).apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1))
        val expected = listOf("Hollis Brand, 5 of 12 HP and 0 of 1 Hit Dice (d10)", "Hollis Brand, back to 12 HP and 1 of 1 Hit Dice (d10)")

        // When
        val actual = listOf(SHORT, LONG).flatMap { THE_VIEW.rest(it, spent)?.preview.orEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member of two fighter levels names its hit die once`() {
        // Given
        val state = HOLLIS_CHOSEN.withHollis(hp = 20, build = fighterPregen(2).built())
        val expected = listOf("Hollis Brand, 20 of 20 HP and 2 of 2 Hit Dice (d10)")

        // When
        val actual = THE_VIEW.rest(SHORT, state)?.preview

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest within a day of the last says how long the party waits first`() {
        // Given
        val rested = HOLLIS_CHOSEN.apply(DndEvent.RestFinished(DndRest.Long, DndRest.Long.hours))
        val expected = Rest("Long rest", "wait 16 hours, then 8", Icon.LongRest, listOf("Hollis Brand, back to 12 HP and 1 of 1 Hit Dice (d10)"))

        // When
        val actual = THE_VIEW.rest(LONG, rested)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member of the party who is dead rests with nothing to show`() {
        // Given
        val expected = Rest("Short rest", "1 hour", Icon.ShortRest, emptyList())

        // When
        val actual = THE_VIEW.rest(SHORT, HOLLIS_CHOSEN.withHollis(hp = 0, failures = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no rest is shown in full in a fight, nor for an option that is not a rest`() {
        // Given
        val expected = listOf<Rest?>(null, null)

        // When
        val actual = listOf(THE_VIEW.rest(SHORT, THE_ROADSIDE), THE_VIEW.rest(Option.Id("0"), HOLLIS_CHOSEN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player rests first, ahead of a companion the party lists before it`() {
        // Given
        val state = DndState(listOf(fighter(ALLY), aRunAs(SRD_WIZARD).player))
        val expected = listOf("Corin Vale, 8 of 8 HP and 1 of 1 Hit Dice (d6)", "Hollis Brand, 12 of 12 HP and 1 of 1 Hit Dice (d10)")

        // When
        val actual = THE_VIEW.rest(SHORT, state)?.preview

        // Then
        assertEquals(expected, actual)
    }
}
