package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_GAZE_OF_TWO_MINDS_TOLD
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_BLADE
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion takes an invocation among those whose content plays more than it tells: offered Gaze of Two Minds told
// only, Eldritch Mind and Pact of the Blade, the second face of its draw is Pact of the Blade.
class CompanionInvocationPolicyTest {
    @Test
    fun `a companion takes an invocation among those whose content plays more than it tells`() {
        // Given
        val offered = listOf(TAKING_GAZE_OF_TWO_MINDS_TOLD, TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_BLADE).map(Pick::Invocation)
        val ahead = PickAhead(Level.of(1), CharacterClass.Choice.Invocations(1, emptyList()), 0, offered, buildOf().built())
        val expected = Pick.Invocation(TAKING_PACT_OF_THE_BLADE)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.policyPick(ahead, WARLOCK, ScriptedDice(listOf(2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion offered only invocations that tell takes any of them`() {
        // Given
        val offered = listOf(TAKING_GAZE_OF_TWO_MINDS_TOLD).map(Pick::Invocation)
        val ahead = PickAhead(Level.of(1), CharacterClass.Choice.Invocations(1, emptyList()), 0, offered, buildOf().built())
        val expected = Pick.Invocation(TAKING_GAZE_OF_TWO_MINDS_TOLD)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.policyPick(ahead, WARLOCK, ScriptedDice(listOf(1)))

        // Then
        assertEquals(expected, actual)
    }
}
