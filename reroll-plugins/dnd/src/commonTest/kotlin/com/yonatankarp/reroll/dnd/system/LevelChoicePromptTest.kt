package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.MAGICIAN_CANTRIP
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.TOME_CANTRIPS
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.DIVINE_ORDER
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.feature.THAUMATURGE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a level's pick is put to the player: its prompt, which counts the picks of a choice that asks more than one,
// the key it is told apart by, and each option.
class LevelChoicePromptTest {
    private val fourSkills = CharacterClass.Choice.Skills(4, listOf(Skill.Arcana, Skill.History))

    @Test
    fun `the second of four skills says which it is`() {
        // Given
        val expected = "Choose a skill (2 of 4)."

        // When
        val actual = askedAt(fourSkills, listOf(Pick.Proficiency(Skill.Arcana)), nth = 1).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of one pick says nothing of a count`() {
        // Given
        val expected = "Choose an option for Divine Order."

        // When
        val actual = askedAt(CharacterClass.Choice.Variant(DIVINE_ORDER), listOf(Pick.Variant(PROTECTOR))).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the key tells the second pick of a choice from its first`() {
        // Given
        val expected = "dnd5.5e:build:player:2:skills-1"

        // When
        val actual = askedAt(fourSkills, listOf(Pick.Proficiency(Skill.Arcana)), nth = 1).key

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mastery offers each weapon under its content id`() {
        // Given
        val expected = listOf(Option(Option.Id("srd52:item/rapier"), "srd52:item/rapier"))

        // When
        val actual = askedAt(CharacterClass.Choice.WeaponMastery(2), listOf(Pick.Mastery(srdItem("rapier")))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style offers each feat under its id with its feature's name`() {
        // Given
        val expected = listOf(
            Option(Option.Id("srd52:feat/defense"), "Defense"),
            Option(Option.Id("srd52:feat/two-weapon-fighting"), "Two-Weapon Fighting"),
        )
        val styles = listOf(DEFENSE, TWO_WEAPON_FIGHTING)

        // When
        val actual = askedAt(CharacterClass.Choice.FightingStyle(styles), styles.map(Pick::FightingStyle)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a variant is offered by its id under its name`() {
        // Given
        val expected = listOf(Option(Option.Id("thaumaturge"), "Thaumaturge"))

        // When
        val actual = askedAt(CharacterClass.Choice.Variant(DIVINE_ORDER), listOf(Pick.Variant(THAUMATURGE))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip is offered by its id alone, with no level`() {
        // Given
        val expected = listOf(Option(Option.Id("srd52:spell/fire-bolt"), "srd52:spell/fire-bolt"))

        // When
        val actual = askedAt(CharacterClass.Choice.Cantrips(3), listOf(Pick.LearnedSpell(FIRE_BOLT))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip the rules don't cast is offered marked for the story only`() {
        // Given
        val expected = listOf(Option(Option.Id("srd52:spell/mage-hand"), "srd52:spell/mage-hand (story only)"))

        // When
        val actual = askedAt(CharacterClass.Choice.Cantrips(1), listOf(Pick.LearnedSpell(MAGE_HAND))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation is asked for as an option`() {
        // Given
        val expected = "Choose an option."

        // When
        val actual = askedAt(CharacterClass.Choice.Invocations(1, emptyList()), listOf(Pick.Invocation(TAKING_ELDRITCH_MIND))).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation is offered under its feature's id, named for it`() {
        // Given
        val expected = listOf(Option(Option.Id("srd52:feature/warlock-pact-of-the-tome"), "Pact of the Tome"))

        // When
        val actual = askedAt(CharacterClass.Choice.Invocations(1, emptyList()), listOf(Pick.Invocation(TAKING_PACT_OF_THE_TOME))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation whose taking plays nothing is offered marked for the story only`() {
        // Given
        val expected = listOf(Option(Option.Id("srd52:feature/warlock-eldritch-mind"), "Eldritch Mind (story only)"))

        // When
        val actual = askedAt(CharacterClass.Choice.Invocations(1, emptyList()), listOf(Pick.Invocation(TAKING_ELDRITCH_MIND))).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the magician's cantrip is told apart from the level's own cantrips by its key`() {
        // Given
        val expected = "dnd5.5e:build:player:2:variant:srd52:feature/primal-order:magician-cantrip-0"

        // When
        val actual = askedAt(MAGICIAN_CANTRIP, listOf(Pick.LearnedSpell(FIRE_BOLT))).key

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class's fighting style is told apart by its own key`() {
        // Given
        val expected = "dnd5.5e:build:player:2:fighting-style-0"
        val styles = listOf(DEFENSE, TWO_WEAPON_FIGHTING)

        // When
        val actual = askedAt(CharacterClass.Choice.FightingStyle(styles), styles.map(Pick::FightingStyle)).key

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style a variant asks for is told apart by its variant's key`() {
        // Given
        val expected = "dnd5.5e:build:player:2:variant:srd52:feature/paladin-fighting-style:feat-fighting-style-0"
        val styles = listOf(DEFENSE, TWO_WEAPON_FIGHTING)
        val asked = CharacterClass.Choice.FightingStyle(styles, "variant:srd52:feature/paladin-fighting-style:feat-fighting-style")

        // When
        val actual = askedAt(asked, styles.map(Pick::FightingStyle)).key

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the book of shadows' cantrips are asked for as cantrips`() {
        // Given
        val expected = "Choose a cantrip (1 of 3)."

        // When
        val actual = askedAt(TOME_CANTRIPS, listOf(Pick.LearnedSpell(FIRE_BOLT))).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells of a feature's list with a level among them are asked for as spells`() {
        // Given
        val rituals = CharacterClass.Choice.SpellsFrom("eldritch-invocations:srd52:feature/warlock-pact-of-the-tome-tome-rituals", 2, listOf(THAUMATURGY, BLESS))
        val expected = "Choose a spell (1 of 2)."

        // When
        val actual = askedAt(rituals, listOf(Pick.LearnedSpell(BLESS))).prompt

        // Then
        assertEquals(expected, actual)
    }
}

class LevelIncreasePromptTest {
    private val increase = CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT)

    @Test
    fun `the second increase of ability score improvement says which it is`() {
        // Given
        val expected = "Choose an ability to increase by 1 (2 of 2)."

        // When
        val actual = askedAt(increase, listOf(Pick.Increase(Ability.Strength)), nth = 1).prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the key tells an increase by the feat it belongs to`() {
        // Given
        val expected = "dnd5.5e:build:player:2:increase:srd52:feat/ability-score-improvement-1"

        // When
        val actual = askedAt(increase, listOf(Pick.Increase(Ability.Strength)), nth = 1).key

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase is offered as plus one to its ability`() {
        // Given
        val expected = listOf(Option(Option.Id("dexterity"), "+1 Dexterity"))

        // When
        val actual = askedAt(increase, listOf(Pick.Increase(Ability.Dexterity))).options

        // Then
        assertEquals(expected, actual)
    }
}

private fun askedAt(choice: CharacterClass.Choice, picks: List<Pick>, nth: Int = 0) =
    LevelChoice(ActorId.PLAYER, emptyList(), Level.of(2), choice, picks, nth)
