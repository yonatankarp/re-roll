package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** A level's scaling numbers: from each key, as secondWind, to a whole number, in the order written. */
internal val SCALING: Reads<Map<ScalingKey, Int>> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> {
            val before = found.flaws.size
            val numbers = value.entries.mapNotNull { (key, number) ->
                val scaling = ScalingKey.parse(key) ?: null.also { found.flaws += Flaw("$at.$key", Problem.InvalidKey) }
                val whole = Values.whole()(number, "$at.$key", found)
                if (scaling != null && whole != null) scaling to whole else null
            }
            numbers.toMap().takeIf { found.flaws.size == before }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.NotRecord(value?.shape ?: Shape.Absent)) }
    }
}
