// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.yaml.check.PackFinding
import com.yonatankarp.reroll.yaml.plugin.Folders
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

private const val GOBLIN = "srd52:monster/goblin-warrior"

/** Where the adventure a's encounters are written. */
private const val ENCOUNTERS = "plugins/adventures/a/encounters.yaml"

/**
 * The SRD 5.2 as it ships beside the adventure a, whose one choice sets the party's first companion, Sera, apart from it and
 * starts the ambush of two goblin warriors, written with [mark] among its keys.
 */
@OptIn(ExperimentalPathApi::class)
private fun aPartingAmbush(mark: String): Path {
    val storage = Files.createTempDirectory("dnd-check-apart").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    val srd = repository.resolve("plugins/rules/srd52")
    // Its book library is no content, and copying its many files would slow the test.
    srd.copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false) { source, target ->
        if (source == srd.resolve("library")) CopyActionResult.SKIP_SUBTREE
        else source.copyToIgnoringExistingDirectory(target, followLinks = false)
    }
    val files = mapOf(
        "plugins/adventures/a/plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: private\n",
        "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: gate\n",
        "plugins/adventures/a/scenes.yaml" to "- id: gate\n  text: G\n  choices:\n" +
            "    - { label: Part, effects: [{ kind: system, effect: \"dnd5.5e:setApart\", args: { who: companion-1 } }, " +
            "{ kind: startEncounter, encounter: ambush }, { kind: goto, scene: end }] }\n" +
            "- { id: end, text: E }\n",
        ENCOUNTERS to "- { id: ambush, monsters: [{ monster: '$GOBLIN', count: 2 }]$mark }\n",
    )
    for ((name, text) in files) storage.resolve(name).createParentDirectories().writeText(text)
    return storage
}

/** Each thing the check of the plugins in [storage] finds broken. */
private fun brokenIn(storage: Path): List<Issue> =
    dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

/** The names of everyone in the ambush in [storage], once the SRD's ready wizard, named Ash, has made the choice. */
private fun theFightersOf(storage: Path): List<String> {
    val session = when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table.start(Seed("gate"), emptyMap())
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
    val atTheGate = listOf("ready:srd52:class/wizard", "name:Ash", "accept").fold(session) { now, option -> now.answering(option) }
    val inTheFight = atTheGate.answering(requireNotNull(atTheGate.pending).options.first().id.value)
    return requireNotNull(inTheFight.combat).fighters.map { it.name }.sorted()
}

private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("Refused: ${answered.reason}")
}

// A fight the content marks as for those the story set apart is not played yet, so the check of the plugins finds it
// broken and never has the rest fight it in their place; one not marked is the rest's own, fought by those not apart.
class DndCheckApartTest {
    @Test
    fun `a fight marked for those set apart is broken at its mark, and the scene starting it with it`() {
        // Given
        val expected = listOf(
            Issue("a", ENCOUNTERS, "0.apart: not written in any way allowed here"),
            Issue("a", "plugins/adventures/a/scenes.yaml", "unknown encounter \"ambush\""),
        )

        // When
        val actual = brokenIn(aPartingAmbush(", apart: true"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight not marked is nothing broken`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = brokenIn(aPartingAmbush(""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight not marked is fought by those not apart, the first companion left out`() {
        // Given
        val expected = listOf("Ash", "Bram", "Goblin Warrior 1", "Goblin Warrior 2", "Lys")

        // When
        val actual = theFightersOf(aPartingAmbush(""))

        // Then
        assertEquals(expected, actual)
    }
}
