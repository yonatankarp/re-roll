package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

private val FOES = "foes" to ContentKind("foe")
private val TRICKS = "tricks" to ContentKind("trick")
private val ASSETS = "assets" to ContentKind("asset")

/** Why the definition is refused, or null when it is accepted. */
private fun refusal(
    id: String = "rules",
    sdk: String = "^1",
    contentKinds: Map<String, ContentKind> = mapOf(FOES),
    settings: List<SystemSetting> = emptyList(),
): String? = try {
    SystemDefinition(
        PluginId.of(id), Version.of("1.0.0"), CaretRange.of(sdk), Outcomes(listOf(Outcomes.Key("hit"))), contentKinds, settings,
    )
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

private fun setting(id: String, label: String = id.uppercase()) =
    SystemSetting(SystemSetting.Id(id), label, listOf(Option(Option.Id("on"), "On")), Option.Id("on"))

/** Every way to put [odd] among [others], keeping their order: first, between each pair, and last. */
private fun <T> everyPosition(odd: T, others: List<T>) =
    (0..others.size).map { others.take(it) + odd + others.drop(it) }

class SystemDefinitionTest {
    // RESERVED_IDS in engine/kernel/system.ts.
    @Test
    fun `refuses the engines own ids`() {
        // Given
        val expected = mapOf(
            "kernel" to "System kernel: this id is reserved",
            "story" to "System story: this id is reserved",
            "kernel2" to null,
        )

        // When
        val actual = expected.keys.associateWith { refusal(id = it) }

        // Then
        assertEquals(expected, actual)
    }

    // tests/system.test.ts "an incompatible SDK"; the SDK is 1.0.0, and a caret range is npm's.
    @Test
    fun `refuses a system written for another sdk`() {
        // Given
        val expected = mapOf(
            "^99" to "System rules: needs SDK ^99, not 1.0.0",
            "^2" to "System rules: needs SDK ^2, not 1.0.0",
            "^0.9" to "System rules: needs SDK ^0.9, not 1.0.0",
            "^1.0.1" to "System rules: needs SDK ^1.0.1, not 1.0.0",
            "^1.1" to "System rules: needs SDK ^1.1, not 1.0.0",
            "^1" to null,
            "^1.0" to null,
            "^1.0.0" to null,
        )

        // When
        val actual = expected.keys.associateWith { refusal(sdk = it) }

        // Then
        assertEquals(expected, actual)
    }

    // tests/system.test.ts "a reserved content folder", with the folder first, between and last. A folder called
    // "asset" is not the reserved one.
    @Test
    fun `refuses the assets folder as a content folder`() {
        // Given
        val reserved = "System rules: content folder \"assets\" is reserved"
        val folders = everyPosition(ASSETS, listOf(FOES, TRICKS)) +
            listOf(listOf("asset" to ContentKind("asset"), FOES, TRICKS))
        val expected = listOf(reserved, reserved, reserved, null)

        // When
        val actual = folders.map { refusal(contentKinds = it.toMap()) }

        // Then
        assertEquals(expected, actual)
    }

    // A rule the Kotlin design adds: a run keeps one option for each setting, by the setting's id, so two settings
    // with one id would leave one of them unanswered. TypeScript's resolveSettings lets the later one win. The id
    // may be taken twice or three times; labels may repeat.
    @Test
    fun `two settings cannot share an id`() {
        // Given
        val difficulty = setting("difficulty")
        val flanking = setting("flanking")
        val shared = "System rules: two settings are called \"difficulty\""
        val again = setting("difficulty", "Other")
        val lists = everyPosition(again, listOf(difficulty, flanking)) + listOf(
            listOf(difficulty, again, setting("difficulty", "Third")),
            listOf(difficulty, flanking),
            listOf(difficulty, setting("flanking", "DIFFICULTY")),
            emptyList(),
        )
        val expected = listOf(shared, shared, shared, shared, null, null, null)

        // When
        val actual = lists.map { refusal(settings = it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its content kinds and settings when the callers collections change`() {
        // Given
        val contentKinds = mutableMapOf(FOES)
        val settings = mutableListOf(setting("difficulty"), setting("flanking"))
        val definition = SystemDefinition(
            PluginId.of("rules"),
            Version.of("1.0.0"),
            CaretRange.of("^1"),
            Outcomes(listOf(Outcomes.Key("hit"))),
            contentKinds,
            settings,
        )
        val expected = setOf("foes") to listOf("difficulty", "flanking")

        // When
        contentKinds += ASSETS
        settings += setting("difficulty")
        settings.removeFirst()
        val actual = definition.contentKinds.keys to definition.settings.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }
}
