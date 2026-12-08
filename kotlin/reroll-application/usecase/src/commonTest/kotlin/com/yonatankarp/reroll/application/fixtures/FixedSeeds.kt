package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed

/** The seeds given, one for each run in turn. It counts how many it has handed out. */
internal class FixedSeeds(vararg seeds: String) : SeedSource {
    private val left = ArrayDeque(seeds.map(::Seed))
    var drawn = 0
        private set

    override fun next(): Seed {
        drawn++
        return left.removeFirst()
    }
}
