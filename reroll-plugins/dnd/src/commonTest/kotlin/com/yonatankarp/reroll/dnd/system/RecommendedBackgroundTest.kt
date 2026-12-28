package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_WIZARD
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import kotlin.test.Test
import kotlin.test.assertEquals

// The background a new hero starts with: the one that raises what its class needs most, and for a caster one whose
// feat teaches spells.
class RecommendedBackgroundTest {
    /** The soldier's abilities and skills with no feat. */
    private val featless = Background(
        srdBackground("featless"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics), null,
    )

    /** The soldier again, under another id. */
    private val twin = Background(
        srdBackground("twin"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics), SAVAGE_ATTACKER,
    )

    /** Strength, Dexterity and Wisdom, with a feat that teaches spells. */
    private val scholar = Background(
        srdBackground("scholar"), setOf(Strength, Dexterity, Wisdom), setOf(Skill.Arcana), MAGIC_INITIATE_WIZARD,
    )

    @Test
    fun `how high each ability stands in the class's priority counts squared, so its first ability outweighs two middling`() {
        // Given
        val steady = Background(
            srdBackground("steady"), setOf(Constitution, Wisdom, Charisma), setOf(Skill.Athletics), SAVAGE_ATTACKER,
        )
        val bold = Background(
            srdBackground("bold"), setOf(Strength, Charisma, Intelligence), setOf(Skill.Athletics), SAVAGE_ATTACKER,
        )
        val expected = bold

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(steady, bold)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue is recommended the criminal, which raises its dexterity and constitution`() {
        // Given
        val expected = CRIMINAL

        // When
        val actual = aRulebookMakingHeroes().recommendedBackground(ROGUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard is recommended the sage, whose feat teaches spells, over the criminal that raises more it needs`() {
        // Given
        val expected = SAGE

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(CRIMINAL, SAGE)).recommendedBackground(WIZARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter casts no spells, so a feat that teaches them adds nothing`() {
        // Given
        val expected = SOLDIER

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(scholar, SOLDIER)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric with neither background raising wisdom is recommended the criminal, raising constitution most`() {
        // Given
        val expected = CRIMINAL

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(CRIMINAL, SOLDIER)).recommendedBackground(CLERIC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that gives no feat is never recommended, even listed first and worth as much`() {
        // Given
        val expected = SOLDIER

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(featless, SOLDIER)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background whose increase goes to any ability is worth the three a fighter needs most, so the soldier listed first stays`() {
        // Given
        val wanderer = Background(srdBackground("wanderer"), Ability.entries.toSet(), setOf(Skill.Athletics), SAVAGE_ATTACKER)
        val expected = SOLDIER

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(SOLDIER, wanderer)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that asks for an origin feat is recommended as one that gives one is`() {
        // Given
        val asking = Background(
            srdBackground("asking"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics), null,
            choices = listOf(OriginChoice.Feat("feat", listOf(SAVAGE_ATTACKER))),
        )
        val expected = asking

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(featless, asking)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that asks only for skills gives no feat, so the one that gives a feat is recommended`() {
        // Given
        val skilful = Background(
            srdBackground("skilful"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics), null,
            choices = listOf(OriginChoice.Skills("skills", 1, listOf(Skill.Survival, Skill.Stealth))),
        )
        val expected = SAGE

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(skilful, SAGE)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of backgrounds worth the same the first listed is recommended`() {
        // Given
        val expected = twin

        // When
        val actual = aRulebookMakingHeroes(backgrounds = listOf(twin, SOLDIER)).recommendedBackground(FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero built from nothing starts as the first class when the content has no fighter`() {
        // Given
        val expected = CLERIC

        // When
        val actual = aRulebookMakingHeroes(classes = listOf(CLERIC, ROGUE, WIZARD)).firstClass()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero built from nothing starts as the fighter wherever the content lists it`() {
        // Given
        val expected = FIGHTER

        // When
        val actual = aRulebookMakingHeroes(classes = listOf(CLERIC, ROGUE, WIZARD, FIGHTER)).firstClass()

        // Then
        assertEquals(expected, actual)
    }
}
