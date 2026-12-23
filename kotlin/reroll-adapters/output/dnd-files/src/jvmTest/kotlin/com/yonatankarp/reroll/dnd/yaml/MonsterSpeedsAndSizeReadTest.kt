package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's speeds besides walking and its size are kept on the monster to be read, as neither changes anything
// in play yet; a Tiny, Huge or Gargantuan size is told as well, as the rules play every size as Medium.
class MonsterSpeedsAndSizeReadTest {
    @Test
    fun `each speed besides walking is kept by its way of moving and none is told`() {
        // Given
        val expected = mapOf(Monster.Movement.Fly to 60, Monster.Movement.Swim to 20) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("speeds: { walk: 30, fly: 60, swim: 20 }")
        val actual = read.monster.speeds to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a climbing and a burrowing speed are kept`() {
        // Given
        val expected = mapOf(Monster.Movement.Climb to 30, Monster.Movement.Burrow to 10)

        // When
        val actual = aMonsterWith("speeds: { walk: 30, burrow: 10, climb: 30 }").monster.speeds

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the walking speed stays the stat blocks own speed and is no other`() {
        // Given
        val expected = 30 to emptyMap<Monster.Movement, Int>()

        // When
        val monster = aMonsterWith("speeds: { walk: 40 }").monster
        val actual = monster.speed to monster.speeds

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with no speeds written has none besides walking`() {
        // Given
        val expected = emptyMap<Monster.Movement, Int>()

        // When
        val actual = aMonsterWith().monster.speeds

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a speed that is not a whole number is refused at its place`() {
        // Given
        val expected = 1

        // When
        val actual = toldOfAMonsterWith("speeds: { walk: 30, fly: fast }").count { it.startsWith("0.speeds.fly: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped flier keeps its flying speed`() {
        // Given
        val expected = mapOf(Monster.Movement.Fly to 60)

        // When
        val actual = shipped<MonsterEntry>("srd52:monster/pseudodragon").monster.speeds.filterKeys { it == Monster.Movement.Fly }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every size is kept as written and tiny huge and gargantuan are told`() {
        // Given
        val told = setOf(Size.Tiny, Size.Huge, Size.Gargantuan)
        val expected = Size.entries.map { it to listOfNotNull(NotPlayedYet("size", it.name.lowercase()).takeIf { _ -> it in told }) }

        // When
        val actual = DndWords.sizes.map { aMonsterWith("size: $it, actions: [$A_CLAW]") }.map { it.monster.size to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with no size written has none`() {
        // Given
        val expected = null

        // When
        val actual = aMonsterWith().monster.size

        // Then
        assertEquals(expected, actual)
    }
}
