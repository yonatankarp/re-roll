package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.said
import com.yonatankarp.reroll.blackbox.fixtures.scene
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// A screen in words where the scene the party is in has no text.
class QuietScreenTest {
    private fun aQuietScreen(choices: List<Option> = emptyList(), ended: EndReason? = null, ending: String? = null) = Screen(
        scene = "", told = emptyList(), decision = null, actor = null, prompt = "".takeIf { ended == null }, choices = choices,
        ended = ended, log = emptyList(), details = emptyMap(), party = emptyList(), playerDied = false, endsEarly = emptySet(),
        ending = ending, card = null, combat = null,
    )

    @Test
    fun `a scene with no text is its choices alone with no empty line`() {
        // Given
        val expected = "  1. Go in"

        // When
        val actual = aQuietScreen(choices = listOf(Option(Option.Id("0"), "Go in"))).text()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending with neither text nor choices is told as the end`() {
        // Given
        val expected = "\nThe end: Garden (ending)."

        // When
        val actual = aQuietScreen(ended = EndReason.Ending, ending = "Garden").text()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prompt is shown under what was told in the same step`() {
        // Given
        val screen = aQuietScreen(choices = listOf(Option(Option.Id("0"), "Pay")))
            .copy(prompt = "At what cost?", log = listOf(scene("The gate shuts."), said("The wolf lunges.")))
        val expected = "\nThe gate shuts.\n\n  The wolf lunges.\n\nAt what cost?\n  1. Pay"

        // When
        val actual = screen.text()

        // Then
        assertEquals(expected, actual)
    }
}
