// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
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
 * The SRD 5.2 as it ships beside the adventure a, whose one choice sets [who] apart from the party, its first companion,
 * Sera, unless told otherwise, and starts the ambush of two goblin warriors, written with [mark] among its keys.
 */
@OptIn(ExperimentalPathApi::class)
private fun aPartingAmbush(mark: String, who: String = "companion-1"): Path {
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
            "    - { label: Part, effects: [{ kind: system, effect: \"dnd5.5e:setApart\", args: { who: $who } }, " +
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

/** The table of the adventure a in [storage]. */
private fun theTableIn(storage: Path): Table = when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
    is Opened.Ready -> opened.table
    is Opened.Refused -> error("Refused: ${opened.issues}")
}

/** The run of [table] in the ambush, once the SRD's ready wizard, named Ash, has made the choice. */
private fun inTheAmbush(table: Table): Session {
    val atTheGate = listOf("ready:srd52:class/wizard", "name:Ash", "accept").fold(table.start(Seed("gate"), emptyMap())) { now, option -> now.answering(option) }
    return atTheGate.answering(requireNotNull(atTheGate.pending).options.first().id.value)
}

/** The names of everyone in the fight [session] is in. */
private fun theFightersIn(session: Session): List<String> = requireNotNull(session.combat).fighters.map { it.name }.sorted()

/** The names of everyone in the ambush in [storage], once the choice is made. */
private fun theFightersOf(storage: Path): List<String> = theFightersIn(inTheAmbush(theTableIn(storage)))

private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("Refused: ${answered.reason}")
}

/** How the game tells of the ambush marked for those set apart with nothing said of their losing it. */
private val NO_DEFEAT = Issue("a", null, "ambush is a fight for those set apart and needs what happens if they lose (onDefeat)")

/** What keeps the installed game from opening the adventure a in [storage]: nothing when it opens. */
private fun issuesOpening(storage: Path): List<Issue> = when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
    is Opened.Ready -> emptyList()
    is Opened.Refused -> opened.issues
}

/** What the story does when the party loses the ambush, as the adventure a writes it after a fight's mark. */
private const val IF_LOST = ", onDefeat: [{ kind: setFlag, flag: lost }]"

// A fight the content marks as for those the story set apart is fought by them alone, and must say what happens if they
// lose; one not marked is the rest's own, fought by those not apart.
class DndCheckApartTest {
    @Test
    fun `a fight marked for those set apart that says nothing of their losing it is broken in the check`() {
        // Given
        val expected = listOf(NO_DEFEAT)

        // When
        val actual = brokenIn(aPartingAmbush(", apart: true"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight marked for those set apart that says nothing of their losing it refuses the adventure as it opens`() {
        // Given
        val expected = listOf(NO_DEFEAT)

        // When
        val actual = issuesOpening(aPartingAmbush(", apart: true"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight marked for those set apart that says what happens if they lose opens`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = issuesOpening(aPartingAmbush(", apart: true$IF_LOST"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight not marked that says nothing of losing it opens`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = issuesOpening(aPartingAmbush(""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight marked for those set apart that says what happens if they lose is nothing broken`() {
        // Given
        val expected = emptyList<Issue>()

        // When
        val actual = brokenIn(aPartingAmbush(", apart: true$IF_LOST"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight marked for those set apart is fought by the player's character set apart alone`() {
        // Given
        val expected = listOf("Ash", "Goblin Warrior 1", "Goblin Warrior 2")

        // When
        val actual = theFightersOf(aPartingAmbush(", apart: true$IF_LOST", who = "player"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run saved in a fight for those set apart is taken up in the same fight, played again as the same run`() {
        // Given
        val table = theTableIn(aPartingAmbush(", apart: true$IF_LOST", who = "player"))
        val fight = inTheAmbush(table)
        val expected = Pair(theFightersIn(fight), true)

        // When
        val taken = when (val loaded = table.load(fight.saved())) {
            is Loaded.Playing -> loaded.session
            else -> error("Not taken up: $loaded")
        }
        val actual = Pair(theFightersIn(taken), (taken.replayed() as? Replayed.Again)?.same)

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
