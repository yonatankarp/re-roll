package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/** Seeds numbered after [prefix], a dash and a number from 0, as a composition root gives the bot. */
internal class SeedsAfter(private val prefix: String) : SeedSource {
    private var number = 0

    override fun next(): Seed = Seed("$prefix-${number++}")
}
