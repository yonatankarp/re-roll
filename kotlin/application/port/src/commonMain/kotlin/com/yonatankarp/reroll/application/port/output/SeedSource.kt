package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.run.start.Seed

/** Where the seed of each new run comes from. */
interface SeedSource {
    /** The seed for the next run. */
    fun next(): Seed
}
