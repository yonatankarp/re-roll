package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How one value of an entry is read: the value written [at] a place, or null where nothing is, to what it says, or to
 * null with each thing wrong with it added to what is [found]; a piece it does not play is added there too.
 */
internal typealias Reads<T> = (value: Yaml?, at: String, found: Found) -> T?
