package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private data class Picked(val answer: Option.Id) : Frame

private fun option(id: String, label: String = id.uppercase()) = Option(Option.Id(id), label)

private fun decision(id: String = "d", options: List<Option> = listOf(option("a")), resume: Resume = Resume(::Picked)) =
    Decision(id, ActorId.PLAYER, "Who goes first?", options, resume)

private fun Decision.acceptsEach(vararg answers: String) = answers.associateWith { accepts(Option.Id(it)) }

class DecisionTest {
    // No options and an empty id are refused by the TypeScript DecisionSchema (oracle.ts "decision" rows). Duplicate
    // option ids are a rule the Kotlin design adds: an answer must name one option.
    @Test
    fun refusesADecisionNobodyCouldAnswer() {
        val broken = mapOf<String, () -> Unit>(
            "no options" to { decision(options = emptyList()) },
            "empty id" to { decision(id = "") },
            "blank id" to { decision(id = " ") },
            "first and second share an id" to { decision(options = listOf(option("a"), option("a", "Other"), option("b"))) },
            "first and last share an id" to { decision(options = listOf(option("a"), option("b"), option("a", "Other"))) },
            "the last two share an id" to { decision(options = listOf(option("b"), option("a"), option("a", "Other"))) },
        )
        for ((name, build) in broken) assertFailsWith<IllegalArgumentException>(name) { build() }
    }

    // Labels may repeat: only an id has to lead to one option.
    @Test
    fun twoOptionsMayShareALabel() {
        val asked = decision(options = listOf(option("a", "Wait"), option("b", "Wait")))
        assertEquals(mapOf("a" to true, "b" to true), asked.acceptsEach("a", "b"))
    }

    // step() in engine/run/turn.ts: an answer must be the id of one of the decision's options.
    @Test
    fun acceptsOnlyTheIdOfOneOfItsOptions() {
        val asked = decision(options = listOf(option("a"), option("b"), option("c")))
        assertEquals(
            mapOf("a" to true, "b" to true, "c" to true, "zzz" to false, "A" to false, "a " to false),
            asked.acceptsEach("a", "b", "c", "zzz", "A", "a "),
        )
    }

    // TypeScript adds the answer to the resume frame; here the resume is handed the answer and makes the frame.
    @Test
    fun anAcceptedAnswerBecomesTheResumesFrame() {
        val asked = decision(options = listOf(option("a"), option("b"), option("c")))
        assertEquals<List<Frame>>(
            listOf(Picked(Option.Id("a")), Picked(Option.Id("b")), Picked(Option.Id("c"))),
            listOf("a", "b", "c").map { asked.answered(Option.Id(it)) },
        )
    }

    // step() refuses an answer that is no option before anything runs, so a resume never sees one.
    @Test
    fun anAnswerThatIsNoOptionNeverReachesTheResume() {
        val seen = mutableListOf<Option.Id>()
        val asked = decision(resume = { answer -> seen += answer; Picked(answer) })
        val refused = assertFailsWith<IllegalArgumentException> { asked.answered(Option.Id("zzz")) }
        assertEquals("Decision d has no option \"zzz\"", refused.message)
        assertEquals(emptyList(), seen)
    }

    @Test
    fun keepsItsOptionsWhenTheCallersListChanges() {
        val options = mutableListOf(option("a"), option("b"))
        val asked = decision(options = options)
        options.clear()
        options += option("c")
        assertEquals(listOf("a", "b"), asked.options.map { it.id.value })
        assertEquals(mapOf("a" to true, "b" to true, "c" to false), asked.acceptsEach("a", "b", "c"))
    }
}
