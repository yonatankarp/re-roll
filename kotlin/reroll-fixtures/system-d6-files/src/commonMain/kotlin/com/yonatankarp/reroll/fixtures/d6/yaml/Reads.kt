package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * How one value of a d6 item is read: the value written at a place, or null where nothing is, to what it says, or to
 * null with each thing wrong with it added to the flaws.
 */
internal typealias Reads<T> = (value: Yaml?, at: String, flaws: MutableList<Flaw>) -> T?
