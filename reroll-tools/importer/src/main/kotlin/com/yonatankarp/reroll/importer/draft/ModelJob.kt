package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/**
 * What a model is asked for one source: the [system] prompt, the [prompt], the JSON [schema] its answer matches, at
 * most [maxTokens] tokens, the rule system's check of an answer ([validate], as an encoding written ahead of time is
 * checked), and the [review] a second asking makes of an answer that passed it.
 */
class ModelJob(
    val system: String,
    val prompt: String,
    val schema: Value,
    val maxTokens: Int,
    val validate: (Value) -> Checked,
    val review: JobReview,
)
