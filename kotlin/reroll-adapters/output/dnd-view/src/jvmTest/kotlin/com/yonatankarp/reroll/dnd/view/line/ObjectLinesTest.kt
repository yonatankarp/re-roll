package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.aCart
import com.yonatankarp.reroll.dnd.view.theRoadsideWith
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told of Hollis Brand attacking a cart at the roadside.

private val THE_CART = MapObject.Id("supply-cart")

class ObjectLinesTest {
    @Test
    fun `an attack on an object tells the weapon, the object, the roll and whether it hit`() {
        // Given
        val rolled = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(12), 17,
            DndEvent.RollReported.Against.Object(THE_CART, 15, AttackOutcome.Hit(false), KnownAction.Id.Wielded(srdItem("longsword"))),
        )
        val expected = "Hollis Brand uses Longsword on the supply cart: rolled 12, total 17 against AC 15, hit."

        // When
        val actual = told(rolled)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on an object its map names tells that name`() {
        // Given
        val named = aCart(name = "the quartermaster's cart")
        val rolled = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(12), 17,
            DndEvent.RollReported.Against.Object(named.id, 15, AttackOutcome.Hit(false), KnownAction.Id.Wielded(srdItem("longsword"))),
        )
        val expected = "Hollis Brand uses Longsword on the quartermaster's cart: rolled 12, total 17 against AC 15, hit."

        // When
        val actual = told(rolled, theRoadsideWith(named))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to an object its map names is told by that name`() {
        // Given
        val named = aCart(name = "the quartermaster's cart")
        val expected = "The quartermaster's cart takes 7 damage."

        // When
        val actual = told(DndEvent.ObjectDamaged(named.id, ActorId.PLAYER, 7), theRoadsideWith(named))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to an object is told by its amount`() {
        // Given
        val expected = "The supply cart takes 7 damage."

        // When
        val actual = told(DndEvent.ObjectDamaged(THE_CART, ActorId.PLAYER, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object that takes no damage shrugs it off`() {
        // Given
        val expected = "The supply cart shrugs it off."

        // When
        val actual = told(DndEvent.ObjectDamaged(THE_CART, ActorId.PLAYER, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object destroyed is told`() {
        // Given
        val expected = "The supply cart is destroyed."

        // When
        val actual = told(DndEvent.ObjectDestroyed(THE_CART, setOf(Square(3, 3))))

        // Then
        assertEquals(expected, actual)
    }
}
