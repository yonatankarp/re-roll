package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.LANDS
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Input
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

// A case recorded at the gate: its head and a step a line, a refusal written with its step, and a bot's answer
// refused when it waits on another decision or is not on screen.
class RecorderTest {
    private fun aCase(answered: ListedCase.Answered) =
        ListedCase("d6", LANDS, "road", "A", "Down the road.", "gate-1", settings = null, answered)

    private fun recordedWith(answers: List<Input.Answer>, case: ListedCase = aCase(ListedCase.Answered.ByTheBot(smart = false))): Recorded =
        Recorder({ aBlackBox(Opening(theGate())) }, { _, _ -> BotAnswers.Given(answers) }).record(case, "abc123")

    private fun Recorded.lines(): List<String> = when (this) {
        is Recorded.Case -> text.lines()
        is Recorded.Failed -> listOf(said)
    }

    @Test
    fun `a case is written with its head then each step on a line of its own`() {
        // Given
        val expected = listOf(
            "{", "  \"contract\": \"blackbox/1\",", "  \"recordedAt\": \"abc123\",", "  \"pack\": \"d6\",", "  \"adventure\": \"lands\",",
            "  \"name\": \"road\",", "  \"milestone\": \"A\",", "  \"purpose\": \"Down the road.\",", "  \"steps\": [",
        )

        // When
        val actual = recordedWith(listOf(Input.Answer("scene:gate", Option.Id("0")))).lines().take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the start and each answer of the bot is a step with the answer by its id`() {
        // Given
        val expected = listOf(
            """    {"command":{"start":{"adventure":"lands","seed":"gate-1"}},"screen":""",
            """    {"command":"0","screen":""",
            """    {"command":"on","screen":""",
            "  ]", "}", "",
        )

        // When
        val lines = recordedWith(listOf(Input.Answer("scene:gate", Option.Id("0")), Input.Answer("scene:road", Option.Id("on")))).lines()
        val actual = lines.drop(9).map { it.substringBefore("{\"scene\"") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command refused is written with its refusal before its screen`() {
        // Given
        val expected = """    {"command":"nowhere","refused":"notAChoice","screen":"""

        // When
        val case = aCase(ListedCase.Answered.Written(listOf(JsonPrimitive("nowhere"))))
        val actual = recordedWith(emptyList(), case).lines()[10].substringBefore("{\"scene\"")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bots answer to another decision than the one on screen fails the recording`() {
        // Given
        val expected = listOf("d6/lands/road.json: step 2 waits on scene:road, the bot answered scene:gate")

        // When
        val actual = recordedWith(listOf(Input.Answer("scene:gate", Option.Id("0")), Input.Answer("scene:gate", Option.Id("0")))).lines()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bots answer not on screen fails the recording`() {
        // Given
        val expected = listOf("d6/lands/road.json: the bot's answer \"nowhere\" is not on screen")

        // When
        val actual = recordedWith(listOf(Input.Answer("scene:gate", Option.Id("nowhere")))).lines()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bots run that could not end fails the recording with why`() {
        // Given
        val expected = listOf("d6/lands/road.json: the bot took too long")

        // When
        val actual = Recorder({ aBlackBox(Opening(theGate())) }, { _, _ -> BotAnswers.Unfinished("the bot took too long") })
            .record(aCase(ListedCase.Answered.ByTheBot(smart = false)), "abc123").lines()

        // Then
        assertEquals(expected, actual)
    }
}
