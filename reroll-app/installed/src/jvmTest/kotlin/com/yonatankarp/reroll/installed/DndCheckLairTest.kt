package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.check.PackFinding
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.CopyActionResult
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The SRD 5.2's unicorn, a legendary creature. */
private const val UNICORN = "'srd52:monster/unicorn'"

/** The SRD 5.2's vampire, a legendary creature that sunlight burns. */
private const val VAMPIRE = "'srd52:monster/vampire'"

/** The SRD 5.2's goblin warrior, no legendary creature. */
private const val GOBLIN = "'srd52:monster/goblin-warrior'"

/** Where the adventure a's encounters are written. */
private const val ENCOUNTERS = "plugins/adventures/a/encounters.yaml"

/** What is told of the encounter at [place] that fights in the lair of one legendary creature and fields more. */
private fun toldAt(place: Int) = Issue("a", ENCOUNTERS, "$place.lair: lair: true with more than one legendary creature is not played yet")

/**
 * The pieces checkPack tells as not played yet of the encounters of an adventure of our own, a, that requires the SRD
 * 5.2 as it ships and writes [encounters], after a first encounter that fields a goblin warrior.
 */
@OptIn(ExperimentalPathApi::class)
private fun toldOf(vararg encounters: String): List<Issue> {
    val storage = Files.createTempDirectory("dnd-check-lair").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    val srd = repository.resolve("plugins/rules/srd52")
    // Its book library is no content, and copying its many files would slow the test.
    srd.copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false) { source, target ->
        if (source == srd.resolve("library")) CopyActionResult.SKIP_SUBTREE
        else source.copyToIgnoringExistingDirectory(target, followLinks = false)
    }
    val files = mapOf(
        "plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: private\n",
        "adventure.yaml" to "title: T\nstartScene: start\n",
        "scenes.yaml" to "- { id: start, text: S }\n",
        "encounters.yaml" to (listOf("{ id: road, monsters: [{ monster: $GOBLIN }] }") + encounters.toList())
            .withIndex().joinToString("") { (place, it) -> "- ${it.replace("ID", "e$place")}\n" },
    )
    for ((name, text) in files) storage.resolve("plugins/adventures/a/$name").createParentDirectories().writeText(text)
    return dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.Piece>()
        .filter { it.notPlayed.file == ENCOUNTERS }.map { it.issue }
}

// An encounter fought in the lair of the one legendary creature it fields (`lair: true`) is weighed against the stat
// blocks the run plays: one that fields more than one legendary creature is told, as it is fought in no one's lair,
// and one that fields a single one, or names whose lair it is, plays in that lair with nothing told.
class DndCheckLairTest {
    @Test
    fun `a lair of its legend that fields two unicorns on one line is told at its place`() {
        // Given
        val expected = listOf(toldAt(1))

        // When
        val actual = toldOf("{ id: ID, monsters: [{ monster: $UNICORN, count: 2 }], lair: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair of its legend that fields a unicorn and a vampire is told`() {
        // Given
        val expected = listOf(toldAt(2))

        // When
        val actual = toldOf(
            "{ id: ID, monsters: [{ monster: $UNICORN }], lair: true }",
            "{ id: ID, monsters: [{ monster: $UNICORN }, { monster: $VAMPIRE, arrives: { round: 2 } }], lair: true }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair of its one unicorn beside goblin warriors tells nothing`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = toldOf("{ id: ID, monsters: [{ monster: $GOBLIN, count: 3 }, { monster: $UNICORN }], lair: true }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair named as the unicorn's that fields two tells nothing`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = toldOf("{ id: ID, monsters: [{ monster: $UNICORN, count: 2 }], lair: $UNICORN }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two unicorns fought in no one's lair tell nothing`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = toldOf("{ id: ID, monsters: [{ monster: $UNICORN, count: 2 }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair of its legend in sunlight, where the vampire is not fielded, tells nothing`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = toldOf("{ id: ID, monsters: [{ monster: $UNICORN }, { monster: $VAMPIRE }], lair: true, sunlight: true }")

        // Then
        assertEquals(expected, actual)
    }
}
