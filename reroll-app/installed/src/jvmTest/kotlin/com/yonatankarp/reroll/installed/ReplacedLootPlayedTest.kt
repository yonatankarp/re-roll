// A test plays the session it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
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

/**
 * The SRD 5.2 as it ships beside the adventure a, whose own Elixir replaces the SRD's Potion of Healing: at its gate the
 * player's character takes a treasure that names the SRD's potion, then the adventure ends.
 */
@OptIn(ExperimentalPathApi::class)
private fun theTable(): Table {
    val storage = Files.createTempDirectory("replaced-loot").toRealPath()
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
        "plugins/adventures/a/equipment/e.yaml" to "- { id: 'a:item/elixir', replaces: 'srd52:item/potion-of-healing', name: Elixir, " +
            "type: magicItem, category: potion, rarity: common, attunement: false, text: T, healing: { dice: 4d4, bonus: { base: 4 } } }\n",
        "plugins/adventures/a/scenes.yaml" to "- id: gate\n  text: G\n  choices:\n" +
            "    - { id: take, label: Take, effects: [{ kind: system, effect: \"dnd5.5e:treasure\", " +
            "args: { items: ['srd52:item/potion-of-healing'] } }, { kind: goto, scene: end }] }\n" +
            "- { id: end, text: E }\n",
    )
    for ((name, text) in files) storage.resolve(name).createParentDirectories().writeText(text)
    return when (val opened = installed(Folders(storage), listOf("plugins"), InstalledDnd).open(PluginId.of("a"))) {
        is Opened.Ready -> opened.table
        is Opened.Refused -> error("Refused: ${opened.issues}")
    }
}

private fun Session.answering(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("Refused: ${answered.reason}")
}

// Loot that names an item another entry replaces is picked up as the one replacing it.
class ReplacedLootPlayedTest {
    @Test
    fun `a treasure naming a replaced potion is found as the potion replacing it`() {
        // Given
        val expected = "Found: Elixir."

        // When
        val actual = listOf("ready:srd52:class/wizard", "name:Ash", "accept", "take")
            .fold(theTable().start(Seed("gate"), emptyMap())) { now, option -> now.answering(option) }.prompt

        // Then
        assertEquals(expected, actual)
    }
}
