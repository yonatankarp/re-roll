package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature that starts at a character level, as a goliath's Large Form at 5, is had only from that level on, however
// the levels are shared between classes; what it does all the time counts only then. It is granted from the start, as
// its sheet lists it.
class CharacterBuildStartsTest {
    private val largeForm =
        Feature(featureId("goliath-large-form"), "Large Form", listOf(Passive.SpeedBonus(10)), null, emptyList(), starts = Level.of(5))

    private val goliath = Species(srdSpecies("goliath"), 35, listOf(largeForm))

    // A goliath with Strength 15 and Dexterity 13, enough to take levels in both classes, of [levels].
    private fun aGoliathOf(levels: List<CharacterBuild.LevelEntry>): CharacterBuild =
        buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = levels, species = goliath).built()

    private fun CharacterBuild.largeForms(): List<Feature.Id> = features.map { it.id }.filter { it == largeForm.id }

    @Test
    fun `a goliath of level 4 does not have large form yet`() {
        // Given
        val expected = emptyList<Feature.Id>()

        // When
        val actual = aGoliathOf(levels(FIGHTER, 4)).largeForms()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath of level 5 has large form`() {
        // Given
        val expected = listOf(largeForm.id)

        // When
        val actual = aGoliathOf(levels(FIGHTER, 5)).largeForms()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath of three fighter levels and two rogue levels is of level 5 and has large form`() {
        // Given
        val expected = listOf(largeForm.id)

        // When
        val actual = aGoliathOf(levelsIn(FIGHTER to 3, ROGUE to 2)).largeForms()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath walks 10 feet faster for large form only from level 5`() {
        // Given
        val expected = listOf(35, 45)

        // When
        val actual = listOf(4, 5).map { level -> aGoliathOf(levels(FIGHTER, level)).speedIn(emptyList()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath of level 4 is granted large form, which starts later`() {
        // Given
        val expected = listOf(largeForm.id)

        // When
        val actual = aGoliathOf(levels(FIGHTER, 4)).granted.map { it.id }.filter { it == largeForm.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature that follows one starting at level 5 takes its variant only from then`() {
        // Given
        val stride = Feature(
            featureId("stride"), "Stride", emptyList(), null, emptyList(),
            listOf(Feature.Variant("long", "Long", listOf(Passive.SpeedBonus(10)))), starts = Level.of(5),
        )
        val improvedStride = Feature(
            featureId("improved-stride"), "Improved Stride", emptyList(), null, emptyList(),
            listOf(Feature.Variant("long", "Long", listOf(Passive.SpeedBonus(5)))), follows = stride.id,
        )
        val strider = Species(srdSpecies("goliath"), 35, listOf(stride, improvedStride))
        val expected = listOf(35, 50)

        // When
        val actual = listOf(4, 5).map { level ->
            buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = levels(FIGHTER, level), species = strider).built().speedIn(emptyList())
        }

        // Then
        assertEquals(expected, actual)
    }
}
