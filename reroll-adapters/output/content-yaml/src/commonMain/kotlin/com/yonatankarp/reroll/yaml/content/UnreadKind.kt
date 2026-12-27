package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * A content kind no rule system reads yet, by the [idPrefix] its entries' ids carry, and how one of its entries is held
 * to its shape: [entry] gives each thing wrong with an item of one of its files, or reads it.
 */
class UnreadKind(val idPrefix: String, val entry: (Yaml) -> Decoded<*>)
