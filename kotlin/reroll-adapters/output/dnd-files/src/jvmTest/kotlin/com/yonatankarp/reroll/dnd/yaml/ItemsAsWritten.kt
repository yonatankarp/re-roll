package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText

/** D&D's entries, as [DndFiles] reads them, each item kept as it was written, in the order read. */
class ItemsAsWritten : SystemFiles<DndEntry> {
    val items = mutableListOf<Yaml>()

    override fun entry(folder: String, item: Yaml): Decoded<DndEntry> = DndFiles.entry(folder, item).also { items += item }

    override fun rank(plugin: PluginId): Int = DndFiles.rank(plugin)

    override val leftUnread: Set<String> = DndFiles.leftUnread
}

/** Each item of a D&D rules plugin's spells file holding [written], as YAML, in the order written. */
@OptIn(ExperimentalPathApi::class)
fun itemsOf(written: String): List<Yaml> {
    val storage = Files.createTempDirectory("lint").toRealPath()
    storage.resolve("plugins/rules/x").createDirectories()
    storage.resolve("plugins/rules/x/plugin.yaml").writeText("id: x\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
    storage.resolve("plugins/rules/x/spells").createDirectories()
    storage.resolve("plugins/rules/x/spells/a.yaml").writeText(written)
    val catalog = scanPlugins(Folders(storage), listOf("plugins"))
    val files = ItemsAsWritten()
    when (val selection = Selection.of(catalog.installed, PluginId.of("x"), listOf(DndSystem.DEFINITION))) {
        is Selection.Selected -> readContent(Folders(storage), catalog, selection, files, DndFiles)
        is Selection.Refused -> error("Refused: ${selection.findings}")
    }
    storage.deleteRecursively()
    return files.items.toList()
}
