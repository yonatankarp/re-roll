package com.yonatankarp.reroll.yaml.system

import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How one value of a rule system's entry or story part is read: the value written [at] a place, or null where nothing
 * is, to what it says, or to null with each thing wrong with it added to what is [found]; a piece it does not play is
 * added there too.
 */
typealias Reads<T> = (value: Yaml?, at: String, found: Found) -> T?
