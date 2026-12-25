package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.yamlText
import com.yonatankarp.reroll.kernel.dice.hashText

/**
 * A draft as its file holds it: the [sourceHash] of the text it was made from, so a run can tell it is still current,
 * its [status], the [notes] on what it could not play, and the [entry] itself.
 */
class DraftFile(val sourceHash: String, val status: DraftStatus, val notes: List<String>, val entry: Value) {
    /** The draft's file. */
    fun text(): String = yamlText(
        Value.Mapping(
            listOf(
                "sourceHash" to Value.Text(sourceHash),
                "status" to Value.Text(status.word),
                "notes" to Value.Sequence(notes.map(Value::Text)),
                "entry" to entry,
            ),
        ),
    )
}

/** The hash a draft made from [text] records, the same whichever line ends the text was saved with. */
internal fun sourceHashOf(text: String): String = hashText(text.replace("\r\n", "\n"))
