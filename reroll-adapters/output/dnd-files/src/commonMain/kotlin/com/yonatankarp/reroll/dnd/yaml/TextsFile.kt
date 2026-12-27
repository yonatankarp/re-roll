package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** A map of texts by name, as the columns of a row. */
internal val TEXTS: Reads<Map<String, String>> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> {
            val before = found.flaws.size
            val read = value.entries.mapNotNull { (key, each) -> Values.text(each, "$at.$key", found)?.let { key to it } }.toMap()
            read.takeIf { found.flaws.size == before }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Map, value?.shape ?: Shape.Absent)) }
    }
}
