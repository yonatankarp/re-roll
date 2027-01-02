package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.character.granted
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero with Use Magic Device's Attunement counts its attunements of four, and is told it is full only at four.
private val RING = ContentId.parse("srd52:item/ring-of-protection")!!
private val THREE = listOf("srd52:item/potion-of-healing", "srd52:item/rope", "srd52:item/thieves-tools").map { ContentId.parse(it)!! }
private val FOUR = THREE + ContentId.parse("srd52:item/dagger")!!

/** The hero carrying the Ring of Protection, attuned to [items], attuning to four items at once. */
private fun aHeroOfFourSlotsAttunedTo(items: List<ContentId>): DndState {
    val hero = HOLLIS_CHOSEN.player
    return HOLLIS_CHOSEN
        .apply(DndEvent.CharacterChosen(ActorId.PLAYER, checkNotNull(hero.build).granted(Passive.AttunementSlots(4)), hero.inventory.items, hero.hp))
        .apply(DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, listOf(RING), emptyList()))
        .apply(DndEvent.GearChanged(ActorId.PLAYER, hero.inventory.stowed, items))
}

/** The rows of the hero's sheet's Equipment named [label], by their value and answer. */
private fun DndState.rows(label: String): List<Pair<String, Sheet.Answer?>> =
    THE_VIEW.party(this).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Equipment" }.rows
        .filter { it.label == label }.map { it.value to it.answer }

class AttunementSlotsRowsTest {
    @Test
    fun `attuned to three of four the row counts four and the ring is offered to attune`() {
        // Given
        val expected = listOf(
            "3 of 4" to null,
            "Not attuned" to Sheet.Answer(Option.Id("attune:$RING"), "Attune", "Attune where the party can rest"),
        )

        // When
        val state = aHeroOfFourSlotsAttunedTo(THREE)
        val actual = state.rows("Attunement") + state.rows("Ring of Protection")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attuned to four of four the ring is told the hero is already attuned to four`() {
        // Given
        val expected = listOf("Not attuned" to Sheet.Answer(Option.Id("attune:$RING"), "Attune", "Already attuned to 4 items"))

        // When
        val actual = aHeroOfFourSlotsAttunedTo(FOUR).rows("Ring of Protection")

        // Then
        assertEquals(expected, actual)
    }
}
