package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the ape's Rock (Recharge 6) counts for while it is spent and while it is not: the ape (two Fist attacks, +5 for
// 1d4 + 3; or one Rock, +5 at 25/50 feet for 2d6 + 3) on 5,1, the fighter (Armor Class 19) 20 feet south on 5,5. Its
// threat is its two fists, likelier than one rock, either way; with the rock spent it walks in, with it to hand it throws.

private val APE = ActorId("ape")

private fun theApeAndTheFighter(rockSpent: Boolean, apeFirst: Boolean): DndState {
    val ape = fighter(APE, Actor.Side.Enemy, hp = 19, statBlock = requireNotNull(ContentId.parse("srd52:monster/ape")))
        .copy(spent = if (rockSpent) Actor.Spent(mapOf(Actor.Resource.of("recharge:rock") to 1)) else Actor.Spent.Nothing)
    val standing = listOf(ape to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5))
    return anArena(*(if (apeFirst) standing else standing.reversed()).toTypedArray())
}

class MonsterRechargeTacticsTest {
    @Test
    fun `the ape with its rock spent threatens with its two fists`() {
        // Given
        val expected = 4.0425

        // When
        val actual = theApeAndTheFighter(rockSpent = true, apeFirst = false).threatOf(APE)

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the ape with its rock to hand threatens with its two fists still, as one rock is likely less`() {
        // Given
        val expected = 4.0425

        // When
        val actual = theApeAndTheFighter(rockSpent = false, apeFirst = false).threatOf(APE)

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the ape with its rock to hand throws it at the fighter out of its fists' reach`() {
        // Given
        val expected = Option.Id("monster:1|player")

        // When
        val actual = theApeAndTheFighter(rockSpent = false, apeFirst = true).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ape with its rock spent walks toward the fighter`() {
        // Given
        val expected = Option.Id("move")

        // When
        val actual = theApeAndTheFighter(rockSpent = true, apeFirst = true).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
