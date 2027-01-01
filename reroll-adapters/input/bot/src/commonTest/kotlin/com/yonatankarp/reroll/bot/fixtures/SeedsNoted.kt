package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.fixtures.seed.SeedsAfter
import com.yonatankarp.reroll.run.start.Seed

/** The seeds numbered after [prefix], as [SeedsAfter] gives them, each kept in [given] in its turn. */
internal class SeedsNoted(prefix: String) : SeedSource {
    private val seeds = SeedsAfter(prefix)
    val given = mutableListOf<String>()

    override fun next(): Seed = seeds.next().also { given += it.toString() }
}
