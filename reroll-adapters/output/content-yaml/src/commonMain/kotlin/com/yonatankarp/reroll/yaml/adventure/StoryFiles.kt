package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * What a rule system supplies for its parts of an adventure to be read from YAML files: its own effects, predicates,
 * checks and encounters. Each is asked once for each part the story files hold, of the story's parts that read well.
 * A flaw is at its place inside the part; the adapter says where the part is. A part the system cannot play at all is
 * refused, never read as something else in its place, so the adventure plays as written or not at all; only a piece
 * of a part whose rest plays as written is told as not played yet.
 */
interface StoryFiles<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> {
    /** The system's effect called [name], with [args] as written, or null when the system has no such effect. */
    fun effect(name: String, args: Yaml): Decoded<E>?

    /** The system's predicate called [name], with [args] as written, or null when the system has no such predicate. */
    fun predicate(name: String, args: Yaml): Decoded<P>?

    /** What a scene's check choice asks the system to resolve. */
    fun check(check: Yaml): Decoded<C>

    /** An encounter of an adventure: all that is written of it but what the story does when it ends. */
    fun encounter(encounter: Yaml.Mapping): Decoded<N>

    /**
     * Each piece of [encounter], as [encounter] read it, that the system does not play yet once it is weighed against
     * the entries of the run, each found by its id through [entry] (null for none), at its place in the encounter:
     * none unless the system says so.
     */
    fun weighed(encounter: @UnsafeVariance N, entry: (ContentId) -> ContentEntry?): List<NotPlayedYet> = emptyList()
}
