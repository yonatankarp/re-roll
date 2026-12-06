package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * What a rule system supplies for its plugins' content to be read from YAML files: how an item of a file in one of
 * its content folders becomes its entry. Which folders those are, and the kind of id each holds, the system's
 * definition says.
 */
interface SystemFiles<out T : ContentEntry> {
    /** The entry [item] of a file in [folder], one of the system's content folders, or each thing wrong with it. */
    fun entry(folder: String, item: Yaml): Decoded<T>

    /** What a rule system makes of one item of a content file. */
    sealed interface Decoded<out T : ContentEntry> {
        class Entry<out T : ContentEntry>(val entry: T) : Decoded<T>

        /** Each thing wrong with the item, at its place in the item, in the order the system checks them. */
        class Refused(flaws: List<Flaw>) : Decoded<Nothing> {
            val flaws: List<Flaw> = flaws.toList()

            init {
                require(this.flaws.isNotEmpty()) { "An entry is refused for something" }
            }
        }
    }
}
