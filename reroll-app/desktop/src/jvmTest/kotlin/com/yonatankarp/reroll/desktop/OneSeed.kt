package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/** Gives the seed [seed] for every run, so a run is played as a recorded one was. */
internal class OneSeed(private val seed: String) : SeedSource {
    override fun next(): Seed = Seed(seed)
}
