package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A run whose plugins cannot be chosen is told, in the author's words, what following the requirements met, then
// what the scan found wrong with the folders of the plugins that load, in the order the scan met it, then what the
// SDK and the rule system refuse. A plugin the scan could not read is told by what the scan found, each time it is
// required.
class RefusedChoiceTest {
    /**
     * Two roots. The tale requires the zeta pack, the keep at ^2, a lost plugin, a broken one and the able pack. The
     * zeta pack, for SDK ^2, requires the broken one too. The keep is installed twice; the zeta pack's second copy cannot
     * be read. The keep, the zeta pack, the able pack and another plugin nothing requires each hold a file that may
     * not be there.
     */
    private fun aTaleWithEverythingInTheWay() = aStorage {
        manifest(
            "main/adventures/tale",
            requires = listOf("zeta" to "^1", "keep" to "^2", "lost" to "^1", "broken" to "^1", "able" to "^1"),
        )
        story("main/adventures/tale")
        manifest("main/rules/keep")
        manifest("main/rules/zeta", sdk = "^2", requires = listOf("broken" to "^1"))
        manifest("main/rules/other")
        manifest("extra/rules/able")
        manifest("extra/rules/keep")
        file("main/rules/broken/plugin.yaml", "id: broken\nkind: rules\n")
        file("extra/rules/zeta/plugin.yaml", "id: zeta\n")
        listOf("main/rules/keep/run.sh", "main/rules/zeta/x.exe", "main/rules/other/run.sh", "extra/rules/able/notes.exe")
            .forEach { file(it) }
    }

    // The story of the tale, in main/, and the plugins [write] writes.
    private fun aTale(write: Storage.() -> Unit) = aStorage {
        story("main/adventures/tale")
        write()
    }

    private val brokenIsTold = listOf(
        "version: Invalid input: expected string, received undefined",
        "sdk: Invalid input: expected string, received undefined",
        "distribution: Invalid option: expected one of \"shipped\"|\"private\"",
        "system: Invalid input: expected string, received undefined",
    ).map { Issue("broken", "main/rules/broken/plugin.yaml", it) }

    @Test
    fun `what is in the way of a run is told in the order it is found`() {
        // Given
        val storage = aTaleWithEverythingInTheWay()
        val expected = brokenIsTold + told("tale", "needs \"keep\" ^2, found 1.0.0") +
            told("tale", "missing plugin \"lost\"") + brokenIsTold + listOf(
            Issue("keep", "main/rules/keep/run.sh", "file type is not allowed"),
            Issue("zeta", "main/rules/zeta/x.exe", "file type is not allowed"),
            Issue("able", "extra/rules/able/notes.exe", "file type is not allowed"),
            Issue("keep", "extra/rules/keep/plugin.yaml", "duplicate plugin id, also at main/rules/keep"),
            Issue(
                "zeta",
                "extra/rules/zeta/plugin.yaml",
                "kind: Invalid discriminator value. Expected 'rules' | 'adventure' | 'world'",
            ),
            told("zeta", "needs SDK ^2, found 1.0.0"),
        )

        // When
        val actual = storage.source("main", "extra").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    // The tale needs the keep at ^2 and d6 at ^2; the keep, for SDK ^2, holds a file that may not be there.
    @Test
    fun `a version a plugin requires comes before what the scan found and the sdk and the rule system after`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale", system = "d6@^2", requires = listOf("keep" to "^2"))
            story("main/adventures/tale")
            manifest("main/rules/keep", sdk = "^2")
            file("main/rules/keep/run.sh")
        }
        val expected = listOf(
            told("tale", "needs \"keep\" ^2, found 1.0.0"),
            Issue("keep", "main/rules/keep/run.sh", "file type is not allowed"),
            told("keep", "needs SDK ^2, found 1.0.0"),
            told("tale", "needs system d6 ^2, found 1.0.0"),
        )

        // When
        val actual = storage.source("main").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin installed twice is told once with the folder of its first copy`() {
        // Given
        val storage = aStorage {
            listOf("main", "extra").forEach { root ->
                manifest("$root/adventures/tale")
                story("$root/adventures/tale")
            }
        }
        val expected = listOf(
            Issue("tale", "extra/adventures/tale/plugin.yaml", "duplicate plugin id, also at main/adventures/tale"),
        )

        // When
        val actual = storage.source("main", "extra").issuesOf("tale")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure asked for that is not installed or could not be read is told why`() {
        // Given
        val stores: List<Storage> = listOf(
            aStorage {},
            aStorage { file("main/adventures/tale/plugin.yaml", "id: tale\nkind: adventure\n") },
        )
        val expected = listOf(
            listOf(told("tale", "missing plugin \"tale\"")),
            listOf(
                "version: Invalid input: expected string, received undefined",
                "sdk: Invalid input: expected string, received undefined",
                "distribution: Invalid option: expected one of \"shipped\"|\"private\"",
                "system: Invalid input: expected string, received undefined",
            ).map { Issue("tale", "main/adventures/tale/plugin.yaml", it) },
        )

        // When
        val actual = stores.map { it.source("main").issuesOf("tale") }

        // Then
        assertEquals(expected, actual)
    }

    // Each row is a run refused for one thing, told in its own words; what the scan found comes before the system.
    @Test
    fun `a ring of requirements and a rule system that cannot be the runs are each told in their words`() {
        // Given
        val rows = listOf(
            aTale {
                manifest("main/adventures/tale", requires = listOf("ring" to "^1"))
                manifest("main/rules/ring", requires = listOf("tale" to "^1"))
            } to listOf(told("tale", "dependency cycle through \"ring\"")),
            aTale {
                manifest("main/adventures/tale", requires = listOf("cards" to "^1", "coins" to "^1"))
                manifest("main/rules/cards", system = "cards@^1")
                manifest("main/rules/coins", system = "coins@^1")
            } to listOf(told("cards", "a run uses one system, found: cards, coins, d6")),
            aTale {
                manifest("main/adventures/tale", system = "cards@^1", requires = listOf("cards" to "^1"))
                manifest("main/rules/cards", system = "cards@^1")
                file("main/rules/cards/run.sh")
            } to listOf(
                Issue("cards", "main/rules/cards/run.sh", "file type is not allowed"),
                told("cards", "unknown system \"cards\""),
                told("tale", "unknown system \"cards\""),
            ),
        )
        val expected = rows.map { (_, issues) -> issues }

        // When
        val actual = rows.map { (storage, _) -> storage.source("main").issuesOf("tale") }

        // Then
        assertEquals(expected, actual)
    }
}
