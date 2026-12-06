package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure

/** What comes of reading the content of a run's plugins: its library and its adventures, or everything in the way. */
sealed interface Content<
    out T : ContentEntry,
    out E : SystemEffect,
    out P : SystemPredicate,
    out C : Check,
    out N : Encounter,
    > {
    /** [adventures] holds the adventure of each adventure plugin of the run, by its id, in the order they load. */
    class Read<
        out T : ContentEntry,
        out E : SystemEffect,
        out P : SystemPredicate,
        out C : Check,
        out N : Encounter,
        > internal constructor(
        val library: Library<T>,
        adventures: Map<PluginId, Adventure<E, P, C, N>>,
    ) : Content<T, E, P, C, N> {
        val adventures: Map<PluginId, Adventure<E, P, C, N>> = adventures.toMap()
    }

    /** [issues] is never empty, each in the order it was found. */
    class Refused internal constructor(issues: List<Issue>) : Content<Nothing, Nothing, Nothing, Nothing, Nothing> {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "Content is refused for something" }
        }
    }
}
