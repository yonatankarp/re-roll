package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Fighting Style feat a feature's variant asks for, waited on in a save and read back as it was.
class VariantFightingStyleSavedTest {
    @Test
    fun `a fighting style a variant asks for reads back under its own id with a feat only it offers`() {
        // Given
        val asked = LevelChoice(
            ActorId.PLAYER, listOf(skills(Skill.Insight)), Level.of(1), A_VARIANTS_FIGHTING_STYLE,
            listOf(Pick.FightingStyle(ARCHERY), Pick.FightingStyle(DEFENSE)),
        )
        val save = aSaveHolding(resumes = listOf(asked))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
