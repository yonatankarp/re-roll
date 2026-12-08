package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a target's defences make of a hit: Resistance halves it rounded down, Vulnerability doubles it, both together
// halve then double, Immunity takes none, and damage it absorbs heals it instead, up to its maximum. Goblin warriors
// made up with defences, at 10 Hit Points unless the test says otherwise, beside the fighter, whose longsword
// (1d8 + 3 Slashing) rolls once with its Savage Attacker spent.

private val PLAYER = ActorId.PLAYER

private fun theFighterAt(target: Actor) = anArena(
    thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK)) to Square(5, 5), target to Square(5, 4),
)

private fun aDefendedGoblin(name: String, hp: Int = 10) = aGoblin(hp = hp, statBlock = testMonster(name))

private fun swingAt(target: Actor, face: Int) = dealtIn(theFighterAt(target), PLAYER, LONGSWORD, GOBLIN, face).events

class HitDefencesTest {
    @Test
    fun `resistance halves the damage, rounded down`() {
        // Given: 7 and 4
        val faces = listOf(4, 1)
        val expected = listOf(3, 2).map { listOf(damagedBy(GOBLIN, it, DamageType.Slashing)) }

        // When
        val actual = faces.map { swingAt(aDefendedGoblin("slash-resistant"), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vulnerability doubles the damage, and 14 defeats the goblin`() {
        // Given
        val faces = listOf(4, 1)
        val expected = listOf(listOf(damagedBy(GOBLIN, 14, DamageType.Slashing), defeated(GOBLIN)), listOf(damagedBy(GOBLIN, 8, DamageType.Slashing)))

        // When
        val actual = faces.map { swingAt(aDefendedGoblin("slash-vulnerable"), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `immunity takes no damage, so nothing happens`() {
        // Given
        val expected = emptyList<Any>()

        // When
        val actual = swingAt(aDefendedGoblin("slash-immune"), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance and vulnerability together halve, then double`() {
        // Given: 7 is 6 and 4 is 4
        val faces = listOf(4, 1)
        val expected = listOf(6, 4).map { listOf(damagedBy(GOBLIN, it, DamageType.Slashing)) }

        // When
        val actual = faces.map { swingAt(aDefendedGoblin("resist-and-vulnerable"), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage absorbed heals the goblin instead`() {
        // Given
        val expected = listOf(healedBy(GOBLIN, 7))

        // When
        val actual = swingAt(aDefendedGoblin("slash-absorbing", hp = 10), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage absorbed heals no further than the maximum`() {
        // Given: at 25 of 30
        val expected = listOf(healedBy(GOBLIN, 5))

        // When
        val actual = swingAt(aDefendedGoblin("slash-absorbing", hp = 25), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage absorbed by a goblin that cannot heal does nothing`() {
        // Given
        val held = ActiveEffect(
            ActiveEffect.Source.of("test:effect"),
            PLAYER,
            ActiveEffect.What.Changes(Modifier.NoHealing),
            ActiveEffect.Lasts.UntilEnded,
        )
        val goblin = aDefendedGoblin("slash-absorbing").copy(effects = listOf(held))
        val expected = emptyList<Any>()

        // When
        val actual = swingAt(goblin, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified goblin resists all damage`() {
        // Given
        val stone = aGoblin(hp = 30, effects = listOf(given(Condition.Petrified, by = GOBLIN)))
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing))

        // When
        val actual = swingAt(stone, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each type meets the defences on its own`() {
        // Given: the Avatar of Death's 10 Slashing and 7 Necrotic on a goblin that resists Necrotic, at 10 Hit Points
        val fight = anArena(
            aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4),
            aDefendedGoblin("necrotic-resistant") to Square(5, 5),
        )
        val expected = listOf(damagedBy(GOBLIN, 10, DamageType.Slashing), defeated(GOBLIN), damagedBy(GOBLIN, 3, DamageType.Necrotic))

        // When
        val actual = dealtIn(fight, AVATAR, REAPING_SCYTHE, GOBLIN, 7, 7).events

        // Then
        assertEquals(expected, actual)
    }
}
