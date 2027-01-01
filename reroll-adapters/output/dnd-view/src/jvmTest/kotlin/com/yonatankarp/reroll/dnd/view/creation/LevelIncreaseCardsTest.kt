package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// A level's increase drawn with the score it moves: Hollis on the third level of a class whose fourth asks a general
// feat, Strength 16 and Constitution 14, taking Ability Score Improvement.

private val IMPROVING = characterClass(
    "srd52:class/improving-fighter",
    choices = mapOf(Level.of(4) to listOf(CharacterClass.Choice.GeneralFeat(GENERAL_FEATS))),
)

private val HOLLIS_AT_3 = HOLLIS_CHOSEN.withHollis(
    build = buildOf(abilityScores(strength = 16, constitution = 14), levels = levels(IMPROVING, 3)).built(),
)

// The increase of Ability Score Improvement asked [nth] from 0, [answered] given before it, offering Strength and
// Constitution.
private fun theIncrease(nth: Int, vararg answered: CharacterBuild.Answer) = LevelChoice(
    ActorId.PLAYER, listOf(feats(ABILITY_SCORE_IMPROVEMENT)) + answered, Level.of(4),
    CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT), listOf(Ability.Strength, Ability.Constitution).map(Pick::Increase),
    nth,
)

// The label and the line under it of each card the view draws for [choice], asked of the player in [state].
private fun labelsOf(choice: LevelChoice, state: DndState = HOLLIS_AT_3): List<Pair<String, String?>>? =
    THE_VIEW.creation(
        Pending.OfSystem(Decision<DndFrame, DndResume>(choice.key, ActorId.PLAYER, choice.prompt, choice.options, choice)),
        state,
    )?.choices?.map { it.label to it.summary }

class LevelIncreaseCardsTest {
    @Test
    fun `the first increase shows each ability's score and the one it goes to under it`() {
        // Given
        val expected = listOf("+1 Strength" to "16 → 17", "+1 Constitution" to "14 → 15")

        // When
        val actual = labelsOf(theIncrease(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second increase counts the first`() {
        // Given
        val expected = listOf("+1 Strength" to "17 → 18", "+1 Constitution" to "14 → 15")

        // When
        val actual = labelsOf(theIncrease(1, increase(Ability.Strength to 1)))

        // Then
        assertEquals(expected, actual)
    }
}
