package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterCopiesTest {
    @Test
    fun `an expertise answer keeps the skills it was given`() {
        // Given: Stealth, then Arcana added after the answer is made
        val skills = mutableSetOf(Skill.Stealth)
        val answer = CharacterBuild.Answer.Expertise(skills)
        skills += Skill.Arcana
        val expected = setOf(Skill.Stealth)

        // When
        val actual = answer.values

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feats answer keeps the feats it was given`() {
        // Given: Alert, then Defense added after the answer is made
        val feats = mutableListOf(ALERT)
        val answer = CharacterBuild.Answer.Feats(feats)
        feats += DEFENSE
        val expected = listOf(ALERT)

        // When
        val actual = answer.feats

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature keeps the passives it was given`() {
        // Given: Defense's +1, then a second added after the feature is made
        val passives = mutableListOf<Passive>(Passive.ArmorClassInArmor(1))
        val feature = Feature(featureId("defense"), passives)
        passives += Passive.ArmorClassInArmor(2)
        val expected = listOf<Passive>(Passive.ArmorClassInArmor(1))

        // When
        val actual = Feat(feature).grant?.passives

        // Then
        assertEquals(expected, actual)
    }
}
