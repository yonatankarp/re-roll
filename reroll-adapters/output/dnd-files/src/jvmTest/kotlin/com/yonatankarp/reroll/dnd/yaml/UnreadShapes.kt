package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.readYaml

/** What is wrong with the [entry], written as YAML, as one of D&D's [folder] of a kind no rule reads, each in words. */
fun flawsOf(folder: String, entry: String): List<String> =
    when (val read = UNREAD_KINDS.getValue(folder).entry(requireNotNull(readYaml(entry)))) {
        is Decoded.Read -> emptyList()
        is Decoded.Refused -> read.flaws.map { it.message }
    }

/** A lookup of one row whose cell carries a mark, with the [footnotes] written. */
fun aLookup(footnotes: String) =
    "{ id: 'a:lookup/moods', name: Moods, keyedBy: Hue, columns: [Mood], rows: [{ key: Red, cells: ['Calm*'] }], footnotes: $footnotes, source: A Book }"

/** A d6 table of one row, with the [rows] written in its place where given. */
fun aTable(rows: String = "[{ min: 1, max: 6, cells: [Gold] }]", die: String = "d6") =
    "{ id: 'a:table/loot', name: Loot, die: '$die', columns: [Treasure], rows: $rows, source: A Book }"
