package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.json.fixtures.eventKindsIn
import com.yonatankarp.reroll.json.fixtures.everyKind
import com.yonatankarp.reroll.json.fixtures.frameKindsIn
import com.yonatankarp.reroll.json.fixtures.inputKindsIn
import com.yonatankarp.reroll.json.fixtures.kindsOf
import com.yonatankarp.reroll.json.fixtures.storyEffectKindsIn
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// The save holding every kind holds each kind of input, event, step and story effect there is, so a kind added to the
// run, the story or what a rule system tells is written in the golden before any player's save holds it.
class EveryKindSampledTest {
    @Test
    fun `the save holding every kind logs every kind of input`() {
        // Given
        val expected = kindsOf(Input::class.java)

        // When
        val actual = inputKindsIn(everyKind)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save holding every kind logs every kind of event the run the story and a rule system tell`() {
        // Given
        val expected = kindsOf(
            Happened::class.java, RunEvent::class.java, StoryEvent::class.java, Occurrence::class.java, NarrativeEvent::class.java,
        )

        // When
        val actual = eventKindsIn(everyKind)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save holding every kind stacks every kind of step`() {
        // Given
        val expected = kindsOf(Stacked::class.java, StoryFrame::class.java)

        // When
        val actual = frameKindsIn(everyKind)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save holding every kind makes every kind of story effect`() {
        // Given
        val expected = kindsOf(StoryEffect::class.java)

        // When
        val actual = storyEffectKindsIn(everyKind)

        // Then
        assertEquals(expected, actual)
    }
}
