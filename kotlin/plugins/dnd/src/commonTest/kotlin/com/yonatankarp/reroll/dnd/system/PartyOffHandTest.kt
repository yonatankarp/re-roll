package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion's off-hand attack, once its action is spent on an attack with a shortsword: at the foe with the fewest
// Hit Points, the first among equals, unless something the judge weighs worth more is left to do. The fighter
// companion with two shortswords on 5,5.

private val G0 = goblinNumbered(0)
private val G1 = goblinNumbered(1)
private val G2 = goblinNumbered(2)

/** The companion with two shortswords at [hp], having swung one. */
private fun aTwinBlade(hp: Int? = null) = aCompanion(
    hp = hp,
    carrying = items("shortsword", "shortsword"),
    budget = ACTION_SPENT,
    usedThisTurn = listOf("light:weapon:srd52:item/shortsword"),
)

/** The twin blade with three goblins beside it on row 4, the one at [hurt] (0 to 2) on 3 Hit Points. */
private fun threeGoblinsBeside(hurt: Int?) = theCompanionAmong(
    aTwinBlade(),
    *listOf(G0, G1, G2).mapIndexed { place, id -> aGoblin(id, hp = if (place == hurt) 3 else 10) to Square(4 + place, 4) }
        .toTypedArray(),
)

/** The answer that makes the off-hand shortsword attack at [target]. */
private fun offHandAt(target: ActorId) = Option.Id("tactic:offhand|${target.value}|weapon:srd52:item/shortsword")

class PartyOffHandTest {
    @Test
    fun `the companion makes its off-hand attack at the hurt goblin when it is first`() {
        // Given
        val expected = offHandAt(G0)

        // When
        val actual = threeGoblinsBeside(hurt = 0).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion makes its off-hand attack at the hurt goblin when it is in the middle`() {
        // Given
        val expected = offHandAt(G1)

        // When
        val actual = threeGoblinsBeside(hurt = 1).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion makes its off-hand attack at the hurt goblin when it is last`() {
        // Given
        val expected = offHandAt(G2)

        // When
        val actual = threeGoblinsBeside(hurt = 2).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three unhurt goblins the companion makes its off-hand attack at the first`() {
        // Given
        val expected = offHandAt(G0)

        // When
        val actual = threeGoblinsBeside(hurt = null).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt companion takes its second wind with its bonus action rather than attack off-hand`() {
        // Given
        val fight = theCompanionAmong(aTwinBlade(hp = 4), aGoblin() to Square(5, 4))
        val expected = secondWindOption(ALLY).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
