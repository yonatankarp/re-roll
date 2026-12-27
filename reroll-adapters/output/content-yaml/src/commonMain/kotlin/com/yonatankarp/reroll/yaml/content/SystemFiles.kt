package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * What a rule system supplies for its plugins' content to be read from YAML files: how an item of a file in one of
 * its content folders becomes its entry, and how its plugins rank where their entries share a name. Which folders
 * those are, and the kind of id each holds, the system's definition says.
 */
interface SystemFiles<out T : ContentEntry> {
    /**
     * The entry [item] of a file in [folder], one of the system's content folders, or each thing wrong with it. What
     * the item writes that the system reads and does not play yet is told with the entry, never refused.
     */
    fun entry(folder: String, item: Yaml): Decoded<T>

    /**
     * The folders of a rules plugin that hold no kind the system reads, which a run leaves unread instead of refusing
     * them. Only a rules plugin's are: the same folder in an adventure is no content folder of the system's, so it
     * still refuses the adventure's run, deliberately, as an adventure's own content is what it plays. None unless the
     * system says.
     */
    val leftUnread: Set<String> get() = emptySet()

    /**
     * Where [plugin]'s entries rank, lower first, among the plugins of a run that neither are the adventure played nor
     * are named by its `precedence`; those of one rank go by id. Every plugin ranks alike unless the system says.
     */
    fun rank(plugin: PluginId): Int = 0

    /**
     * The entry [id] names when no plugin declares it and the system makes it from an entry that is declared, as one
     * version of an item that has several; null when it makes none, as by default. [written] gives the entry playing
     * under an id as its file writes it, or null for an id nothing declares; [ids] are the ids that play under their
     * own, ranked as the system ranks its plugins and then by id. What it makes is read through [entry] as one of the
     * folder of its kind, told in the file and at the place of the entry it is made from.
     */
    fun derived(id: ContentId, written: (ContentId) -> Yaml.Mapping?, ids: List<ContentId>): Derived? = null
}
