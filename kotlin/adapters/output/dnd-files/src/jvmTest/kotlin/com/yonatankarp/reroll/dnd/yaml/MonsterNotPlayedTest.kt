package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a stat block writes besides its numbers, its passives and its actions, that the rules do not play, is told at its
// place, and the stat block plays without it; it names no other content.
class MonsterNotPlayedTest {
    @Test
    fun `a tiny stat block is told by its size and still plays`() {
        // Given
        val expected = listOf(NotPlayedYet("size", "tiny")) to true

        // When
        val read = aMonsterWith("size: tiny")
        val actual = read.notPlayed to (read.monster != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a small medium or large stat block tells nothing of its size`() {
        // Given
        val expected = listOf(emptyList<NotPlayedYet>(), emptyList(), emptyList())

        // When
        val actual = listOf("small", "medium", "large").map { aMonsterWith("size: $it").notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each speed besides walking is told at its place`() {
        // Given
        val expected = listOf(NotPlayedYet("speeds.fly", "fly"), NotPlayedYet("speeds.swim", "swim"))

        // When
        val actual = aMonsterWith("speeds: { walk: 30, fly: 60, swim: 20 }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saving throws and features are told`() {
        // Given
        val expected = listOf(NotPlayedYet("saves", "saves"), NotPlayedYet("features", "features"))

        // When
        val actual = aMonsterWith("saves: [dex], features: ['srd52:feature/x']").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `legendary actions and resistance are told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary", "legendary"), NotPlayedYet("legendaryResistance", "legendaryResistance"))

        // When
        val actual = aMonsterWith(
            "legendary: { uses: 3, actions: [{ name: Claw, makes: [Claw] }] }, legendaryResistance: { perDay: 3 }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with nothing it does not play tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = aMonsterWith("size: medium, speeds: { walk: 30 }, saves: [], multiattack: 2, actions: [$A_CLAW, $A_BITE]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block names no other content`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aMonsterWith("actions: [$A_CLAW]").references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }
}
