package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block plays wholly where nothing it prints is told, which a form a spell gives must: one with an action left
// out, or with a feature, is not whole.

class MonsterWhollyReadTest {
    @Test
    fun `a stat block with every action played is whole`() {
        // Given
        val expected = true

        // When
        val actual = aMonsterWith("actions: [$A_CLAW]").monster.wholly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with an action left out is not whole`() {
        // Given
        val expected = false

        // When
        val actual = aMonsterWith("actions: [$A_CLAW, $A_ROAR]").monster.wholly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing features is not whole`() {
        // Given
        val expected = false

        // When
        val actual = aMonsterWith("features: [{ name: Keen Smell }], actions: [$A_CLAW]").monster.wholly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the stat blocks the srd ships, 114 play wholly`() {
        // Given
        val expected = 114

        // When
        val actual = shippedIds("monsters").count { shipped<MonsterEntry>(it.toString()).monster.wholly }

        // Then
        assertEquals(expected, actual)
    }
}
