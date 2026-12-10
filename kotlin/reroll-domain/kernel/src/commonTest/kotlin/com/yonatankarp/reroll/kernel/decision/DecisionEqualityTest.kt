package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private val ASH = ActorId("ash")
private val FIRST = Option(Option.Id("first"), "Go first")
private val LAST = Option(Option.Id("last"), "Go last")

private fun whoGoesFirst(
    id: String = "order",
    actor: ActorId = ASH,
    prompt: String = "Who goes first?",
    options: List<Option> = listOf(FIRST, LAST),
    resume: Turn = Turn(1),
    revisable: Boolean = false,
) = Decision(id, actor, prompt, options, resume, revisable)

class DecisionEqualityTest {
    // Built twice from equal parts: a run waiting on one waits on the same as a run waiting on the other.
    @Test
    fun `two decisions that ask the same of the same actor are the same decision`() {
        // Given
        val expected = whoGoesFirst()

        // When
        val actual = whoGoesFirst()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision differs from one that asks anything else or of anyone else`() {
        // Given
        val asked = whoGoesFirst()
        val others = mapOf(
            "another id" to whoGoesFirst(id = "order-2"),
            "another actor" to whoGoesFirst(actor = ActorId.PLAYER),
            "another prompt" to whoGoesFirst(prompt = "Who goes last?"),
            "the options the other way round" to whoGoesFirst(options = listOf(LAST, FIRST)),
            "an option fewer" to whoGoesFirst(options = listOf(FIRST)),
            "another round to settle" to whoGoesFirst(resume = Turn(2)),
            "a step that can be gone back over" to whoGoesFirst(revisable = true),
        )
        val expected = others.mapValues { false }

        // When
        val actual = others.mapValues { (_, other) -> other == asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking for the same decision twice is the same ask`() {
        // Given
        val expected = Next.Ask(whoGoesFirst())

        // When
        val actual = Next.Ask(whoGoesFirst())

        // Then
        assertEquals(expected, actual)
    }
}
