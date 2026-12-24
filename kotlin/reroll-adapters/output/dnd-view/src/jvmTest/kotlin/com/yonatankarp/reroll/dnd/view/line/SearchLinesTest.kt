package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the player is told of a Search that saw none of the foes that hid: their own, or a companion's, here the rogue
// pregen's hero, Nell Tanner.

private val SEARCHED_BLIND = DndEvent.SearchedBlind(ActorId.PLAYER)
private val NELL = ActorId("companion-1")
private val NELL_SEARCHED_BLIND = DndEvent.SearchedBlind(NELL)

/** The player with a companion, [NELL], playing the rogue pregen. */
private val WITH_NELL: DndState = run {
    val rogue = aRunAs(SRD_ROGUE).player
    DndState(
        listOf(
            THE_ROADSIDE.player,
            Actor(
                NELL, Actor.Side.Party, rogue.hp, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), rogue.budget,
                emptyList(), Actor.Spent.Nothing, rogue.inventory, rogue.build, false, null,
            ),
        ),
    )
}

class SearchLinesTest {
    @Test
    fun `a search that sees no one is told`() {
        // Given
        val expected = "You search, but can see nothing."

        // When
        val actual = told(SEARCHED_BLIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a search that sees no one plays no cue`() {
        // When
        val actual = THE_VIEW.cue(Occurrence.Own(SEARCHED_BLIND), THE_ROADSIDE)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a companion's search that sees no one is told by its name`() {
        // Given
        val expected = "Nell Tanner searches, but can see nothing."

        // When
        val actual = told(NELL_SEARCHED_BLIND, WITH_NELL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's search that sees no one plays no cue`() {
        // When
        val actual = THE_VIEW.cue(Occurrence.Own(NELL_SEARCHED_BLIND), WITH_NELL)

        // Then
        assertNull(actual)
    }
}
