package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * What a rule system supplies for its plugins' content to be read from YAML files: how an item of a file in one of
 * its content folders becomes its entry. Which folders those are, and the kind of id each holds, the system's
 * definition says.
 */
interface SystemFiles<out T : ContentEntry> {
    /** The entry [item] of a file in [folder], one of the system's content folders, or each thing wrong with it. */
    fun entry(folder: String, item: Yaml): Decoded<T>
}
