package com.yonatankarp.reroll.fixtures.d6.bot

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/** The seeds the recorded runs were played from: [prefix], a dash and a number from 0. */
internal class SeedsAfter(private val prefix: String) : SeedSource {
    private var number = 0

    override fun next(): Seed = Seed("$prefix-${number++}")
}
