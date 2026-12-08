package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.monster.Monster.CreatureType
import kotlin.test.Test
import kotlin.test.assertEquals

class CreatureTypeTest {
    @Test
    fun `each creature type is studied with the skill the rules give it`() {
        // Given
        val table = listOf(
            CreatureType.Aberration to Skill.Arcana,
            CreatureType.Beast to Skill.Nature,
            CreatureType.Celestial to Skill.Religion,
            CreatureType.Construct to Skill.Arcana,
            CreatureType.Dragon to Skill.Arcana,
            CreatureType.Elemental to Skill.Arcana,
            CreatureType.Fey to Skill.Arcana,
            CreatureType.Fiend to Skill.Religion,
            CreatureType.Giant to Skill.History,
            CreatureType.Humanoid to Skill.History,
            CreatureType.Monstrosity to Skill.Arcana,
            CreatureType.Ooze to Skill.Nature,
            CreatureType.Plant to Skill.Nature,
            CreatureType.Undead to Skill.Religion,
        )
        val expected = table.map { (_, skill) -> skill }

        // When
        val actual = table.map { (type, _) -> type.studiedWith }

        // Then
        assertEquals(expected, actual)
    }
}
