package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun option(id: String, label: String = id.uppercase()) = Option(Option.Id(id), label)

private fun decision(
    id: String = "d",
    options: List<Option> = listOf(option("a")),
    resume: Resume<Picked> = Resume(::Picked),
) = Decision(id, ActorId.PLAYER, "Who goes first?", options, resume)

private fun Decision<*, *>.acceptsEach(vararg answers: String) = answers.associateWith { accepts(Option.Id(it)) }

class DecisionTest {
    // A decision needs an id and at least one option. Duplicate option ids are refused too: an answer must name one
    // option.
    @Test
    fun `refuses a decision nobody could answer`() {
        // Given
        val shared = "Decision d has two options with one id"
        val broken = mapOf<String, () -> Decision<Picked, Resume<Picked>>>(
            "no options" to { decision(options = emptyList()) },
            "empty id" to { decision(id = "") },
            "blank id" to { decision(id = " ") },
            "first and second share an id" to
                { decision(options = listOf(option("a"), option("a", "Other"), option("b"))) },
            "first and last share an id" to
                { decision(options = listOf(option("a"), option("b"), option("a", "Other"))) },
            "the last two share an id" to
                { decision(options = listOf(option("b"), option("a"), option("a", "Other"))) },
        )
        val expected = mapOf(
            "no options" to "Decision d needs at least one option",
            "empty id" to "A decision needs an id",
            "blank id" to "A decision needs an id",
            "first and second share an id" to shared,
            "first and last share an id" to shared,
            "the last two share an id" to shared,
        )

        // When
        val actual = broken.mapValues { (_, build) -> assertFailsWith<IllegalArgumentException> { build() }.message }

        // Then
        assertEquals(expected, actual)
    }

    // Labels may repeat: only an id has to lead to one option.
    @Test
    fun `two options may share a label`() {
        // Given
        val options = listOf(option("a", "Wait"), option("b", "Wait"))
        val expected = mapOf("a" to true, "b" to true)

        // When
        val actual = decision(options = options).acceptsEach("a", "b")

        // Then
        assertEquals(expected, actual)
    }

    // An answer must be the id of one of the decision's options.
    @Test
    fun `accepts only the id of one of its options`() {
        // Given
        val asked = decision(options = listOf(option("a"), option("b"), option("c")))
        val expected = mapOf("a" to true, "b" to true, "c" to true, "zzz" to false, "A" to false, "a " to false)

        // When
        val actual = asked.acceptsEach("a", "b", "c", "zzz", "A", "a ")

        // Then
        assertEquals(expected, actual)
    }

    // The resume is handed the answer and makes the frame, which comes back as the resume's own class of frame and
    // not as any frame.
    @Test
    fun `an accepted answer becomes the resumes frame`() {
        // Given
        val asked = decision(options = listOf(option("a"), option("b"), option("c")))
        val expected: List<Picked> = listOf(Picked(Option.Id("a")), Picked(Option.Id("b")), Picked(Option.Id("c")))

        // When
        val actual = listOf("a", "b", "c").map { asked.answered(Option.Id(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // step() refuses an answer that is no option before anything runs, so a resume never sees one.
    @Test
    fun `an answer that is no option never reaches the resume`() {
        // Given
        val seen = mutableListOf<Option.Id>()
        val asked = decision(
            resume = { answer ->
                seen += answer
                Picked(answer)
            },
        )
        val expectedMessage = "Decision d has no option \"zzz\""
        val expectedSeen = emptyList<Option.Id>()

        // When
        val actual = assertFailsWith<IllegalArgumentException> { asked.answered(Option.Id("zzz")) }.message
        val actualSeen = seen.toList()

        // Then
        assertEquals(expectedMessage, actual)
        assertEquals(expectedSeen, actualSeen)
    }

    @Test
    fun `keeps its options when the callers list changes`() {
        // Given
        val options = mutableListOf(option("a"), option("b"))
        val asked = decision(options = options)
        val expectedIds = listOf("a", "b")
        val expectedAccepted = mapOf("a" to true, "b" to true, "c" to false)

        // When
        options.clear()
        options += option("c")
        val actualIds = asked.options.map { it.id.value }
        val actualAccepted = asked.acceptsEach("a", "b", "c")

        // Then
        assertEquals(expectedIds, actualIds)
        assertEquals(expectedAccepted, actualAccepted)
    }

    // Most decisions are answered once and for all; only a system's steps of making something are gone back over.
    @Test
    fun `a decision is a step that can be gone back over only when asked as one`() {
        // Given
        val expected = listOf(false, true, false)

        // When
        val actual = listOf(
            decision(),
            Decision("d", ActorId.PLAYER, "Who goes first?", listOf(option("a")), Resume(::Picked), revisable = true),
            Decision("d", ActorId.PLAYER, "Who goes first?", listOf(option("a")), Resume(::Picked), revisable = false),
        ).map { it.revisable }

        // Then
        assertEquals(expected, actual)
    }
}
