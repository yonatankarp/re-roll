package com.yonatankarp.reroll.importer.model

import com.yonatankarp.reroll.importer.value.Value

/**
 * One answer asked of a model: its [system] prompt, the [prompt], the JSON [schema] the answer must match, at most
 * [maxTokens] tokens of it, drawn at [temperature] from [seed].
 */
data class ModelRequest(
    val system: String,
    val prompt: String,
    val schema: Value,
    val maxTokens: Int,
    val temperature: Double,
    val seed: Int,
)
