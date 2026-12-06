package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.CaretRange
import kotlin.test.Test
import kotlin.test.assertEquals

private object Round
private object OtherRound
private object Luck

private val FOES = "foes" to ContentKind("foe")
private val TRICKS = "tricks" to ContentKind("trick")
private val ASSETS = "assets" to ContentKind("asset")

/** Why the definition is refused, or null when it is accepted. */
private fun refusal(
    id: String = "rules",
    sdk: String = "^1",
    contentKinds: Map<String, ContentKind> = mapOf(FOES),
    kinds: List<Kind> = emptyList(),
    settings: List<SystemSetting> = emptyList(),
): String? = try {
    SystemDefinition(
        PluginId.of(id), CaretRange.of(sdk), Outcomes(listOf(Outcomes.Key("hit"))), contentKinds, kinds, settings,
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
    fun refusesTheEnginesOwnIds() {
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
    fun refusesASystemWrittenForAnotherSdk() {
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
    fun refusesTheAssetsFolderAsAContentFolder() {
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

    // The part after the colon follows NAMESPACED_KIND in engine/kernel/events.ts: [A-Za-z][A-Za-z0-9-]*
    // (oracle.ts "event" rows). The part before it is the system's own id (assertNamespaced in system.ts).
    @Test
    fun aKindIsNamedSystemColonName() {
        // Given
        val accepted = mapOf(
            "rules:a" to true, "rules:z" to true, "rules:A" to true, "rules:Z" to true, "rules:m" to true,
            "rules:M" to true, "rules:luckChanged" to true, "rules:pay-cost" to true, "rules:x9" to true,
            "rules:x-" to true,
            "rules:1x" to false, "rules:-x" to false, "rules:x:y" to false, "rules:luck_changed" to false,
            "rules:" to false, "rules:x y" to false, "rules:é" to false, "luckChanged" to false,
            "other:thing" to false, "rulesluck" to false, "Rules:luck" to false, "rules0:luck" to false,
            " rules:luck" to false,
        )
        val expected = accepted.mapValues { (name, ok) ->
            if (ok) null else "System rules: \"$name\" must be namespaced as rules:name"
        }

        // When
        val actual = accepted.keys.associateWith { refusal(kinds = listOf(Kind(it, Luck::class))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun everyKindIsCheckedWhereverItIsListed() {
        // Given
        val good = listOf(Kind("rules:round", Round::class), Kind("rules:luckChanged", Luck::class))
        val lists = everyPosition(Kind("gainLuck", OtherRound::class), good) + listOf(good)
        val unnamed = "System rules: \"gainLuck\" must be namespaced as rules:name"
        val expected = listOf(unnamed, unnamed, unnamed, null)

        // When
        val actual = lists.map { refusal(kinds = it) }

        // Then
        assertEquals(expected, actual)
    }

    // Rule: a name must lead back to one class, or a save could not tell which one it holds. One class may be
    // listed twice under one name, as a frame that is its own resume would be.
    @Test
    fun twoClassesCannotShareAName() {
        // Given
        val round = Kind("rules:round", Round::class)
        val otherRound = Kind("rules:round", OtherRound::class)
        val luck = Kind("rules:luck", Luck::class)
        val lists = listOf(
            listOf(round, otherRound, luck),
            listOf(round, luck, otherRound),
            listOf(luck, round, otherRound),
            listOf(round, round, otherRound),
            listOf(otherRound, round, round),
            listOf(round, luck, round),
        )
        val shared = "System rules: two classes are named \"rules:round\""
        val expected = listOf(shared, shared, shared, shared, shared, null)

        // When
        val actual = lists.map { refusal(kinds = it) }

        // Then
        assertEquals(expected, actual)
    }

    // A rule the Kotlin design adds: a run keeps one option for each setting, by the setting's id, so two settings
    // with one id would leave one of them unanswered. TypeScript's resolveSettings lets the later one win. The id
    // may be taken twice or three times; labels may repeat.
    @Test
    fun twoSettingsCannotShareAnId() {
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
    fun keepsItsContentKindsAndSettingsWhenTheCallersCollectionsChange() {
        // Given
        val contentKinds = mutableMapOf(FOES)
        val kinds = mutableListOf(Kind("rules:round", Round::class))
        val settings = mutableListOf(setting("difficulty"), setting("flanking"))
        val definition = SystemDefinition(
            PluginId.of("rules"),
            CaretRange.of("^1"),
            Outcomes(listOf(Outcomes.Key("hit"))),
            contentKinds,
            kinds,
            settings,
        )
        val expected = Triple(setOf("foes"), listOf("rules:round"), listOf("difficulty", "flanking"))

        // When
        contentKinds += ASSETS
        kinds += Kind("bad", Luck::class)
        settings += setting("difficulty")
        settings.removeFirst()
        val actual = Triple(
            definition.contentKinds.keys,
            definition.kinds.map { it.name },
            definition.settings.map { it.id.value },
        )

        // Then
        assertEquals(expected, actual)
    }
}
