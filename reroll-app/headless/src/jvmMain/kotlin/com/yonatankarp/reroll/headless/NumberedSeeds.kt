package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/**
 * Seeds numbered from 0 after [prefix] and a dash, `bot-0`, `bot-1` and on for the prefix `bot`, so each run has one
 * of its own and the same runs are played again from the same prefix. The dash and the number make every seed one of
 * at least two characters, so none is ever empty.
 */
class NumberedSeeds(private val prefix: String) : SeedSource {
    private var number = 0

    override fun next(): Seed = Seed("$prefix-${number++}")
}
