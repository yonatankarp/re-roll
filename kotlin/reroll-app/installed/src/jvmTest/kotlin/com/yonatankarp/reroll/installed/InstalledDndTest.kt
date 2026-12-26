package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.CopyActionResult
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a's +1 version of its magic plate, made as Plate Armor, which its encounter's loot names. */
private const val NAMED_PLATE = "a:item/ward-plate--1--plate-armor"

/** The adventure a, which requires the SRD 5.2 and holds the magic plate, its encounter's loot naming its version. */
private val ADVENTURE = mapOf(
    "plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
        "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: shipped\n",
    "adventure.yaml" to "title: T\nstartScene: start\n",
    "scenes.yaml" to "- { id: start, text: S }\n",
    "equipment/m.yaml" to "- { id: 'a:item/ward-plate', name: Ward Plate, type: magicItem, category: armor, rarity: rare, " +
        "text: T, bonuses: [{ to: ac, amount: 1 }] }\n",
    "encounters.yaml" to "- { id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], loot: { items: ['$NAMED_PLATE'] } }\n",
)

/** A storage holding the SRD 5.2 as it ships beside the adventure a. */
@OptIn(ExperimentalPathApi::class)
private fun aShelf(): Path {
    val storage = Files.createTempDirectory("installed-dnd").toRealPath()
    Runtime.getRuntime().addShutdownHook(Thread { storage.deleteRecursively() })
    val repository = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })
    val srd = repository.resolve("plugins/rules/srd52")
    // Its book library is no content, and copying its many files would slow the tests.
    srd.copyToRecursively(storage.resolve("plugins/rules/srd52").createParentDirectories(), followLinks = false) { source, target ->
        if (source == srd.resolve("library")) CopyActionResult.SKIP_SUBTREE
        else source.copyToIgnoringExistingDirectory(target, followLinks = false)
    }
    for ((name, text) in ADVENTURE) {
        val file = storage.resolve("plugins/adventures/a/$name")
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

// D&D as the game is installed with it plays a run by all the content the run read, a version of a magic item the
// adventure names among it.
class InstalledDndTest {
    @Test
    fun `a version of a magic item the adventure names is armour the party stows when found`() {
        // Given
        val plate = requireNotNull(ContentId.parse(NAMED_PLATE))
        val adventure = PluginId.of("a")
        val storage = aShelf()
        val catalog = scanPlugins(Folders(storage), listOf("plugins"))
        val content = when (val selection = Selection.of(catalog.installed, adventure, listOf(InstalledDnd.definition))) {
            is Selection.Selected -> readContent(Folders(storage), catalog, selection, InstalledDnd.files, InstalledDnd.story)
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }
        val read = when (content) {
            is Content.Read -> content
            is Content.Refused -> error("Refused: ${content.issues}")
        }
        val expected = listOf(plate)

        // When
        val actual = when (val bound = InstalledDnd.bound(adventure, read.adventures.getValue(adventure), read, BookSections.under(Folders(storage), listOf("plugins")))) {
            is Bound.Ready -> {
                val dice = SeededDice(RngState.fromSeed("installed"))
                val party = listOf(RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player))
                val run = bound.system.createRun(RunSetup(mapOf(SystemSetting.Id("difficulty") to Option.Id("normal")), party, dice))
                bound.system.applyEffect(DndEffect.Treasure(Coins.None, listOf(plate)), run, dice).events
                    .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.TreasureFound>()
                    .single().stowed
            }
            is Bound.Refused -> error("Refused: ${bound.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }
}
