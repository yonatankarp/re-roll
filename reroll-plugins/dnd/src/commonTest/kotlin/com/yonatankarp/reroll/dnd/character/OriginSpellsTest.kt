package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featId
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The spells an invented people's traits keep prepared: Fire Bolt from the start, and Bless of a trait that starts at
// character level 3, which are its origin spells only once the character has the trait. A class's feature of the same
// kind gives none.
class OriginSpellsTest {
    private val spark = Feature(featureId("emberkin-spark"), "Spark", listOf(Passive.PreparedSpells(listOf(FIRE_BOLT))), null, emptyList())

    private val blessing = Feature(
        featureId("emberkin-blessing"), "Blessing", listOf(Passive.PreparedSpells(listOf(BLESS))), null, emptyList(), starts = Level.of(3),
    )

    private val emberkin = Species(srdSpecies("emberkin"), 30, listOf(spark, blessing))

    private fun anEmberkinOf(levels: List<CharacterBuild.LevelEntry>): CharacterBuild =
        buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = levels, species = emberkin).built()

    @Test
    fun `a trait's spell is an origin spell from the level the trait starts at, not before`() {
        // Given
        val expected = mapOf(1 to setOf(FIRE_BOLT.id), 2 to setOf(FIRE_BOLT.id), 3 to setOf(FIRE_BOLT.id, BLESS.id))

        // When
        val actual = expected.mapValues { (level, _) -> anEmberkinOf(levels(FIGHTER, level)).originSpells }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level a trait starts at is the character's, its classes' levels together`() {
        // Given
        val expected = setOf(FIRE_BOLT.id, BLESS.id)

        // When
        val actual = anEmberkinOf(levelsIn(FIGHTER to 2, ROGUE to 1)).originSpells

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells a cleric's domain keeps prepared are none of its origin's`() {
        // Given
        val expected = emptySet<Spell.Id>()

        // When
        val actual = clericPregen(3, domain = LIFE_DOMAIN).built().originSpells

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell its background's feat keeps prepared is none of its origin's`() {
        // Given: an invented background whose feat keeps Fire Bolt prepared
        val kindling = Feat(featId("kindling"), Feature(featureId("kindling"), "Kindling", listOf(Passive.PreparedSpells(listOf(FIRE_BOLT))), null, emptyList()))
        val stoker = Background(requireNotNull(ContentId.parse("test:background/stoker")), SOLDIER.abilities, SOLDIER.skills, kindling)
        val expected = emptySet<Spell.Id>()

        // When
        val actual = buildOf(background = stoker).built().originSpells

        // Then
        assertEquals(expected, actual)
    }
}
