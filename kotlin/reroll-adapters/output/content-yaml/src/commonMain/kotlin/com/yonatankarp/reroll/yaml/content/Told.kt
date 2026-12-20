package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.adventure.StoryRead
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** What one item or file of a plugin's content gives: an entry handed to the library, or a finding in a [Found]. */
internal sealed interface Told<out T : ContentEntry> {
    /**
     * [entry], declared by [plugin] in [file], a file of a folder of the content [kind], read from [written]: the item
     * as written, or, for an entry that plays as another, as that entry fills what it leaves out. [notPlayed] holds
     * each piece of it the system does not play yet, at its place in the file, the [place]th item, counted from 0.
     */
    class Handed<out T : ContentEntry>(
        val plugin: PluginId,
        val entry: T,
        val file: String,
        val kind: ContentKind,
        val written: Yaml,
        val notPlayed: List<NotPlayedYet>,
        val place: Int,
    ) : Told<T>

    /** What is wrong with a [file] of [plugin]'s content, or with an item in it. */
    sealed interface Found : Told<Nothing> {
        val plugin: PluginId
        val file: String
        val message: String
        val issue: Issue get() = Issue(plugin.value, file, message)
    }

    /** A folder of no content kind of the [system]. */
    data class UnknownFolder(
        override val plugin: PluginId,
        override val file: String,
        val folder: String,
        val system: PluginId,
    ) : Found {
        override val message: String get() = "unknown content folder \"$folder\" for system $system"
    }

    /** A YAML file in the plugin's own folder that is neither its manifest nor, in an adventure, a story file. */
    data class UnknownFile(override val plugin: PluginId, override val file: String) : Found {
        override val message: String get() = "unknown file"
    }

    /** What is wrong with the story of the adventure [plugin], in the [file] it is in. */
    data class InStory(
        override val plugin: PluginId,
        override val file: String,
        val finding: StoryRead.Finding,
    ) : Found {
        override val message: String get() = finding.message
    }

    data class NotYaml(override val plugin: PluginId, override val file: String) : Found {
        override val message: String get() = "content files must be .yaml"
    }

    /** Not one YAML document, or no file that can be read. The [reason] is the reader's own. */
    data class Unreadable(override val plugin: PluginId, override val file: String, val reason: String) : Found {
        override val message: String get() = "cannot read: $reason"
    }

    data class NotAList(override val plugin: PluginId, override val file: String) : Found {
        override val message: String get() = "must be a list"
    }

    /** The [item]th item of the file, counted from 0, as the system found it wrong. */
    data class Malformed(
        override val plugin: PluginId,
        override val file: String,
        val item: Int,
        val flaw: Flaw,
    ) : Found {
        override val message: String
            get() = Flaw(if (flaw.at.isEmpty()) "$item" else "$item.${flaw.at}", flaw.problem).message
    }

    /** The entry written as [entry] plays as [target], which no entry is, or none that does not play as another. */
    data class PlaysAsUnknown(
        override val plugin: PluginId,
        override val file: String,
        val entry: String,
        val target: String,
    ) : Found {
        override val message: String get() = "$entry: plays as unknown entry \"$target\""
    }

    /** The entry written as [entry] plays as [target], of a plugin its own does not require. */
    data class PlaysAsUnrequired(
        override val plugin: PluginId,
        override val file: String,
        val entry: String,
        val target: ContentId,
    ) : Found {
        override val message: String get() = "$entry: plays as \"$target\" without requiring its plugin"
    }

    /** The entry written as [entry] plays as an entry of another kind. */
    data class PlaysAsAnotherKind(override val plugin: PluginId, override val file: String, val entry: String) : Found {
        override val message: String get() = "$entry: plays as a different kind"
    }

    /** An entry of another kind than its folder's: it is not handed to the library. */
    data class KindNotFolder(
        override val plugin: PluginId,
        override val file: String,
        val entry: ContentId,
        val kind: ContentKind,
    ) : Found {
        init {
            require(entry.kind != kind.idPrefix) { "An entry of its folder's kind belongs there" }
        }

        override val message: String get() = notOwn(plugin, entry, kind)
    }
}

/** What an author is told of an entry whose id is not of its plugin and the kind of its folder. */
internal fun notOwn(plugin: PluginId, entry: ContentId, kind: ContentKind): String =
    "id \"$entry\" must start with \"$plugin:${kind.idPrefix}/\""

/**
 * What [item], the [place]th item of the file [file] of [plugin], a file of the system's content folder [folder] of
 * the content [kind], gives: the entry [files] reads from it, or each thing wrong with it.
 */
internal fun <T : ContentEntry> toldOf(
    files: SystemFiles<T>,
    plugin: PluginId,
    file: String,
    folder: String,
    kind: ContentKind,
    place: Int,
    item: Yaml,
): List<Told<T>> = when (val decoded = files.entry(folder, item)) {
    is Decoded.Refused -> decoded.flaws.map { Told.Malformed(plugin, file, place, it) }
    is Decoded.Read -> listOf(
        if (decoded.value.id.kind != kind.idPrefix) Told.KindNotFolder(plugin, file, decoded.value.id, kind)
        else Told.Handed(plugin, decoded.value, file, kind, item, decoded.notPlayed.map { it.within("$place") }, place),
    )
}
