package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.aCart
import com.yonatankarp.reroll.dnd.view.theRoadsideWith
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand attacking a cart on the road at the roadside, Armor Class 15 and 18 Hit Points, with the longsword: the
// rolls the journal lists of it and the roll strip throws, as it lists an attack on a creature.

private const val HOLLIS = "Hollis Brand"

/** The sides of the die an attack is rolled with. */
private const val D20 = 20

private val THE_CART = aCart()
private val WITH_THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** Hollis's longsword at the cart: rolled [natural], total [total], against Armor Class 15, and whether it [hit]. */
private fun swungAt(cart: DndState, natural: D20Face, total: Int, hit: Boolean): DndEvent.RollReported {
    val outcome = if (hit) AttackOutcome.Hit(critical = natural == D20Face.TWENTY) else AttackOutcome.Miss
    return DndEvent.RollReported(ActorId.PLAYER, natural, total, Against.Object(checkNotNull(cart.combat).objects.single().of.id, 15, outcome, WITH_THE_LONGSWORD))
}

/** Dice that show [faces] in turn. */
private class Faces(vararg faces: Int) : Dice {
    private val coming = ArrayDeque(faces.toList())

    override fun below(count: Int): Int = coming.removeFirst() - 1
}

class ObjectRollsTest {
    @Test
    fun `an attack on an object is hollis's own attack roll against its name and armor class`() {
        // Given
        val road = theRoadsideWith(THE_CART)
        val expected = Roll(
            HOLLIS, "Longsword → the supply cart", "12 + 5 = 17 vs AC 15", Roll.Outcome.Hit, Roll.Kept(D20, 12), mine = true, bonus = 5,
            verdict = Roll.Verdict.Gained, said = "Hollis Brand's Longsword finds the supply cart.",
        )

        // When
        val actual = THE_VIEW.roll(swungAt(road, D20Face.of(12), 17, hit = true), road)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on an object on a natural 1 is a miss and says why`() {
        // Given
        val road = theRoadsideWith(THE_CART)
        val expected = Roll(
            HOLLIS, "Longsword → the supply cart", "1 + 5 = 6 vs AC 15, natural 1", Roll.Outcome.Miss, Roll.Kept(D20, 1), mine = true, bonus = 5,
            verdict = Roll.Verdict.Lost, said = "The supply cart turns Hollis Brand's Longsword aside.",
        )

        // When
        val actual = THE_VIEW.roll(swungAt(road, D20Face.ONE, 6, hit = false), road)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on an object on a natural 20 is told as a perfect blow`() {
        // Given
        val road = theRoadsideWith(THE_CART)
        val expected = Roll.Verdict.Perfect to "A perfect blow. Hollis Brand's Longsword tears into the supply cart."

        // When
        val actual = THE_VIEW.roll(swungAt(road, D20Face.TWENTY, 25, hit = true), road)?.let { it.verdict to it.said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on an object its map names is against that name`() {
        // Given
        val road = theRoadsideWith(aCart(name = "the quartermaster's cart"))
        val expected = "Longsword → the quartermaster's cart"

        // When
        val actual = THE_VIEW.roll(swungAt(road, D20Face.of(12), 17, hit = true), road)?.label

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage an object takes is listed by its name and amount, the party's foe not hurt`() {
        // Given
        val expected = Roll("The supply cart", "Damage taken", "7", Roll.Outcome.None)

        // When
        val actual = THE_VIEW.roll(DndEvent.ObjectDamaged(THE_CART.id, ActorId.PLAYER, 7), theRoadsideWith(THE_CART))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object destroyed lists no roll`() {
        // Given
        val expected: Roll? = null

        // When
        val actual = THE_VIEW.roll(DndEvent.ObjectDestroyed(THE_CART.id, emptySet()), theRoadsideWith(THE_CART, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules playing hollis's smash at the cart list his attack roll, then the damage the cart takes`() {
        // Given
        val road = theRoadsideWith(THE_CART)
        val expected = listOf(
            Roll(
                HOLLIS, "Longsword → the supply cart", "12 + 5 = 17 vs AC 15", Roll.Outcome.Hit, Roll.Kept(D20, 12), mine = true, bonus = 5,
                verdict = Roll.Verdict.Gained, said = "Hollis Brand's Longsword finds the supply cart.",
            ),
            Roll("The supply cart", "Damage taken", "7", Roll.Outcome.None),
        )

        // When
        val played = THE_RULES.runFrame(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id)), road, Faces(12, 4))
        var before = road
        val actual = played.events.mapNotNull { occurrence ->
            val event = (occurrence as? Occurrence.Own)?.event
            event?.let { THE_VIEW.roll(it, before) }.also { before = before.after(listOf(occurrence)) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
