package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/**
 * A model asked again to judge an answer that passed the rule system's check, where the answer [applies]: under its
 * own [system] prompt, a [prompt] made from the answer, and the JSON [schema] of its verdict, which the rule system
 * reads ([judge], given null where the verdict is not JSON). A problem it finds is told under its [name].
 */
class JobReview(
    val name: String,
    val system: String,
    val schema: Value,
    val applies: (Value) -> Boolean,
    val prompt: (Value) -> String,
    val judge: (Value?) -> Verdict,
)
