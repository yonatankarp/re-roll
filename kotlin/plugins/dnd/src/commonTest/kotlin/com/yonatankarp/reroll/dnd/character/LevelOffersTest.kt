package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a level's choice offers the character going up to it: the class's subclasses, the spells of its list it can
// cast and doesn't know, or the skills it knows and isn't expert in, its expertise at the same level counted.
class LevelOffersTest {
    @Test
    fun `a subclass choice offers the class's subclasses in the content's order`() {
        // Given
        val twoWays = characterClass("test:class/two-ways", subclasses = listOf(A_KEEN_SUBCLASS, CHAMPION))
        val build = buildOf(levels = listOf(level(twoWays), level(twoWays))).built()
        val expected = listOf(Pick.Subclass(A_KEEN_SUBCLASS), Pick.Subclass(CHAMPION))

        // When
        val actual = build.offered(CharacterClass.Choice.Subclass, twoWays, Level.of(3), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell choice leaves out the spell the character knows, whichever it is`() {
        // Given
        val table = listOf(
            listOf(MAGIC_MISSILE) to listOf(MAGE_ARMOR, SHIELD, SLEEP),
            listOf(SLEEP) to listOf(MAGE_ARMOR, MAGIC_MISSILE, SHIELD),
            listOf(MAGE_ARMOR) to listOf(MAGIC_MISSILE, SHIELD, SLEEP),
            listOf(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR) to emptyList(),
        )
        val expected = table.map { (_, offered) -> offered.map(Pick::LearnedSpell) }

        // When
        val actual = table.map { (known, _) ->
            wizardPregen(1, levelled = known).built()
                .offered(CharacterClass.Choice.Spells(1), WIZARD, Level.of(2), NO_WEAPONS)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell choice offers no cantrip, nor a spell above the highest slot the level gives`() {
        // Given
        val build = buildOf(wizardScores, SAGE, wizardIncrease, listOf(level(WIZARD, skills(Skill.Investigation)))).built()
        val expected = listOf(MAGE_ARMOR, MAGIC_MISSILE, SHIELD, SLEEP).map(Pick::LearnedSpell)

        // When
        val actual = build.offered(CharacterClass.Choice.Spells(1), WIZARD, Level.of(2), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell choice at a level with second level slots offers its list's second level spells among the first's`() {
        // Given
        val build = wizardPregen(2, levelled = listOf(SLEEP)).built()
        val expected = listOf(ACID_ARROW, MAGE_ARMOR, MAGIC_MISSILE, SHIELD).map(Pick::LearnedSpell)

        // When
        val actual = build.offered(CharacterClass.Choice.Spells(1), WIZARD, Level.of(3), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell choice of a class with no slot at the level offers nothing`() {
        // Given
        val slotless = characterClass("test:class/slotless", spellList = listOf(FIRE_BOLT, MAGIC_MISSILE))
        val build = buildOf(levels = listOf(level(slotless))).built()
        val expected = emptyList<Pick>()

        // When
        val actual = build.offered(CharacterClass.Choice.Spells(1), slotless, Level.of(2), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scholar offers the studies the wizard is proficient in, in the choice's order`() {
        // Given
        val expected = listOf(Skill.Arcana, Skill.History, Skill.Investigation).map(Pick::Expertise)

        // When
        val actual = wizardPregen(1).built().goingUpIn(WIZARD).offered(SCHOLAR, WIZARD, Level.of(2), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scholar leaves out a study the wizard is already expert in`() {
        // Given
        val expert = buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevel.with(expertise(Skill.Arcana))))
            .built()
        val expected = listOf(Skill.History, Skill.Investigation).map(Pick::Expertise)

        // When
        val actual = expert.goingUpIn(WIZARD).offered(SCHOLAR, WIZARD, Level.of(2), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's second expertise leaves out its first, offered last`() {
        // Given
        val expected = listOf(
            Skill.Acrobatics, Skill.Deception, Skill.Investigation, Skill.Perception, Skill.SleightOfHand,
        ).map(Pick::Expertise)

        // When
        val actual = aCriminalRogueExpertIn(Skill.Stealth).offered(ROGUE_EXPERTISE, ROGUE, Level.of(1), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's second expertise leaves out its first, offered in the middle`() {
        // Given
        val expected = listOf(
            Skill.Acrobatics, Skill.Deception, Skill.Investigation, Skill.SleightOfHand, Skill.Stealth,
        ).map(Pick::Expertise)

        // When
        val actual = aCriminalRogueExpertIn(Skill.Perception).offered(ROGUE_EXPERTISE, ROGUE, Level.of(1), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's second expertise leaves out its first, offered first`() {
        // Given
        val expected = listOf(
            Skill.Deception, Skill.Investigation, Skill.Perception, Skill.SleightOfHand, Skill.Stealth,
        ).map(Pick::Expertise)

        // When
        val actual = aCriminalRogueExpertIn(Skill.Acrobatics).offered(ROGUE_EXPERTISE, ROGUE, Level.of(1), NO_WEAPONS)

        // Then
        assertEquals(expected, actual)
    }
}

/** The build as it goes up a level in [characterClass], nothing answered there yet. */
private fun CharacterBuild.goingUpIn(characterClass: CharacterClass) =
    then(CharacterBuild.LevelEntry(characterClass, emptyList())).built()

private val NO_WEAPONS = emptyMap<ContentId, Weapon>()

private fun CharacterBuild.LevelEntry.with(answer: CharacterBuild.Answer) =
    CharacterBuild.LevelEntry(characterClass, answers + answer)

/** The rogue's first level Expertise choice. */
private val ROGUE_EXPERTISE = ROGUE.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.Expertise>().single()

/**
 * A criminal rogue making its first level, its four skills taken and its first expertise in [skill]: proficient in
 * Acrobatics, Deception, Investigation, Perception, Sleight of Hand and Stealth.
 */
private fun aCriminalRogueExpertIn(skill: Skill) = buildOf(
    abilityScores(8, 15, 14, 10, 13, 12), CRIMINAL, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1),
    listOf(
        level(
            ROGUE, skills(Skill.Perception), skills(Skill.Acrobatics), skills(Skill.Deception),
            skills(Skill.Investigation), expertise(skill),
        ),
    ),
).built()
