package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_GAZE_OF_TWO_MINDS_TOLD
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CHILL_TOUCH
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import kotlin.test.Test
import kotlin.test.assertEquals

// The pick a new hero starts on, wherever the one recommended stands among those offered.
class RecommendedPickTest {
    /** The spellcasting ability a soldier fighter with [base] scores is recommended among Intelligence, Wisdom, Charisma. */
    private fun spellAbilityRecommendedWith(base: AbilityScores): OriginPick {
        val mental = listOf(Intelligence, Wisdom, Charisma)
        val ahead = Walked.Ahead(
            OriginChoice.SpellAbility("spellcasting", mental), 0, mental.map(OriginPick::SpellAbility),
            buildOf(base, SOLDIER, mapOf(Strength to 2, Dexterity to 1)).built(),
        )
        return recommendedOrigin(ahead, FIGHTER)
    }

    @Test
    fun `a species' spells are cast with intelligence when it is the highest, listed first`() {
        // Given
        val expected = OriginPick.SpellAbility(Intelligence)

        // When
        val actual = spellAbilityRecommendedWith(scoresOf("10/10/10/15/12/10"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species' spells are cast with charisma when it is the highest, listed last`() {
        // Given
        val expected = OriginPick.SpellAbility(Charisma)

        // When
        val actual = spellAbilityRecommendedWith(scoresOf("10/10/10/8/10/15"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of intelligence and wisdom equally high, the first listed is recommended`() {
        // Given
        val expected = OriginPick.SpellAbility(Intelligence)

        // When
        val actual = spellAbilityRecommendedWith(scoresOf("10/10/10/13/13/10"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of wisdom and charisma equally high, the first listed is recommended`() {
        // Given
        val expected = OriginPick.SpellAbility(Wisdom)

        // When
        val actual = spellAbilityRecommendedWith(scoresOf("10/10/10/10/14/14"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Defense is the fighting style recommended even offered after Two-Weapon Fighting`() {
        // Given
        val styles = CharacterClass.Choice.FightingStyle(listOf(TWO_WEAPON_FIGHTING, DEFENSE))
        val ahead = PickAhead(
            Level.of(1), styles, 0, listOf(Pick.FightingStyle(TWO_WEAPON_FIGHTING), Pick.FightingStyle(DEFENSE)),
            buildOf().built(),
        )
        val expected = Pick.FightingStyle(DEFENSE)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.recommended(ahead, FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new hero starts on an invocation whose content plays more than it tells`() {
        // Given
        val offered = listOf(TAKING_GAZE_OF_TWO_MINDS_TOLD, TAKING_ELDRITCH_MIND).map(Pick::Invocation)
        val ahead = PickAhead(Level.of(1), CharacterClass.Choice.Invocations(1, emptyList()), 0, offered, buildOf().built())
        val expected = Pick.Invocation(TAKING_ELDRITCH_MIND)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.recommended(ahead, WARLOCK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip that acts is recommended over one that only tells, even one a newcomer gets more from`() {
        // Given
        val offered = listOf(MAGE_HAND, CHILL_TOUCH).map(Pick::LearnedSpell)
        val ahead = PickAhead(Level.of(1), CharacterClass.Choice.Cantrips(2), 0, offered, buildOf().built())
        val expected = Pick.LearnedSpell(CHILL_TOUCH)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.recommended(ahead, WARLOCK)

        // Then
        assertEquals(expected, actual)
    }
}
