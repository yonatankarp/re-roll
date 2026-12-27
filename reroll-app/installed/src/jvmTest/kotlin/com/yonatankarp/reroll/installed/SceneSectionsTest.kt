// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

private const val GOBLIN = "srd52:monster/goblin-warrior"

/**
 * The SRD 5.2 as it ships, its goblin warrior naming the book b's goblins and its skills folder Athletics, beside the
 * adventure a, whose gate scene names the gate twice (once by an id a re-save moved), a heading no book has and one
 * its record lists that its file no longer prints, and leads to a fight at the gate that names the gate again, and to
 * an Athletics check; and b's library under [root], with its record of section ids.
 */
@OptIn(ExperimentalPathApi::class)
private fun aShelfWithTheGate(root: String = "plugins"): Path {
    val storage = Files.createTempDirectory("scene-sections").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    repository.resolve("plugins/rules/srd52")
        .copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false, overwrite = false)
    val monsters = storage.resolve("plugins/rules/srd52/monsters/core.yaml")
    monsters.writeText(monsters.readText().replaceFirst("""- id: "$GOBLIN"""", """- id: "$GOBLIN"""" + "\n  library: ['b/0003-goblins']"))
    val files = mapOf(
        "plugins/rules/srd52/skills/s.yaml" to "- { id: 'srd52:skill/athletics', name: Athletics, library: ['b/0004-skills#athletics'] }\n" +
            "- { id: 'srd52:skill/stealth', name: Stealth, library: ['b/0004-skills#stealth'] }\n",
        "plugins/adventures/a/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
        "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: gate\n",
        "plugins/adventures/a/scenes.yaml" to "- id: gate\n  text: G\n" +
            "  library: ['b/0001-gate', 'b/0000-gate#door', 'b/0009-gone', 'b/0005-stale']\n  choices:\n" +
            "    - { label: Fight, effects: [{ kind: startEncounter, encounter: ambush }, { kind: goto, scene: end }] }\n" +
            "    - { label: Climb, check: { skill: athletics, dc: 10 }, results: { success: [{ kind: goto, scene: end }], failure: [{ kind: goto, scene: end }] } }\n" +
            "- { id: end, text: E }\n",
        "plugins/adventures/a/encounters.yaml" to "- { id: ambush, library: ['b/0001-gate'], monsters: [{ monster: '$GOBLIN', count: 1 }] }\n",
        "$root/library/b/0001-gate.md" to "## Gate\n### Door\n",
        "$root/library/b/0003-goblins.md" to "## Goblins\n",
        "$root/library/b/0004-skills.md" to "## Skills\n### Athletics\n### Stealth\n",
        "$root/library/b/ids.json" to """{"ids": ["0001-gate", "0001-gate#door", "0003-goblins", "0004-skills", "0004-skills#athletics", """ +
            """"0004-skills#stealth", "0005-stale"], "aliases": {"0000-gate": "0001-gate"}}""",
    )
    for ((name, text) in files) {
        val file = storage.resolve(name)
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

// The sections of the books the scene a run stands in links, for its DM, through the installed game's own wiring:
// once the SRD's ready wizard, named Ash, has come to the gate.
private fun sectionsAtTheGate(storage: Path, roots: List<String> = listOf("plugins")): List<BookSection> {
    val session = when (val opened = installed(Folders(storage), roots, InstalledDnd).open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table.start(Seed("gate"), emptyMap())
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
    return listOf("ready:srd52:class/wizard", "name:Ash", "accept").fold(session) { now: Session, option ->
        when (val answered = now.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason}")
        }
    }.sections
}

// A scene's DM is handed the sections its content links, each once, where its book holds it now, with its heading: the
// scene's own, then the encounter's it starts, then the stat blocks that encounter fights, then the skill its check asks.
class SceneSectionsTest {
    @Test
    fun `a scene links its own sections, its fight's, its monsters' and its check's skill's, each once and where it is now`() {
        // Given
        val expected = listOf(
            BookSection("b", "0001-gate", "Gate"),
            BookSection("b", "0001-gate#door", "Door"),
            BookSection("b", "0003-goblins", "Goblins"),
            BookSection("b", "0004-skills#athletics", "Athletics"),
        )

        // When
        val actual = sectionsAtTheGate(aShelfWithTheGate())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book under a later root is read there`() {
        // Given
        val expected = listOf("Gate", "Door", "Goblins", "Athletics")

        // When
        val actual = sectionsAtTheGate(aShelfWithTheGate("books").also { it.resolve("books").createDirectories() }, listOf("plugins", "books")).map { it.heading }

        // Then
        assertEquals(expected, actual)
    }
}
