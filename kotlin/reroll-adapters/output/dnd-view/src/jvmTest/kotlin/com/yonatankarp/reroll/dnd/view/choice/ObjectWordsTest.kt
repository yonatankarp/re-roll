package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand's turn at the roadside, with a cart on the road, Armor Class 15 and 18 Hit Points.

private val THE_CART = MapObject(MapObject.Id("supply-cart"), setOf(Square(3, 3)), 15, 18, emptySet(), emptySet(), emptySet(), null, false)
private val WITH_THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** The roadside with the cart left at [hp] Hit Points. */
private fun theRoadsideWithTheCart(hp: Int): DndState {
    val road = checkNotNull(THE_ROADSIDE.combat)
    val combat = Combat(
        road.encounter, road.order, road.index, road.round, road.placement, road.terrain, road.options, road.loot,
        road.calmRounds, road.moved, road.partyShare, road.dropped, road.picture, road.plan, listOf(Combat.Thing(THE_CART, hp)),
    )
    return DndState(THE_ROADSIDE.actors.values.toList(), THE_ROADSIDE.gold, THE_ROADSIDE.difficulty, combat)
}

class ObjectWordsTest {
    @Test
    fun `attacking an object names it and the weapon`() {
        // Given
        val expected = "Attack the supply cart with Longsword"

        // When
        val actual = wordsFor(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), theRoadsideWithTheCart(18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attacking an object is drawn among the attacks`() {
        // Given
        val expected = listOf("Attacks" to listOf("smash:weapon:srd52:item/longsword|supply-cart"))

        // When
        val actual = drawn(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), state = theRoadsideWithTheCart(18)).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the small print of an attack on an object tells its armor class and how broken it looks, then the weapon`() {
        // Given
        val expected = "AC 15, bloodied"

        // When
        val actual = drawn(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), state = theRoadsideWithTheCart(9))
            .single().choices.single().detail?.substringBefore("\n\n")

        // Then
        assertEquals(expected, actual)
    }
}
