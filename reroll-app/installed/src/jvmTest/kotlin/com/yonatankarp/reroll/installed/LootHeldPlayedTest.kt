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
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.state.EndReason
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

/** How a save's log writes the ambush's loot, 30 gold pieces and a Potion of Healing, found and held. */
private const val HELD = "\"kind\":\"dnd5.5e:treasureFound\",\"actor\":\"player\",\"gold\":3000,\"items\":[\"srd52:item/potion-of-healing\"],\"stowed\":[],\"held\":true"

/**
 * The SRD 5.2 as it ships beside the adventure a: at its gate the player's character is set apart and its companions
 * fight a goblin warrior guarding the loot; at the camp after it the story may bring the character back, or not, and
 * either way the adventure ends.
 */
@OptIn(ExperimentalPathApi::class)
private fun theTable(): Table {
    val storage = Files.createTempDirectory("loot-held").toRealPath()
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
            "    - { id: part, label: Part, effects: [{ kind: system, effect: \"dnd5.5e:setApart\", args: { who: player } }, " +
            "{ kind: startEncounter, encounter: ambush }, { kind: goto, scene: camp }] }\n" +
            "- id: camp\n  text: C\n  choices:\n" +
            "    - { id: rejoin, label: Rejoin, effects: [{ kind: system, effect: \"dnd5.5e:rejoin\", args: { who: player } }, { kind: goto, scene: end }] }\n" +
            "    - { id: leave, label: Leave, effects: [{ kind: goto, scene: end }] }\n" +
            "- { id: end, text: E }\n",
        "plugins/adventures/a/encounters.yaml" to "- { id: ambush, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], " +
            "loot: { gold: 30, items: ['srd52:item/potion-of-healing'] } }\n",
    )
    for ((name, text) in files) storage.resolve(name).createParentDirectories().writeText(text)
    return when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
}

/** The run at the camp, once the SRD's ready wizard, named Ash, was set apart and its companions won the ambush. */
private fun Table.atTheCamp(): Session =
    listOf("ready:srd52:class/wizard", "name:Ash", "accept", "part").fold(start(Seed("gate"), emptyMap())) { now, option -> now.answering(option) }

private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("Refused: ${answered.reason}")
}

private fun Table.takenUp(session: Session): Session = when (val loaded = load(session.saved())) {
    is Loaded.Playing -> loaded.session
    else -> error("Not taken up: $loaded")
}

// The loot the companions win while the player's character is apart is held in the run, kept in its save, and never
// dropped: an adventure ending first leaves it held, and a run saved and taken up again brings it at the rejoin. A save
// is its log, so the find held is in it as the log wrote it.
class LootHeldPlayedTest {
    @Test
    fun `an adventure ending while the loot is held ends with it held in its save`() {
        // Given
        val expected = Pair(EndReason.Ending, true)

        // When
        val ended = theTable().atTheCamp().answering("leave")
        val actual = Pair(ended.ended, HELD in ended.saved().text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run holding loot is saved with it held and taken up again as the same run`() {
        // Given
        val table = theTable()
        val expected = Pair(true, true)

        // When
        val taken = table.takenUp(table.atTheCamp())
        val actual = Pair(HELD in taken.saved().text, (taken.replayed() as? Replayed.Again)?.same)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up while the loot is held brings it at the rejoin, to choose what to put on of it`() {
        // Given
        val table = theTable()
        val expected = "Found: 30 gp, Potion of Healing."

        // When
        val actual = table.takenUp(table.atTheCamp()).answering("rejoin").prompt

        // Then
        assertEquals(expected, actual)
    }
}
