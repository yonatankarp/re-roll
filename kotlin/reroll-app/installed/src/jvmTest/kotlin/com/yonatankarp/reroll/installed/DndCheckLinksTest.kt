package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.check.PackFinding
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

private const val GOBLIN = "srd52:monster/goblin-warrior"
private const val SCENES = "plugins/adventures/a"

/**
 * The SRD 5.2 as it ships, its goblin warrior naming [goblins] of the book b, its skills folder Athletics naming
 * [athletics], and the adventure a's portcullis naming [portcullis]; beside a, whose gate scene starts a fight with the
 * goblin, asks an Athletics check and a check against the portcullis, and links nothing of its own; and b's library,
 * printing Gate, Goblins, Skills with Athletics under it, and Portcullis, with its record of section ids.
 */
@OptIn(ExperimentalPathApi::class)
private fun aGateLinking(goblins: String, athletics: String, portcullis: String): Path {
    val storage = Files.createTempDirectory("dnd-check-links").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    repository.resolve("plugins/rules/srd52")
        .copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false, overwrite = false)
    val monsters = storage.resolve("plugins/rules/srd52/monsters/core.yaml")
    monsters.writeText(monsters.readText().replaceFirst("""- id: "$GOBLIN"""", """- id: "$GOBLIN"""" + "\n  library: ['$goblins']"))
    val files = mapOf(
        "plugins/rules/srd52/skills/s.yaml" to "- { id: 'srd52:skill/athletics', name: Athletics, library: ['$athletics'] }\n",
        "$SCENES/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: private\n",
        "$SCENES/adventure.yaml" to "title: T\nstartScene: gate\n",
        "$SCENES/dungeon-features/f.yaml" to "- { id: 'a:dungeon-feature/portcullis', name: Portcullis, source: Test, text: T, library: ['$portcullis'] }\n",
        "$SCENES/scenes.yaml" to "- id: gate\n  text: G\n  choices:\n" +
            "    - { label: Fight, effects: [{ kind: startEncounter, encounter: ambush }, { kind: goto, scene: end }] }\n" +
            "    - { label: Climb, check: { skill: athletics, dc: 10 }, results: { success: [{ kind: goto, scene: end }], failure: [{ kind: goto, scene: end }] } }\n" +
            "    - { label: Lift, check: { feature: 'a:dungeon-feature/portcullis', dc: 15 }, results: { success: [{ kind: goto, scene: end }], failure: [{ kind: goto, scene: end }] } }\n" +
            "- { id: end, text: E }\n",
        "$SCENES/encounters.yaml" to "- { id: ambush, monsters: [{ monster: '$GOBLIN', count: 1 }] }\n",
        "plugins/library/b/0001-gate.md" to "## Gate\n",
        "plugins/library/b/0003-goblins.md" to "## Goblins\n",
        "plugins/library/b/0004-skills.md" to "## Skills\n### Athletics\n",
        "plugins/library/b/0005-portcullis.md" to "## Portcullis\n",
        "plugins/library/b/ids.json" to """{"ids": ["0001-gate", "0003-goblins", "0004-skills", "0004-skills#athletics", "0005-portcullis", "0006-stale"], "aliases": {}}""",
    )
    for ((name, text) in files) storage.resolve(name).createParentDirectories().writeText(text)
    return storage
}

// The headings D&D adds to a scene's links, the stat block of each monster its fights face, the skill its check asks
// and the dungeon feature a check is made against, are held to the books as the game opens them, as the scene's own are.
class DndCheckLinksTest {
    @Test
    fun `the headings of a scene's monsters, skills and dungeon features the game opens are not told`() {
        // Given
        val storage = aGateLinking(goblins = "b/0003-goblins", athletics = "b/0004-skills#athletics", portcullis = "b/0005-portcullis")
        val expected = emptyList<Issue>()

        // When
        val actual = linkIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading of a monster, a skill or a dungeon feature that no book's record leads anywhere is told`() {
        // Given
        val storage = aGateLinking(goblins = "b/0009-goblins", athletics = "b/0009-skills#athletics", portcullis = "b/0009-portcullis")
        val why = "no book's record of section ids leads it to a heading"
        val expected = listOf(
            Issue("a", SCENES, "scene gate links \"b/0009-goblins\": $why"),
            Issue("a", SCENES, "scene gate links \"b/0009-skills#athletics\": $why"),
            Issue("a", SCENES, "scene gate links \"b/0009-portcullis\": $why"),
        )

        // When
        val actual = linkIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heading of a monster that its book's record holds but its file does not print is told`() {
        // Given
        val storage = aGateLinking(goblins = "b/0006-stale", athletics = "b/0004-skills#athletics", portcullis = "b/0005-portcullis")
        val expected = listOf(Issue("a", SCENES, "scene gate links \"b/0006-stale\": its book's file prints no heading of it"))

        // When
        val actual = linkIssuesOf(storage)

        // Then
        assertEquals(expected, actual)
    }

    private fun linkIssuesOf(storage: Path): List<Issue> =
        dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.LinkToNoSection>().map { it.issue }
}
