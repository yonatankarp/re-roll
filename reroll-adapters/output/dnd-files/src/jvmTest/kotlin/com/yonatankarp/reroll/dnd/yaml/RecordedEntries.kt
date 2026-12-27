package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Derived
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import java.util.Collections
import java.util.WeakHashMap

/**
 * D&D's entries, as [DndFiles] reads them, with the pieces not played yet told beside each one it read well kept for as
 * long as the entry is. An entry is the same only as itself, so each is found again as the very one read.
 */
object RecordedEntries : SystemFiles<DndEntry> {
    private val told: MutableMap<DndEntry, List<NotPlayedYet>> = Collections.synchronizedMap(WeakHashMap())

    override fun entry(folder: String, item: Yaml): Decoded<DndEntry> = DndFiles.entry(folder, item).also {
        when (it) {
            is Decoded.Read -> told[it.value] = it.notPlayed
            is Decoded.Refused -> Unit
        }
    }

    override fun rank(plugin: PluginId): Int = DndFiles.rank(plugin)

    override val leftUnread: Set<String> = DndFiles.leftUnread

    override fun derived(id: ContentId, written: (ContentId) -> Yaml.Mapping?, ids: List<ContentId>): Derived? =
        DndFiles.derived(id, written, ids)

    /** The pieces of [entry] told as not played yet when it was read. */
    fun toldOf(entry: DndEntry): List<NotPlayedYet> = checkNotNull(told[entry]) { "$entry was not read here" }
}

/** The pieces of this entry the rules do not play yet, as they were told when it was read. */
val DndEntry.notPlayed: List<NotPlayedYet> get() = RecordedEntries.toldOf(this)
