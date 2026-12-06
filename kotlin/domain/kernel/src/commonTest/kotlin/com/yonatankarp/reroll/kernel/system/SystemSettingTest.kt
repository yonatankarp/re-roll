package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private fun option(id: String) = Option(Option.Id(id), id.uppercase())

private val STORY = option("story")
private val NORMAL = option("normal")
private val HARD = option("hard")

private fun setting(
    default: String = "normal",
    options: List<Option> = listOf(STORY, NORMAL, HARD),
    label: String = "Difficulty",
) = SystemSetting(SystemSetting.Id("difficulty"), label, options, Option.Id(default))

/** Why the setting is refused, or null when it is accepted. */
private fun refusal(build: () -> SystemSetting): String? = try {
    build()
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

class SystemSettingTest {
    // resolveSettings in engine/run/turn.ts (scratchpad oracle-coin.ts, "resolve" rows), with the default first,
    // in the middle and last among the options, and a setting of one option. Null is no choice made. The oracle's
    // empty choice is not a row: an option id can't be blank here.
    @Test
    fun `plays with the chosen option when it is one of its own and its default otherwise`() {
        // Given
        val settings = mapOf(
            "default in the middle" to setting(default = "normal"),
            "default last" to setting(default = "hard"),
            "default first" to setting(default = "story"),
            "one option" to setting(default = "on", options = listOf(option("on"))),
        )
        val chosen = listOf("story", "normal", "hard", "on", "Story", "story ", "nightmare", null)
        val expected = mapOf(
            "default in the middle" to
                listOf("story", "normal", "hard", "normal", "normal", "normal", "normal", "normal"),
            "default last" to listOf("story", "normal", "hard", "hard", "hard", "hard", "hard", "hard"),
            "default first" to listOf("story", "normal", "hard", "story", "story", "story", "story", "story"),
            "one option" to listOf("on", "on", "on", "on", "on", "on", "on", "on"),
        )

        // When
        val actual = settings.mapValues { (_, setting) ->
            chosen.map { setting.resolve(it?.let(Option::Id)).value }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Rules the Kotlin design adds; TypeScript trusts the plugin. A default that is no option would start a run on
    // a setting nobody could have chosen, which is also what a setting with no options comes to.
    @Test
    fun `refuses a default that is not one of its options`() {
        // Given
        val built = mapOf<String, () -> SystemSetting>(
            "an unknown default" to { setting(default = "nightmare") },
            "a default in another case" to { setting(default = "Normal") },
            "no options" to { setting(options = emptyList()) },
            "the first option" to { setting(default = "story") },
            "the middle option" to { setting(default = "normal") },
            "the last option" to { setting(default = "hard") },
        )
        val expected = mapOf(
            "an unknown default" to "Setting difficulty: its default \"nightmare\" is not an option",
            "a default in another case" to "Setting difficulty: its default \"Normal\" is not an option",
            "no options" to "Setting difficulty: its default \"normal\" is not an option",
            "the first option" to null,
            "the middle option" to null,
            "the last option" to null,
        )

        // When
        val actual = built.mapValues { (_, build) -> refusal(build) }

        // Then
        assertEquals(expected, actual)
    }

    // As a decision's options: a choice must name one option. Labels may repeat.
    @Test
    fun `refuses two options with one id`() {
        // Given
        val shared = "Setting difficulty has two options with one id"
        val again = Option(Option.Id("normal"), "Other")
        val lists = mapOf(
            "first and second" to listOf(NORMAL, again, HARD),
            "first and last" to listOf(NORMAL, HARD, again),
            "the last two" to listOf(HARD, NORMAL, again),
            "one label twice" to listOf(NORMAL, Option(Option.Id("hard"), "NORMAL")),
        )
        val expected = mapOf(
            "first and second" to shared,
            "first and last" to shared,
            "the last two" to shared,
            "one label twice" to null,
        )

        // When
        val actual = lists.mapValues { (_, options) -> refusal { setting(options = options) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `needs a label the player can read`() {
        // Given
        val unreadable = "Setting difficulty needs a label"
        val expected = mapOf("" to unreadable, "  " to unreadable, "D" to null)

        // When
        val actual = expected.keys.associateWith { label -> refusal { setting(label = label) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its options when the callers list changes`() {
        // Given
        val options = mutableListOf(STORY, NORMAL)
        val setting = setting(options = options)
        val expected = listOf("story", "normal")

        // When
        options.clear()
        options += HARD
        val actual = listOf("story", "hard").map { setting.resolve(Option.Id(it)).value }

        // Then
        assertEquals(expected, actual)
    }
}
