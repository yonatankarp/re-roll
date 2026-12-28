package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.ACTION_SURGE
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.feature.featId
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

/** A feat of [name] granting nothing, which needs [prerequisite] and any one of [requires]. */
private fun aFeatNeeding(name: String, prerequisite: Feat.Prerequisite, vararg requires: ContentId) =
    Feat(featId(name), null, requires = requires.toList(), prerequisite = prerequisite)

// A prerequisite as Grappler's: Level 4+, Strength or Dexterity 13+.
private val GRAPPLERS = Feat.Prerequisite.Checked(Level.of(4), Feat.Prerequisite.Minimum(setOf(Strength, Dexterity), Ability.Score.of(13)), false)

/** A fighter of [count] levels on [base] scores, a human soldier with no increase unless the test says so. */
private fun aFighter(count: Int = 1, base: AbilityScores = abilityScores(), increase: Map<Ability, Int> = emptyMap()) =
    buildOf(base = base, increase = increase, levels = levels(FIGHTER, count)).built()

// A feat is offered only to a character who meets its prerequisite and has one of what it requires, wherever a choice
// offers feats: a fighting style as a class's level asks it, an origin feat as a character is made.
class FeatOffersTest {
    private fun CharacterBuild.stylesOffered(styles: List<Feat>) =
        offered(CharacterClass.Choice.FightingStyle(styles), FIGHTER, level, emptyMap())

    @Test
    fun `a fighting style requiring a feature the fighter has yet to gain is left out, listed in the middle`() {
        // Given
        val surging = aFeatNeeding("surging", Feat.Prerequisite.NONE, ACTION_SURGE.id.content)
        val expected = listOf(DEFENSE, TWO_WEAPON_FIGHTING).map(Pick::FightingStyle)

        // When
        val actual = aFighter(1).stylesOffered(listOf(DEFENSE, surging, TWO_WEAPON_FIGHTING))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style requiring a feature is offered once the fighter has it`() {
        // Given
        val surging = aFeatNeeding("surging", Feat.Prerequisite.NONE, ACTION_SURGE.id.content)
        val expected = listOf(DEFENSE, surging).map(Pick::FightingStyle)

        // When
        val actual = aFighter(2).stylesOffered(listOf(DEFENSE, surging))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a feat requires is met by any one of it, the character's species or a feat it has taken`() {
        // Given
        val ofHumans = aFeatNeeding("of-humans", Feat.Prerequisite.NONE, ELF.id, HUMAN.id)
        val ofSavages = aFeatNeeding("of-savages", Feat.Prerequisite.NONE, SAVAGE_ATTACKER.id.content, ACTION_SURGE.id.content)
        val ofElves = aFeatNeeding("of-elves", Feat.Prerequisite.NONE, ELF.id)
        val expected = listOf(ofHumans, ofSavages).map(OriginPick::OriginFeat)

        // When
        val actual = aFighter(1).offered(OriginChoice.Feat("versatile", listOf(ofHumans, ofElves, ofSavages)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat requiring a species trait that starts at the fifth level is offered only from that level`() {
        // Given
        val largeForm = Feature(featureId("goliath-large-form"), "Large Form", emptyList(), null, emptyList(), starts = Level.of(5))
        val goliath = Species(srdSpecies("goliath"), 35, listOf(largeForm))
        val ofGiants = aFeatNeeding("of-giants", Feat.Prerequisite.NONE, largeForm.id.content)
        val goliaths = listOf(4, 5).map { buildOf(species = goliath, levels = levels(FIGHTER, it)).built() }
        val expected = listOf(false, true)

        // When
        val actual = goliaths.map { it.mayTake(ofGiants) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat whose prerequisite the rules cannot check is never offered`() {
        // Given
        val ofACampaign = aFeatNeeding("of-a-campaign", Feat.Prerequisite.Unchecked)
        val expected = listOf(OriginPick.OriginFeat(DEFENSE))

        // When
        val actual = aFighter(20, abilityScores(20, 20, 20, 20, 20, 20)).offered(OriginChoice.Feat("versatile", listOf(ofACampaign, DEFENSE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style needing level 4 and strength 13 is offered from the fighter's fourth level, not at its third`() {
        // Given
        val wrestling = aFeatNeeding("wrestling-style", GRAPPLERS)
        val fighters = listOf(aFighter(3, abilityScores(strength = 13)), aFighter(4, abilityScores(strength = 13)))
        val expected = listOf(emptyList(), listOf(Pick.FightingStyle(wrestling)))

        // When
        val actual = fighters.map { it.stylesOffered(listOf(wrestling)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background's increase counts toward the score a prerequisite asks`() {
        // Given
        val wrestling = aFeatNeeding("wrestling-style", GRAPPLERS)
        val fighters = listOf(
            aFighter(4, abilityScores(strength = 12)),
            aFighter(4, abilityScores(strength = 12), mapOf(Strength to 1)),
        )
        val expected = listOf(emptyList(), listOf(Pick.FightingStyle(wrestling)))

        // When
        val actual = fighters.map { it.stylesOffered(listOf(wrestling)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spellcasting is met by pact magic and by a casting class taken after the first, never by a fighter alone`() {
        // Given
        val spellRecall = aFeatNeeding("boon-of-spell-recall", Feat.Prerequisite.Checked(Level.of(19), null, true))
        val characters = listOf(
            buildOf(levels = levels(WARLOCK, 19)).built(),
            buildOf(levels = levelsIn(FIGHTER to 18, WIZARD to 1)).built(),
            aFighter(19),
        )
        val expected = listOf(true, true, false)

        // When
        val actual = characters.map { it.mayTake(spellRecall) }

        // Then
        assertEquals(expected, actual)
    }
}
