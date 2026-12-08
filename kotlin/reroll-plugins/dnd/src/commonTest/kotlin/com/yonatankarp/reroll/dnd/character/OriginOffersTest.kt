package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_CLERIC
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_DRUID
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_WIZARD
import com.yonatankarp.reroll.dnd.feature.ORIGIN_FEATS
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.SKILLED
import kotlin.test.Test
import kotlin.test.assertEquals

// What a species' or an origin feat's choice offers a fighter of level 1 as it is made, its earlier picks counted.
class OriginOffersTest {
    private val versatile = OriginChoice.Feat("versatile", ORIGIN_FEATS)

    private fun aFighter(background: Background, species: Species = HUMAN, vararg answers: CharacterBuild.Answer) =
        buildOf(background = background, levels = listOf(level(FIGHTER, *answers)), species = species).built()

    @Test
    fun `versatile offers every origin feat but the criminal's own Alert, listed first`() {
        // Given
        val criminal = aFighter(CRIMINAL)
        val expected = listOf(MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, MAGIC_INITIATE_WIZARD, SAVAGE_ATTACKER, SKILLED)
            .map(OriginPick::OriginFeat)

        // When
        val actual = criminal.offered(versatile)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `versatile offers every origin feat but the sage's own version of Magic Initiate, listed in the middle`() {
        // Given
        val sage = aFighter(SAGE)
        val expected = listOf(ALERT, MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, SAVAGE_ATTACKER, SKILLED)
            .map(OriginPick::OriginFeat)

        // When
        val actual = sage.offered(versatile)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `versatile offers every origin feat but the soldier's own Savage Attacker, listed next to last`() {
        // Given
        val soldier = aFighter(SOLDIER)
        val expected = listOf(ALERT, MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, MAGIC_INITIATE_WIZARD, SKILLED)
            .map(OriginPick::OriginFeat)

        // When
        val actual = soldier.offered(versatile)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `versatile leaves out a feat taken at an earlier pick as well as the background's`() {
        // Given
        val criminal = aFighter(CRIMINAL, HUMAN, feats(SAVAGE_ATTACKER))
        val expected = listOf(MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, MAGIC_INITIATE_WIZARD, SKILLED)
            .map(OriginPick::OriginFeat)

        // When
        val actual = criminal.offered(versatile)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `skillful offers every skill but the background's and those its class took`() {
        // Given
        val soldier = aFighter(SOLDIER, HUMAN, skills(Skill.Perception), skills(Skill.Survival))
        val expected = listOf(
            Skill.Acrobatics, Skill.AnimalHandling, Skill.Arcana, Skill.Deception, Skill.History, Skill.Insight,
            Skill.Investigation, Skill.Medicine, Skill.Nature, Skill.Performance, Skill.Persuasion, Skill.Religion,
            Skill.SleightOfHand, Skill.Stealth,
        ).map(OriginPick::Proficiency)

        // When
        val actual = soldier.offered(OriginChoice.Skills("skillful", 1, Skill.entries))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keen senses offers only the one of its three skills an acolyte who took Perception lacks`() {
        // Given
        val acolyte = aFighter(ACOLYTE, ELF, skills(Skill.Perception))
        val expected = listOf(OriginPick.Proficiency(Skill.Survival))

        // When
        val actual = acolyte.offered(OriginChoice.Skills("keen-senses", 1, listOf(Skill.Insight, Skill.Perception, Skill.Survival)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lineage already picked, the first, is not offered again`() {
        // Given
        val drow = aFighter(SOLDIER, ELF, lineage(DROW))
        val expected = listOf(HIGH_ELF, WOOD_ELF).map(OriginPick::Lineage)

        // When
        val actual = drow.offered(OriginChoice.Lineage("elven-lineage", listOf(DROW, HIGH_ELF, WOOD_ELF)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lineage already picked, the middle one, is not offered again`() {
        // Given
        val highElf = aFighter(SOLDIER, ELF, lineage(HIGH_ELF))
        val expected = listOf(DROW, WOOD_ELF).map(OriginPick::Lineage)

        // When
        val actual = highElf.offered(OriginChoice.Lineage("elven-lineage", listOf(DROW, HIGH_ELF, WOOD_ELF)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lineage already picked, the last, is not offered again`() {
        // Given
        val woodElf = aFighter(SOLDIER, ELF, lineage(WOOD_ELF))
        val expected = listOf(DROW, HIGH_ELF).map(OriginPick::Lineage)

        // When
        val actual = woodElf.offered(OriginChoice.Lineage("elven-lineage", listOf(DROW, HIGH_ELF, WOOD_ELF)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell ability is offered among every ability the choice lists`() {
        // Given
        val elf = aFighter(SOLDIER, ELF)
        val expected = listOf(Intelligence, Wisdom, Charisma).map(OriginPick::SpellAbility)

        // When
        val actual = elf.offered(OriginChoice.SpellAbility("spellcasting", listOf(Intelligence, Wisdom, Charisma)))

        // Then
        assertEquals(expected, actual)
    }
}
