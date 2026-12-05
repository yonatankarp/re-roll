package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import com.yonatankarp.reroll.kernel.CaretRange
import com.yonatankarp.reroll.kernel.PluginId
import com.yonatankarp.reroll.kernel.content.ContentKind

private object Round
private object OtherRound
private object Luck

private val FOES = "foes" to ContentKind("foe")
private val TRICKS = "tricks" to ContentKind("trick")
private val ASSETS = "assets" to ContentKind("asset")

/** Why the definition is refused, or null when it is accepted. */
private fun refusal(
    id: String = "d6",
    sdk: String = "^1",
    contentKinds: Map<String, ContentKind> = mapOf(FOES),
    kinds: List<Kind> = emptyList(),
): String? = try {
    SystemDefinition(PluginId.of(id), CaretRange.of(sdk), Outcomes(listOf(OutcomeKey("hit"))), contentKinds, kinds)
    null
} catch (refused: IllegalArgumentException) {
    refused.message
}

private fun assertRefused(expected: String, actual: String?, row: String) =
    assertContains(assertNotNull(actual, "$row should be refused"), expected, message = row)

/** Every way to put [odd] among [others], keeping their order: first, between each pair, and last. */
private fun <T> everyPosition(odd: T, others: List<T>) = (0..others.size).map { others.take(it) + odd + others.drop(it) }

class SystemDefinitionTest {
    // RESERVED_IDS in engine/kernel/system.ts.
    @Test
    fun refusesTheEnginesOwnIds() {
        for (id in listOf("kernel", "story")) assertRefused("System $id: this id is reserved", refusal(id = id), id)
        assertNull(refusal(id = "kernel2"))
    }

    // tests/system.test.ts "an incompatible SDK"; the SDK is 1.0.0, and a caret range is npm's.
    @Test
    fun refusesASystemWrittenForAnotherSdk() {
        assertRefused("System d6: needs SDK ^99, not 1.0.0", refusal(sdk = "^99"), "^99")
        for (sdk in listOf("^2", "^0.9", "^1.0.1", "^1.1")) assertRefused("needs SDK", refusal(sdk = sdk), sdk)
        for (sdk in listOf("^1", "^1.0", "^1.0.0")) assertNull(refusal(sdk = sdk), sdk)
    }

    // tests/system.test.ts "a reserved content folder", with the folder first, between and last.
    @Test
    fun refusesTheAssetsFolderAsAContentFolder() {
        for (folders in everyPosition(ASSETS, listOf(FOES, TRICKS))) {
            val row = folders.joinToString { it.first }
            assertRefused("System d6: content folder \"assets\" is reserved", refusal(contentKinds = folders.toMap()), row)
        }
        assertNull(refusal(contentKinds = mapOf("asset" to ContentKind("asset"), FOES, TRICKS)))
    }

    // The part after the colon follows NAMESPACED_KIND in engine/kernel/events.ts: [A-Za-z][A-Za-z0-9-]*
    // (oracle.ts "event" rows). The part before it is the system's own id (assertNamespaced in system.ts).
    @Test
    fun aKindIsNamedSystemColonName() {
        val accepted = mapOf(
            "d6:a" to true, "d6:z" to true, "d6:A" to true, "d6:Z" to true, "d6:m" to true, "d6:M" to true,
            "d6:luckChanged" to true, "d6:pay-cost" to true, "d6:x9" to true, "d6:x-" to true,
            "d6:1x" to false, "d6:-x" to false, "d6:x:y" to false, "d6:luck_changed" to false, "d6:" to false,
            "d6:x y" to false, "d6:é" to false, "luckChanged" to false, "other:thing" to false, "d6luck" to false,
            "D6:luck" to false, "d60:luck" to false, " d6:luck" to false,
        )
        for ((name, ok) in accepted) {
            val refused = refusal(kinds = listOf(Kind(name, Luck::class)))
            if (ok) assertNull(refused, name) else assertRefused("\"$name\" must be namespaced as d6:name", refused, name)
        }
    }

    @Test
    fun everyKindIsCheckedWhereverItIsListed() {
        val good = listOf(Kind("d6:round", Round::class), Kind("d6:luckChanged", Luck::class))
        for (kinds in everyPosition(Kind("gainLuck", OtherRound::class), good)) {
            val row = kinds.joinToString { it.name }
            assertRefused("\"gainLuck\" must be namespaced as d6:name", refusal(kinds = kinds), row)
        }
        assertNull(refusal(kinds = good))
    }

    // Rule: a name must lead back to one class, or a save could not tell which one it holds.
    @Test
    fun twoClassesCannotShareAName() {
        val pairs = listOf(
            listOf(Kind("d6:round", Round::class), Kind("d6:round", OtherRound::class), Kind("d6:luck", Luck::class)),
            listOf(Kind("d6:round", Round::class), Kind("d6:luck", Luck::class), Kind("d6:round", OtherRound::class)),
            listOf(Kind("d6:luck", Luck::class), Kind("d6:round", Round::class), Kind("d6:round", OtherRound::class)),
            listOf(Kind("d6:round", Round::class), Kind("d6:round", Round::class), Kind("d6:round", OtherRound::class)),
            listOf(Kind("d6:round", OtherRound::class), Kind("d6:round", Round::class), Kind("d6:round", Round::class)),
        )
        for (kinds in pairs) {
            val row = kinds.joinToString { "${it.name}=${it.type.simpleName}" }
            assertRefused("System d6: two classes are named \"d6:round\"", refusal(kinds = kinds), row)
        }
    }

    // One class may be listed twice under one name, as a frame that is its own resume would be.
    @Test
    fun oneClassMayBeListedTwiceUnderItsName() {
        assertNull(refusal(kinds = listOf(Kind("d6:round", Round::class), Kind("d6:luck", Luck::class), Kind("d6:round", Round::class))))
    }

    @Test
    fun keepsItsContentAndKindsWhenTheCallersCollectionsChange() {
        val contentKinds = mutableMapOf(FOES)
        val kinds = mutableListOf(Kind("d6:round", Round::class))
        val definition =
            SystemDefinition(PluginId.of("d6"), CaretRange.of("^1"), Outcomes(listOf(OutcomeKey("hit"))), contentKinds, kinds)
        contentKinds += ASSETS
        kinds += Kind("bad", Luck::class)
        assertEquals(setOf("foes"), definition.contentKinds.keys)
        assertEquals(listOf("d6:round"), definition.kinds.map { it.name })
    }
}
