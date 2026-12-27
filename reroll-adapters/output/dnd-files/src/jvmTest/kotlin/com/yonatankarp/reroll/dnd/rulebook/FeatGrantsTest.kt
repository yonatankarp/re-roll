package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A feat plays the one feature it grants; one that grants none plays nothing, but Two-Weapon Fighting.
class FeatGrantsTest {
    @Test
    fun `a fighting style feat that grants no feature and is not two weapon fighting plays nothing`() {
        // Given
        val expected: Feature? = null

        // When
        val feat = "{ id: 'a:feat/still', name: Still, category: fightingStyle, text: T }"
        val fighter = requireNotNull(rulebookWith(mapOf("feats/f.yaml" to fileOf(feat))).characterClass(FIGHTER.id))
        val style = fighter.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.FightingStyle>().single()
        val actual = style.feats.single { it.id.toString() == "a:feat/still" }.grant

        // Then
        assertEquals(expected, actual)
    }
}
