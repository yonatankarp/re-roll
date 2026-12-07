package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/** Gives the seed [seed] for every run. */
internal class OneSeed(private val seed: String) : SeedSource {
    override fun next(): Seed = Seed(seed)
}
