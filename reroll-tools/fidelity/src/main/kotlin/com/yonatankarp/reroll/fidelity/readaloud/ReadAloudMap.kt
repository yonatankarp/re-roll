package com.yonatankarp.reroll.fidelity.readaloud

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue

/** The map of a `map.json`'s [text]: each scene's id to where its read-aloud text is. One that cannot be read is refused. */
fun readAloudMap(text: String): Map<String, ReadAloudSource> {
    val map = readYamlValue(text) as? Value.Mapping ?: throw IllegalArgumentException("The map must name scenes")
    return map.entries.associate { (scene, written) ->
        val source = written as? Value.Mapping ?: throw IllegalArgumentException("Scene $scene's source must be a map")
        val heading = source["heading"] as? Value.Text ?: throw IllegalArgumentException("Scene $scene names no heading")
        val boxes = indexes(source["boxes"]) ?: throw IllegalArgumentException("Scene $scene names no boxes")
        scene to ReadAloudSource(heading.text, boxes, source["paragraphs"]?.let { indexes(it) ?: throw IllegalArgumentException("Scene $scene's paragraphs must be indexes") })
    }
}

// A list of indexes, or null where [written] is not one.
private fun indexes(written: Value?): List<Int>? = (written as? Value.Sequence)?.items?.map { item ->
    val number = (item as? Value.Number)?.number ?: return null
    if (number < 0 || number != Math.floor(number)) return null
    number.toInt()
}
