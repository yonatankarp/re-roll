package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a feat's increase is put to the player: which of its increases it is, its key under the feat it belongs to,
// and each ability offered as plus one.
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

// Ability Score Improvement's increase [nth] from 0, asked once the feat was taken and Strength raised by each before it.
private fun askedAt(choice: CharacterClass.Choice, picks: List<Pick>, nth: Int = 0) = LevelChoice(
    ActorId.PLAYER, listOf(feats(ABILITY_SCORE_IMPROVEMENT)) + List(nth) { increase(Ability.Strength to 1) }, Level.of(2), choice, picks, nth,
)
