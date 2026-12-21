package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.A_KEEN_SUBCLASS
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A level's choice asked again of the same state is the same decision, so a replay of the same run compares equal; so
// is the step of the level with the same answers. The wizard pregen going up to level 2.
class LevelChoiceSamenessTest {
    @Test
    fun `the wizard's level choice asked twice is the same decision`() {
        // Given
        val expected = aPartyOf(thePlayerAsPregen(SRD_WIZARD)).playingOut(DndFrame.AdvanceParty).asked
        val expectedHash = expected.hashCode()

        // When
        val actual = aPartyOf(thePlayerAsPregen(SRD_WIZARD)).playingOut(DndFrame.AdvanceParty).asked
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the step of a level with the same answers is the same step`() {
        // Given
        val expected = DndFrame.BuildStep(ActorId.PLAYER, listOf(expertise(Skill.Arcana), spells(SLEEP)))
        val expectedHash = expected.hashCode()

        // When
        val actual = DndFrame.BuildStep(ActorId.PLAYER, listOf(expertise(Skill.Arcana), spells(SLEEP)))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the step of a level with another answer is not the same`() {
        // Given
        val expected = DndFrame.BuildStep(ActorId.PLAYER, listOf(expertise(Skill.Arcana), spells(SLEEP)))

        // When
        val actual = DndFrame.BuildStep(ActorId.PLAYER, listOf(expertise(Skill.Arcana), spells(MAGIC_MISSILE)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the step of a level with another subclass is not the same`() {
        // Given
        val expected = DndFrame.BuildStep(ActorId.PLAYER, listOf(subclass(CHAMPION)))

        // When
        val actual = DndFrame.BuildStep(ActorId.PLAYER, listOf(subclass(A_KEEN_SUBCLASS)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a fighting style asked under another key is not the same`() {
        // Given
        val styles = listOf(DEFENSE, TWO_WEAPON_FIGHTING)
        val expected = LevelChoice(
            ActorId.PLAYER, emptyList(), Level.of(2), CharacterClass.Choice.FightingStyle(styles), styles.map(Pick::FightingStyle),
        )

        // When
        val actual = LevelChoice(
            ActorId.PLAYER, emptyList(), Level.of(2),
            CharacterClass.Choice.FightingStyle(styles, "variant:srd52:feature/paladin-fighting-style:feat-fighting-style"),
            styles.map(Pick::FightingStyle),
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a choice of skills asked under another id is not the same`() {
        // Given
        val picks = listOf(Pick.Proficiency(Skill.Athletics))
        val expected = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(3), CharacterClass.Choice.Skills(1, listOf(Skill.Athletics)), picks)

        // When
        val actual = LevelChoice(
            ActorId.PLAYER, emptyList(), Level.of(3), CharacterClass.Choice.Skills(1, listOf(Skill.Athletics), "primal-knowledge"), picks,
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a spell choice offering another spell is not the same`() {
        // Given
        val expected = aSpellChoiceOffering(SLEEP)

        // When
        val actual = aSpellChoiceOffering(MAGIC_MISSILE)

        // Then
        assertNotEquals(expected, actual)
    }
}

private fun aSpellChoiceOffering(spell: Spell) =
    LevelChoice(ActorId.PLAYER, emptyList(), Level.of(2), CharacterClass.Choice.Spells(1), listOf(Pick.LearnedSpell(spell)))
