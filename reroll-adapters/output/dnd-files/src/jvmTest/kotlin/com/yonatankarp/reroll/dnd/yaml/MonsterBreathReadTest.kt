package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What a stat block breathes (`breathes`, air, water or both), how many minutes it holds its breath (`holdBreath`) and
// whether water harms it (`waterSusceptible`), each read onto the monster for a fight underwater.
class MonsterBreathReadTest {
    @Test
    fun `a stat block that breathes air and water breathes underwater`() {
        // Given
        val expected = true

        // When
        val actual = aMonsterWith("breathes: [air, water]").monster.breathesWater

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that breathes only water breathes underwater`() {
        // Given
        val expected = true

        // When
        val actual = aMonsterWith("breathes: [water]").monster.breathesWater

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that breathes only air does not breathe underwater, nor one written breathing nothing`() {
        // Given
        val expected = listOf(false, false)

        // When
        val actual = listOf(aMonsterWith("breathes: [air]"), aMonsterWith()).map { it.monster.breathesWater }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a breath the rules do not know is refused`() {
        // Given
        val expected = listOf("0.breathes.0: must be one of \"air\", \"water\"")

        // When
        val actual = toldOfAMonsterWith("breathes: [fire]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block holds its breath the minutes it prints, and one printing none has no minutes of its own`() {
        // Given
        val expected = listOf(60, null)

        // When
        val actual = listOf(aMonsterWith("holdBreath: { minutes: 60 }"), aMonsterWith()).map { it.monster.holdBreath }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a breath held no minutes is refused`() {
        // Given
        val expected = listOf("0.holdBreath.minutes: must be at least 1")

        // When
        val actual = toldOfAMonsterWith("holdBreath: { minutes: 0 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block written as one water harms is, and one written otherwise is not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(aMonsterWith("waterSusceptible: true"), aMonsterWith()).map { it.monster.waterSusceptible }

        // Then
        assertEquals(expected, actual)
    }
}
