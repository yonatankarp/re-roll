package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** The name of the pool a feature counts its uses in, as second-wind: not blank. */
internal val POOL: Reads<Pool> = { value, at, found ->
    Values.text(value, at, found)?.let { Pool.parse(it) ?: null.also { found.flaws += Flaw(at, Problem.Blank) } }
}
