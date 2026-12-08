package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.run.start.Seed
import java.util.UUID

/** A fresh seed for every run a player starts: the first eight characters of a random UUID, short enough to read out. */
object RandomSeeds : SeedSource {
    override fun next(): Seed = Seed(UUID.randomUUID().toString().take(SEED_LENGTH))

    private const val SEED_LENGTH = 8
}
