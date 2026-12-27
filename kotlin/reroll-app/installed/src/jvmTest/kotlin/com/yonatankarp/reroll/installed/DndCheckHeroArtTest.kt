package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.check.PackFinding
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

private const val INDEX = "plugins/assets/tome/index.json"
private const val ADVENTURE_INDEX = "plugins/adventures/a/assets/index.json"

/**
 * The SRD 5.2 as it ships, beside the book tome's own art index, whose one picture, wizard.webp, shows heroes of the
 * [classes] and [species] it lists.
 */
@OptIn(ExperimentalPathApi::class)
private fun aTomeShowingHeroesOf(classes: String, species: String): Path {
    val storage = Files.createTempDirectory("dnd-check-hero-art").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    repository.resolve("plugins/rules/srd52")
        .copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false, overwrite = false)
    storage.resolve("plugins/assets/tome/wizard.webp").createParentDirectories().writeText("")
    storage.resolve(INDEX).writeText("""[{ "file": "wizard.webp", "classes": [$classes], "species": [$species], "primary": true }]""")
    return storage
}

// The classes and species a book's art shows heroes of are D&D's own: a class and a species some run loads.
class DndCheckHeroArtTest {
    @Test
    fun `a picture of heroes of a class and a species the rules load is not told`() {
        // Given
        val storage = aTomeShowingHeroesOf(classes = """"srd52:class/wizard"""", species = """"srd52:species/human"""")
        val expected = emptyList<Issue>()

        // When
        val actual = heroIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture of heroes of a misspelt class, or of a class listed as a species, is told`() {
        // Given
        val storage = aTomeShowingHeroesOf(classes = """"srd52:class/wizzard"""", species = """"srd52:class/wizard"""")
        val expected = listOf(
            Issue("tome", INDEX, "wizard.webp: \"srd52:class/wizzard\" names no class loaded"),
            Issue("tome", INDEX, "wizard.webp: \"srd52:class/wizard\" names no species loaded"),
        )

        // When
        val actual = heroIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture of heroes of a class or a species written in another case than its id is told, by a book or an adventure`() {
        // Given
        val classes = """"srd52:class/Wizard""""
        val species = """"srd52:species/HUMAN""""
        val storage = aTomeShowingHeroesOf(classes, species).also { it.withAnAdventureShowingHeroesOf(classes, species) }
        val expected = listOf(
            Issue("a", ADVENTURE_INDEX, "wizard.webp: \"srd52:class/Wizard\" names no class loaded"),
            Issue("a", ADVENTURE_INDEX, "wizard.webp: \"srd52:species/HUMAN\" names no species loaded"),
            Issue("tome", INDEX, "wizard.webp: \"srd52:class/Wizard\" names no class loaded"),
            Issue("tome", INDEX, "wizard.webp: \"srd52:species/HUMAN\" names no species loaded"),
        )

        // When
        val actual = heroIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    // Beside the SRD, the adventure a of one scene, whose own art index's one picture, wizard.webp, shows heroes of the
    // [classes] and [species] it lists.
    private fun Path.withAnAdventureShowingHeroesOf(classes: String, species: String) {
        val files = mapOf(
            "plugins/adventures/a/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
                "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: private\n",
            "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: gate\n",
            "plugins/adventures/a/scenes.yaml" to "- { id: gate, text: G }\n",
            "plugins/adventures/a/assets/wizard.webp" to "",
            ADVENTURE_INDEX to """[{ "file": "wizard.webp", "classes": [$classes], "species": [$species], "primary": true }]""",
        )
        for ((name, text) in files) resolve(name).createParentDirectories().writeText(text)
    }

    private fun heroIssuesOf(storage: Path): List<Issue> =
        dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.HeroOfNothing>().map { it.issue }
}
