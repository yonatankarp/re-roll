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
    fun `of the stat blocks the srd ships, 118 play wholly`() {
        // Given: 114 before five more were read whole: goblin-boss (Redirect Attack), zombie and ogre-zombie (Undead
        // Fortitude), shield-guardian (Regeneration) and troll-limb (Regeneration that Acid or Fire stops); then the
        // shield-guardian's Bound, Spell Storing and Protection, which the SRD prints, were written and are told
        val expected = 118

        // When
        val actual = shippedIds("monsters").count { shipped<MonsterEntry>(it.toString()).monster.wholly }

        // Then
        assertEquals(expected, actual)
    }
}
