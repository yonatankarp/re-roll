package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A Potion of Healing in the party's packs, on each sheet's Equipment: the hero's offers a drink, saying when one heals
// nothing, and a companion's offers none, since only the player's own choices drink between scenes.

private val POTION = ContentId.parse("srd52:item/potion-of-healing")!!
private const val EQUIPMENT = "Equipment"

/** [this] run with a Potion of Healing found by [finder]. */
private fun DndState.withAPotion(finder: ActorId) = apply(DndEvent.TreasureFound(finder, Coins.None, listOf(POTION), emptyList()))

/** The answer on [actor]'s sheet's Potion of Healing row, in [state]. */
private fun drinkOn(state: DndState, actor: ActorId): Sheet.Answer? = THE_VIEW.party(state)
    .first { it.actor == actor }.sections.first { it.title == EQUIPMENT }.rows.first { it.label == "Potion of Healing" }.answer

class DrinkRowTest {
    @Test
    fun `the hero at full health may drink but is told it would heal nothing`() {
        // Given
        val state = HOLLIS_CHOSEN.withAPotion(ActorId.PLAYER)
        val expected = Sheet.Answer(Option.Id("drink:$POTION"), "Drink", "Already at full health")

        // When
        val actual = drinkOn(state, ActorId.PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hurt hero is told when a drink can be taken`() {
        // Given
        val state = HOLLIS_CHOSEN.withHollis(hp = 5).withAPotion(ActorId.PLAYER)
        val expected = Sheet.Answer(Option.Id("drink:$POTION"), "Drink", "Drink between choices, or on your turn in a fight")

        // When
        val actual = drinkOn(state, ActorId.PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's potion offers no drink on its sheet`() {
        // Given
        val state = DndState(listOf(HOLLIS_CHOSEN.player, fighter(ALLY))).withAPotion(ALLY)
        val expected: Sheet.Answer? = null

        // When
        val actual = drinkOn(state, ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each thing carried is pictured as a weapon, armour, a potion or other gear`() {
        // Given
        val state = HOLLIS_CHOSEN.withAPotion(ActorId.PLAYER)
        val expected = listOf(
            "Longsword" to Icon.Weapon, "Shortbow" to Icon.Weapon, "Chain Mail" to Icon.Armor, "Shield" to Icon.Armor,
            "Potion of Healing" to Icon.Potion,
        )

        // When
        val actual = THE_VIEW.party(state).first().sections.first { it.title == EQUIPMENT }.rows
            .mapNotNull { row -> row.icon?.let { row.label to it } }

        // Then
        assertEquals(expected, actual)
    }
}
