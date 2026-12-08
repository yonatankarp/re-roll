package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a pregen picked at a level is read by its kind; a pick with a piece the rules do not play, and every other kind of
// pick, is told and left out.
class PregenAnswersTest {
    private fun picked(answers: String) = aPregenPicking(answers).let { pregen ->
        pregen.levels.single().answers.map(::seen) to pregen.notPlayed
    }

    @Test
    fun `skills with expertise are picked as expertise`() {
        // Given
        val expected = listOf("expertise [Athletics, Perception]") to emptyList<NotPlayedYet>()

        // When
        val actual = picked("{ kind: skills, values: [perception, athletics], expertise: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `expertise written false is refused`() {
        // Given
        val expected = listOf("0.build.levels.0.answers.0.expertise: Invalid option: expected one of \"true\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: skills, values: [perception], expertise: false }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skills that may be expertise instead are told and left out`() {
        // Given
        val expected = emptyList<String>() to listOf(NotPlayedYet("build.levels.0.answers.0.orExpertise", "orExpertise"))

        // When
        val actual = picked("{ kind: skills, values: [perception], orExpertise: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells picked for a feat are told and left out`() {
        // Given
        val expected = emptyList<String>() to listOf(NotPlayedYet("build.levels.0.answers.0.feat", "feat"))

        // When
        val actual = picked("{ kind: spells, values: ['srd52:spell/light'], feat: 'srd52:feat/magic-initiate-cleric' }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `weapons to master picked for a feat are told and left out`() {
        // Given
        val expected = emptyList<String>() to listOf(NotPlayedYet("build.levels.0.answers.0.feat", "feat"))

        // When
        val actual = picked("{ kind: weaponMastery, values: ['srd52:item/longsword'], feat: 'srd52:feat/alert' }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one variant picked of a feature plays`() {
        // Given
        val expected = listOf("variant srd52:feature/divine-order protector") to emptyList<NotPlayedYet>()

        // When
        val actual = picked("{ kind: variant, feature: 'srd52:feature/divine-order', values: [protector] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two variants picked of a feature are told and left out`() {
        // Given
        val expected = emptyList<String>() to listOf(NotPlayedYet("build.levels.0.answers.0.values", "values"))

        // When
        val actual = picked("{ kind: variant, feature: 'srd52:feature/divine-order', values: [protector, thaumaturge] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass picked is told by its kind`() {
        // Given
        val expected = emptyList<String>() to listOf(NotPlayedYet("build.levels.0.answers.0", "subclass"))

        // When
        val actual = picked("{ kind: subclass, values: ['srd52:subclass/champion'] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick of a kind nobody knows is refused`() {
        // Given
        val expected = listOf(
            "0.build.levels.0.answers.0.kind: Invalid discriminator value. Expected 'skills' | 'spells' | 'feats' | " +
                "'weaponMastery' | 'variant' | 'features' | 'weapons' | 'tools' | 'subclass' | 'abilities' | 'spellAbility'",
        )

        // When
        val actual = toldOfAPregen(aPregen("{ kind: languages, values: [elvish] }"))

        // Then
        assertEquals(expected, actual)
    }
}
