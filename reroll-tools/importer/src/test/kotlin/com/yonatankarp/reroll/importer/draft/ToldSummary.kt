package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value

/** What drafting a book did, as JSON, as the summary's fixtures write it. */
internal fun told(summary: SourceSummary): String {
    fun count(number: Int) = Value.Number(number.toDouble())
    fun names(names: List<String>) = Value.Sequence(names.map(Value::Text))
    return jsonText(
        Value.Mapping(
            listOf(
                "total" to count(summary.total), "written" to count(summary.written), "encoded" to count(summary.encoded),
                "reused" to count(summary.reused), "textOnly" to count(summary.textOnly),
                "skippedAlreadyDone" to count(summary.skippedAlreadyDone), "unparsed" to names(summary.unparsed),
                "invalid" to names(summary.invalid), "duplicates" to names(summary.duplicates),
            ),
        ),
    ) + "\n"
}
