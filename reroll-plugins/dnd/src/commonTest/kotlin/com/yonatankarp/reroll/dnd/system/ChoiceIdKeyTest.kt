package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A level's question for a choice of skills or of Expertise is told apart by the id its class writes for it, as the
// barbarian's Primal Knowledge at level 3 and the wizard's Scholar at level 2.
class ChoiceIdKeyTest {
    @Test
    fun `the barbarian's primal knowledge is asked under its own id`() {
        // Given
        val choice = CharacterClass.Choice.Skills(1, listOf(Skill.Athletics), "primal-knowledge")
        val expected = "dnd5.5e:build:player:3:primal-knowledge-0"

        // When
        val actual = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(3), choice, listOf(Pick.Proficiency(Skill.Athletics))).key

        // Then
        assertEquals(expected, actual)
    }
}
