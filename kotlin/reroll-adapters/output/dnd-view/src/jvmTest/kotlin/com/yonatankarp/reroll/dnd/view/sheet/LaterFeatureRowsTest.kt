package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.levelsIn
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A species' trait that starts at a character level, as a goliath's Large Form and a dragonborn's Draconic Flight at 5,
// is listed on the sheet from level 1, its name followed by "(from level 5)" until the character reaches that level
// (owner, #287): in its Features and, used with the Bonus Action, among its attacks and actions, where it answers
// nothing. Hollis played as a goliath or a dragonborn fighter, of the levels each test gives.

/** A trait that starts at character level 5 and is used with the Bonus Action, as a goliath's Large Form. */
private fun laterTrait(name: String, label: String, use: String? = null) = Feature(
    featureId(name), label, emptyList(), null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, emptyList(),
            Feature.Activation.Effect.Heal(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null)), use, Feature.Activation.Reach.Itself,
        ),
    ),
    starts = Level.of(5),
)

private val GOLIATH = Species(srdSpecies("goliath"), 35, listOf(laterTrait("goliath-large-form", "Large Form")))

/** A dragonborn whose later trait names the way it is used, so its action reads "Draconic Flight (Wings)". */
private val WINGED = Species(srdSpecies("dragonborn"), 30, listOf(laterTrait("dragonborn-draconic-flight", "Draconic Flight", use = "Wings")))
private val DRAGONBORN = Species(srdSpecies("dragonborn"), 30, listOf(laterTrait("dragonborn-draconic-flight", "Draconic Flight")))

/** Hollis as a fighter of [species], Strength 15 and Dexterity 13, enough for rogue levels too, taking [levels]. */
private fun hollisAs(species: Species, levels: List<CharacterBuild.LevelEntry>) =
    HOLLIS_CHOSEN.withHollis(build = buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = levels, species = species).built())

/** The rows of the player's section titled [title] on the sheet of Hollis as [species] taking [levels]. */
private fun rowsOf(title: String, species: Species, levels: List<CharacterBuild.LevelEntry>): List<Sheet.Row> =
    THE_VIEW.party(hollisAs(species, levels)).first { it.actor == ActorId.PLAYER }.sections.first { it.title == title }.rows

private fun featuresOf(species: Species, levels: List<CharacterBuild.LevelEntry>) = rowsOf("Features", species, levels).map { it.label }

private fun actionsOf(species: Species, levels: List<CharacterBuild.LevelEntry>) = rowsOf("Attacks and actions", species, levels)

class LaterFeatureRowsTest {
    @Test
    fun `a level 1 goliath's features list large form from level 5`() {
        // Given
        val expected = true

        // When
        val actual = "Large Form (from level 5)" in featuresOf(GOLIATH, levels(FIGHTER, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 4 goliath's features still list large form from level 5`() {
        // Given
        val expected = true

        // When
        val actual = "Large Form (from level 5)" in featuresOf(GOLIATH, levels(FIGHTER, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 goliath's features list large form as it is`() {
        // Given
        val expected = listOf("Large Form")

        // When
        val actual = featuresOf(GOLIATH, levels(FIGHTER, 5)).filter { it.startsWith("Large Form") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath of four fighter levels and one rogue level is of character level 5 and lists large form as it is`() {
        // Given
        val expected = listOf("Large Form", "Large Form")

        // When
        val actual = (featuresOf(GOLIATH, levelsIn(FIGHTER to 4, ROGUE to 1)) + actionsOf(GOLIATH, levelsIn(FIGHTER to 4, ROGUE to 1)).map { it.label })
            .filter { it.startsWith("Large Form") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 dragonborn's features list draconic flight from level 5, and a level 5 one's as it is`() {
        // Given
        val expected = listOf(listOf("Draconic Flight (from level 5)"), listOf("Draconic Flight"))

        // When
        val actual = listOf(1, 5).map { level -> featuresOf(DRAGONBORN, levels(FIGHTER, level)).filter { it.startsWith("Draconic Flight") } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature that starts at level 1 keeps its name on a level 1 goliath, in its features and its actions`() {
        // Given
        val expected = listOf("Second Wind", "Second Wind")

        // When
        val actual = (featuresOf(GOLIATH, levels(FIGHTER, 1)) + actionsOf(GOLIATH, levels(FIGHTER, 1)).map { it.label })
            .filter { it.startsWith("Second Wind") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 goliath's actions list large form from level 5, answering nothing`() {
        // Given
        val expected = listOf("Large Form (from level 5)" to null)

        // When
        val actual = actionsOf(GOLIATH, levels(FIGHTER, 1)).filter { it.label.startsWith("Large Form") }.map { it.label to it.answer }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 dragonborn's actions list draconic flight as it is`() {
        // Given
        val expected = listOf("Draconic Flight")

        // When
        val actual = actionsOf(DRAGONBORN, levels(FIGHTER, 5)).map { it.label }.filter { it.startsWith("Draconic Flight") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later trait's named use keeps its name before the mark at level 1, and is as it is at level 5`() {
        // Given
        val expected = listOf(listOf("Draconic Flight (Wings) (from level 5)"), listOf("Draconic Flight (Wings)"))

        // When
        val actual = listOf(1, 5).map { level -> actionsOf(WINGED, levels(FIGHTER, level)).map { it.label }.filter { it.startsWith("Draconic Flight") } }

        // Then
        assertEquals(expected, actual)
    }
}
