package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion taking the Dodge action: worth two hits in five from each foe that could attack it on its next turn,
// standing where it is or walking up, but only while it is the party's lowest on Hit Points. The companion on 2 Hit
// Points with nothing to hand and its Second Wind spent, goblins on the squares around it.

private val AROUND = listOf(Square(4, 4), Square(5, 4), Square(6, 4), Square(4, 5), Square(6, 5))

/** The companion at 2 Hit Points with nothing to hand and no Second Wind left, among [others]. */
private fun aCornered(vararg others: Pair<Actor, Square>, playerHp: Int? = null) = theCompanionAmong(
    aCompanion(hp = 2, carrying = emptyList(), spent = usesSpent("second-wind" to 2)),
    *others,
    playerHp = playerHp,
)

/** [count] goblins on the squares around the companion, numbered from 1, the last [stunned] where it says so. */
private fun goblinsAround(count: Int, stunned: Boolean = false) = AROUND.take(count).mapIndexed { place, square ->
    val last = place == count - 1
    val effects = if (stunned && last) listOf(given(Condition.Stunned, by = ActorId.PLAYER)) else emptyList()
    aGoblin(goblinNumbered(place + 1), effects = effects) to square
}.toTypedArray()

private val DODGE = DODGE_OPTION.id

class PartyDodgeTest {
    @Test
    fun `with four goblins around it the cornered companion dodges`() {
        // Given
        val expected = DODGE

        // When
        val actual = aCornered(*goblinsAround(4)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with three goblins around it the cornered companion strikes the first, as dodging spares too little`() {
        // Given
        val expected = strikingBareHanded(goblinNumbered(1))

        // When
        val actual = aCornered(*goblinsAround(3)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 25 feet off that can walk up counts as coming, and the cornered companion dodges`() {
        // Given
        val fight = aCornered(*goblinsAround(3), aGoblin(ActorId("s"), statBlock = SWORDSMAN) to Square(5, 10))
        val expected = DODGE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swordsman 45 feet off can't reach it, and the cornered companion strikes`() {
        // Given
        val fight = aCornered(*goblinsAround(3), aGoblin(ActorId("s"), statBlock = SWORDSMAN) to Square(5, 14))
        val expected = strikingBareHanded(goblinNumbered(1))

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with five goblins around it the cornered companion dodges`() {
        // Given
        val expected = DODGE

        // When
        val actual = aCornered(*goblinsAround(5)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin is not coming, and the cornered companion strikes it`() {
        // Given
        val expected = strikingBareHanded(goblinNumbered(5))

        // When
        val actual = aCornered(*goblinsAround(5, stunned = true)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player lower on hit points the foes go for it, and the cornered companion strikes`() {
        // Given
        val expected = strikingBareHanded(goblinNumbered(1))

        // When
        val actual = aCornered(*goblinsAround(5), playerHp = 1).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
