package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The dead change no gear: a dead hero's Equipment still shows each item's state, the attunement death ended among
// them, and offers no answer on any row; a dying hero's is offered what it was before it fell.

private val RING = ContentId.parse("srd52:item/ring-of-protection")!!
private val POTION = ContentId.parse("srd52:item/potion-of-healing")!!

/** The hero carrying the Ring of Protection, attuned to it, and a potion of healing. */
private val ATTUNED: DndState = HOLLIS_CHOSEN
    .apply(DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, listOf(RING, POTION), emptyList()))
    .let { it.apply(DndEvent.GearChanged(ActorId.PLAYER, it.player.inventory.stowed, listOf(RING))) }

/** The rows of the player's sheet's Equipment in [state]: label, value and answer. */
private fun equipmentOf(state: DndState): List<Triple<String, String, Sheet.Answer?>> =
    THE_VIEW.party(state).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Equipment" }.rows
        .map { Triple(it.label, it.value, it.answer) }

class DeadHeroGearTest {
    @Test
    fun `a dead hero's sheet offers no gear answer on any row, and shows its ring no longer attuned`() {
        // Given
        val alive = equipmentOf(ATTUNED)
        val expected = alive.map { (label, value, _) ->
            Triple(label, mapOf("Attunement" to "0 of 3", "Ring of Protection" to "Not attuned")[label] ?: value, null)
        }

        // When
        val actual = equipmentOf(ATTUNED.apply(DndEvent.ExhaustedToDeath(ActorId.PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying hero's sheet still offers the answers it did standing`() {
        // Given: the potion's small print says whether drinking would heal, so only what is offered is compared
        val expected = equipmentOf(ATTUNED).map { it.third?.option }
        check(expected.filterNotNull().size >= 3) { "The standing hero is offered its gear: $expected" }

        // When
        val actual = equipmentOf(ATTUNED.apply(DndEvent.HitPointsLowered(ActorId.PLAYER, 0))).map { it.third?.option }

        // Then
        assertEquals(expected, actual)
    }
}
