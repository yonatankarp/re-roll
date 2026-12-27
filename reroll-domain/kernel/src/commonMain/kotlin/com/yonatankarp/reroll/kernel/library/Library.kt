package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection

/** The content of a run: what its plugins declare, by id. */
class Library<out T : ContentEntry> private constructor(private val playing: Map<ContentId, T>) {
    /**
     * The entry that plays for [id]: the one declared under it, or whatever replaced that one, however many times
     * over. Null for an id nobody declared.
     */
    fun entry(id: ContentId): T? = playing[id]

    /** What comes of putting a run's content together: the library, or everything in the way. */
    sealed interface Result<out T : ContentEntry> {
        class Built<out T : ContentEntry> internal constructor(val library: Library<T>) : Result<T>

        /** [findings] is never empty. */
        class Refused internal constructor(val findings: List<Finding>) : Result<Nothing>
    }

    /** One thing that keeps the content of a run from being read. [plugin] is whose problem it is. */
    sealed interface Finding {
        /** [plugin] declares [entry] under the id of another plugin. */
        data class NotOwn(val plugin: PluginId, val entry: ContentId) : Finding

        /** [plugin] declares [entry] once more than the one time that counts, the first. */
        data class DeclaredTwice(val plugin: PluginId, val entry: ContentId) : Finding

        /** [entry] replaces [replaced], which no plugin of the run declares. */
        data class ReplacesUnknown(val plugin: PluginId, val entry: ContentId, val replaced: ContentId) : Finding

        /** [entry] replaces [replaced], whose plugin [plugin] does not require, directly or through another. */
        data class ReplacesUnrequired(val plugin: PluginId, val entry: ContentId, val replaced: ContentId) : Finding

        /** [entry] replaces an entry of another kind than its own. */
        data class ReplacesAnotherKind(val plugin: PluginId, val entry: ContentId) : Finding

        /** [entry] replaces [replaced], which [by] replaced before it. */
        data class AlreadyReplaced(
            val plugin: PluginId,
            val entry: ContentId,
            val replaced: ContentId,
            val by: ContentId,
        ) : Finding

        /**
         * [through] leads into entries that replace each other in a ring. It is a reference of [from], or [from]
         * itself when what it would replace does, or when it is one of a ring nothing leads into; [from] is null for
         * what [plugin] names outside its entries.
         */
        data class ReplacementCycle(val plugin: PluginId, val through: ContentId, val from: ContentId?) : Finding

        /** [from], or [plugin] outside its entries when null, names [reference], which no plugin of the run declares. */
        data class UnknownReference(val plugin: PluginId, val reference: ContentId, val from: ContentId?) : Finding

        /** [from], or [plugin] outside its entries when null, names [reference], whose plugin [plugin] does not require. */
        data class ReferenceUnrequired(val plugin: PluginId, val reference: ContentId, val from: ContentId?) : Finding
    }

    companion object {
        /**
         * The library of the run [selected]: the entries each of its plugins declares, out of [declared], read
         * plugin by plugin in the order they load and entry by entry as listed, and what else each plugin names,
         * out of [named], held to the rules a reference of an entry is. Plugins outside the run are not read.
         */
        fun <T : ContentEntry> of(
            selected: Selection.Selected,
            declared: Map<PluginId, List<T>>,
            named: Map<PluginId, List<ContentId>>,
        ): Result<T> {
            val findings = mutableListOf<Finding>()
            val entries = LinkedHashMap<ContentId, T>()
            for (plugin in selected.order) {
                for (entry in declared[plugin.id].orEmpty()) {
                    when {
                        entry.id.plugin != plugin.id -> findings += Finding.NotOwn(plugin.id, entry.id)
                        entry.id in entries -> findings += Finding.DeclaredTwice(plugin.id, entry.id)
                        else -> entries[entry.id] = entry
                    }
                }
            }

            // A plugin loads after all it requires, so what each of those reaches is known by then.
            val reach = mutableMapOf<PluginId, Set<PluginId>>()
            for (plugin in selected.order) {
                reach[plugin.id] = plugin.requires.flatMapTo(mutableSetOf(plugin.id)) { reach.getValue(it.plugin) }
            }
            fun PluginId.requires(id: ContentId) = id.plugin in reach.getValue(this)

            val replacedBy = mutableMapOf<ContentId, ContentId>()
            for (entry in entries.values) {
                val replaced = entry.replaces ?: continue
                val owner = entry.id.plugin
                val by = replacedBy[replaced]
                when {
                    replaced !in entries -> findings += Finding.ReplacesUnknown(owner, entry.id, replaced)
                    !owner.requires(replaced) -> findings += Finding.ReplacesUnrequired(owner, entry.id, replaced)
                    replaced.kind != entry.id.kind -> findings += Finding.ReplacesAnotherKind(owner, entry.id)
                    by != null -> findings += Finding.AlreadyReplaced(owner, entry.id, replaced, by)
                    else -> replacedBy[replaced] = entry.id
                }
            }

            // The id that plays for [id], or null when its replacements come back on themselves.
            fun playing(id: ContentId): ContentId? {
                val seen = mutableSetOf<ContentId>()
                var current = id
                while (true) {
                    val next = replacedBy[current] ?: return current
                    if (!seen.add(current)) return null
                    current = next
                }
            }

            // The entries of the ring [id] is in, [id] last.
            fun ringOf(id: ContentId) =
                generateSequence(replacedBy.getValue(id)) { replacedBy.getValue(it) }.takeWhile { it != id } + id

            // The entries of the rings something leads into, which are found where it does.
            val ledInto = mutableSetOf<ContentId>()

            fun check(plugin: PluginId, reference: ContentId, from: ContentId?) {
                val plays = playing(reference)
                when {
                    plays == null -> {
                        findings += Finding.ReplacementCycle(plugin, reference, from)
                        ledInto += ringOf(reference)
                    }
                    plays !in entries -> findings += Finding.UnknownReference(plugin, reference, from)
                    !plugin.requires(reference) -> findings += Finding.ReferenceUnrequired(plugin, reference, from)
                }
            }

            // A replaced entry never plays, so what it names is not followed.
            for (entry in entries.values) {
                if (entry.id in replacedBy) continue
                val owner = entry.id.plugin
                val replaced = entry.replaces
                if (replaced != null && playing(replaced) == null) {
                    findings += Finding.ReplacementCycle(owner, entry.id, entry.id)
                    ledInto += ringOf(replaced)
                }
                for (reference in entry.references) check(owner, reference, entry.id)
            }
            for (plugin in selected.order) {
                for (reference in named[plugin.id].orEmpty()) check(plugin.id, reference, null)
            }

            // Nothing is replaced without a word: each entry of a ring nothing leads into is found in itself. An entry
            // is replaced once at most, so no chain of replacements runs into a ring: what plays under no id is in one.
            for (id in entries.keys) {
                if (playing(id) == null && id !in ledInto) findings += Finding.ReplacementCycle(id.plugin, id, id)
            }

            if (findings.isNotEmpty()) return Result.Refused(findings.toList())
            return Result.Built(
                Library(entries.keys.mapNotNull { id -> playing(id)?.let { id to entries.getValue(it) } }.toMap()),
            )
        }
    }
}
