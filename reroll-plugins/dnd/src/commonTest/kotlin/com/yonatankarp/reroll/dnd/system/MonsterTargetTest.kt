package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom a monster attacks and with what: the foe not behind three-quarters cover before one that is, then the one with
// the fewest Hit Points, then the attack whose Multiattack makes the most attacks, the first offered among equals. A
// goblin warrior offers its Scimitar (monster:0) before its Shortbow (monster:1), foe by foe in the order.

private val PLAYER = ActorId.PLAYER
private val A = ActorId("a")
private val B = ActorId("b")
private val C = ActorId("c")

/** The answer that attacks [target] with the stat block's action at [index]. */
private fun attacking(index: Int, target: ActorId) = Option.Id("monster:$index|${target.value}")

/** A goblin on 4 with three allies beside it on row 5, the one at [hurt] (0 to 2) on 5 Hit Points, the others on 12. */
private fun aGoblinBesideThree(hurt: Int?) = anArena(
    aGoblin() to Square(5, 4),
    *listOf(A, B, C).mapIndexed { place, id -> anAlly(id, hp = if (place == hurt) 5 else 12) to Square(4 + place, 5) }
        .toTypedArray(),
).withThePlayerAside()

/** A goblin on 5, 2 shooting at an ally on 5, 6 with 5 Hit Points and one on [open] at full, on [ground]. */
private fun aGoblinShootingOver(ground: Terrain, open: Square = Square(9, 6)) = anArena(
    aGoblin() to Square(5, 2),
    anAlly(A, hp = 5) to Square(5, 6),
    anAlly(B) to open,
    terrain = ground,
).withThePlayerAside()

/** The same fight with the player standing far aside, out of the Initiative order, so only the allies are foes. */
private fun DndState.withThePlayerAside() = withOutsider(thePlayer(SRD_FIGHTER), Square(29, 29))

class MonsterTargetTest {
    @Test
    fun `a goblin beside the fighter slashes at it with its scimitar`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = attacking(0, PLAYER)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three allies the goblin attacks the most hurt, first in the order`() {
        // Given
        val expected = attacking(0, A)

        // When
        val actual = aGoblinBesideThree(hurt = 0).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three allies the goblin attacks the most hurt, in the middle of the order`() {
        // Given
        val expected = attacking(0, B)

        // When
        val actual = aGoblinBesideThree(hurt = 1).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three allies the goblin attacks the most hurt, last in the order`() {
        // Given
        val expected = attacking(0, C)

        // When
        val actual = aGoblinBesideThree(hurt = 2).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three allies as hurt the goblin attacks the first in the order`() {
        // Given
        val expected = attacking(0, A)

        // When
        val actual = aGoblinBesideThree(hurt = null).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hurt ally behind three-quarters cover is passed over for one in the open`() {
        // Given
        val fight = aGoblinShootingOver(groundWith(threeQuarters = setOf(Square(5, 4))))
        val expected = attacking(1, B)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hurt ally behind three-quarters cover is passed over, first in the order or last`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 2),
            anAlly(A) to Square(9, 6),
            anAlly(B, hp = 5) to Square(5, 6),
            terrain = groundWith(threeQuarters = setOf(Square(5, 4))),
        ).withThePlayerAside()
        val expected = attacking(1, A)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover does not save the hurt ally`() {
        // Given
        val fight = aGoblinShootingOver(groundWith(half = setOf(Square(5, 4))))
        val expected = attacking(1, A)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both allies behind three-quarters cover the goblin shoots the most hurt`() {
        // Given
        val ground = groundWith(threeQuarters = setOf(Square(5, 4), Square(7, 2)))
        val fight = aGoblinShootingOver(ground, open = Square(9, 2))
        val expected = attacking(1, A)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the biter bites, its multiattack's two bites outdoing one spit listed first`() {
        // Given
        val fight = anArena(aGoblin(statBlock = testMonster("biter")) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = attacking(1, PLAYER)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the biter bites the most hurt ally, the foe chosen before the attack`() {
        // Given
        val fight = anArena(
            aGoblin(statBlock = testMonster("biter")) to Square(5, 4),
            anAlly(A) to Square(4, 5),
            anAlly(B, hp = 5) to Square(6, 5),
        ).withThePlayerAside()
        val expected = attacking(1, B)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spitter spits at the most hurt ally out of its bite's reach rather than bite the other`() {
        // Given
        val fight = anArena(
            aGoblin(statBlock = testMonster("spitter")) to Square(5, 4),
            anAlly(A) to Square(5, 5),
            anAlly(B, hp = 5) to Square(5, 8),
        ).withThePlayerAside()
        val expected = attacking(0, B)

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
