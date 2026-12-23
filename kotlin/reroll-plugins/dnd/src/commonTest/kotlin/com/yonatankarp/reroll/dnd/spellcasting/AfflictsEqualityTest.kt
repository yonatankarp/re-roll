package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import kotlin.test.Test
import kotlin.test.assertEquals

// Two afflictions are the same only when they spare the same creatures: the same types, the same peoples, and the
// tireless alike, so a spell read from content is the spell the rules are tested with only when it spares as that does.

private fun aParalysis(
    types: Set<CreatureType> = emptySet(),
    peoples: Set<String> = emptySet(),
    tireless: Boolean = false,
) = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed), sparedTypes = types, sparedPeoples = peoples, sparesExhaustionImmune = tireless)

class AfflictsEqualityTest {
    @Test
    fun `afflictions sparing different creatures differ and those sparing the same are equal`() {
        // Given
        val sparing = aParalysis(setOf(CreatureType.Undead), setOf("elf"), tireless = true)
        val expected = listOf(true, false, false, false)

        // When
        val actual = listOf(
            aParalysis(setOf(CreatureType.Undead), setOf("elf"), tireless = true),
            aParalysis(setOf(CreatureType.Construct), setOf("elf"), tireless = true),
            aParalysis(setOf(CreatureType.Undead), setOf("dwarf"), tireless = true),
            aParalysis(setOf(CreatureType.Undead), setOf("elf"), tireless = false),
        ).map { it == sparing }

        // Then
        assertEquals(expected, actual)
    }
}
