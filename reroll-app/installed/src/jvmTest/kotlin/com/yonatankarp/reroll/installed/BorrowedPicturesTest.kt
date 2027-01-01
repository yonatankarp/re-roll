// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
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
private const val INDEX = "plugins/adventures/a/assets/index.json"

/**
 * The SRD 5.2 as it ships beside the adventure a, whose one scene leads to the ambush of two goblin warriors and a wolf,
 * the goblins drawn by its own picture of one, and whose art index lists [borrowingNone] as borrowing no picture.
 */
@OptIn(ExperimentalPathApi::class)
private fun anAmbushWhere(vararg borrowingNone: String): Path {
    val storage = Files.createTempDirectory("borrowed-pictures").toRealPath()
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
            "    - { label: Fight, effects: [{ kind: startEncounter, encounter: ambush }, { kind: goto, scene: end }] }\n" +
            "- { id: end, text: E }\n",
        "plugins/adventures/a/encounters.yaml" to "- { id: ambush, monsters: [{ monster: '$GOBLIN', count: 2 }, { monster: 'srd52:monster/wolf', count: 1 }] }\n",
        "plugins/adventures/a/assets/goblin.webp" to "",
        INDEX to """[{ "file": "goblin.webp", "monster": "$GOBLIN", "face": { "x": 0.5, "y": 0.25, "size": 0.4 } }, { "noBorrowedPicture": [${borrowingNone.joinToString { "\"$it\"" }}] }]""",
    )
    for ((name, text) in files) storage.resolve(name).createParentDirectories().writeText(text)
    return storage
}

/** Everyone in the ambush in [storage], once the SRD's ready wizard, named Ash, and their companions have walked into it, by name. */
private fun theFightersOf(storage: Path): List<Combat.Fighter> {
    val session = when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table.start(Seed("gate"), emptyMap())
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
    val atTheGate = listOf("ready:srd52:class/wizard", "name:Ash", "accept").fold(session) { now, option -> now.answering(option) }
    val inTheFight = atTheGate.answering(requireNotNull(atTheGate.pending).options.first().id.value)
    return requireNotNull(inTheFight.combat).fighters.sortedBy { it.name }
}

private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("Refused: ${answered.reason}")
}

// An adventure's art index lists who borrows no picture from the monster whose stats they use: a fighter by the id its
// fight gives it, which the check of the plugins holds to the fighters the encounters field.
class BorrowedPicturesTest {
    @Test
    fun `a goblin listed as borrowing no picture stands as a silhouette, while the one beside it keeps the picture and heroes are shown by their class's icon, never as silhouettes`() {
        // Given
        val storage = anAmbushWhere("ambush:goblin-warrior-1")
        val expected = listOf(
            Triple("Ash", "plugins/rules/srd52/assets/wizard.webp", false),
            Triple("Bram", "plugins/rules/srd52/assets/druid.webp", false),
            Triple("Goblin Warrior 1", null, true),
            Triple("Goblin Warrior 2", "plugins/adventures/a/assets/goblin.webp", false),
            Triple("Lys", "plugins/rules/srd52/assets/ranger.webp", false),
            Triple("Sera", "plugins/rules/srd52/assets/bard.webp", false),
            Triple("Wolf", null, false),
        )

        // When
        val actual = theFightersOf(storage).map { Triple(it.name, it.picture?.path?.value, it.silhouette) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's token has the face its picture's entry gives, and a hero's icon and a wolf with no picture have none`() {
        // Given
        val storage = anAmbushWhere("ambush:goblin-warrior-1")
        val expected = mapOf("Ash" to null, "Goblin Warrior 1" to null, "Goblin Warrior 2" to Likeness.Face.of(0.5, 0.25, 0.4), "Wolf" to null)

        // When
        val actual = theFightersOf(storage).filter { it.name in expected }.associate { it.name to it.picture?.face }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter the ambush fields is not told, and one of a number, a monster or an encounter it has not is`() {
        // Given
        val storage = anAmbushWhere("ambush:goblin-warrior-1", "ambush:goblin-warrior-2", "ambush:wolf-1", "ambush:goblin-warrior-0", "ambush:goblin-warrior-3", "ambush:ogre-1", "raid:goblin-warrior-1")
        val expected = listOf("ambush:goblin-warrior-0", "ambush:goblin-warrior-3", "ambush:ogre-1", "raid:goblin-warrior-1")
            .map { Issue("a", INDEX, "noBorrowedPicture: \"$it\" names no fighter of the adventure's encounters") }

        // When
        val actual = dndCheck(storage, listOf("plugins")).findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

        // Then
        assertEquals(expected, actual)
    }
}
