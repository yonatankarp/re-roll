package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.value.Value

/** A request to the model as the fixtures record it, its schema named by its first property. */
fun recorded(request: ModelRequest) = Value.Mapping(
    listOf(
        "system" to Value.Text(request.system),
        "prompt" to Value.Text(request.prompt),
        "schema" to Value.Text(((request.schema as? Value.Mapping)?.get("properties") as? Value.Mapping)?.entries?.first()?.first.orEmpty()),
        "maxTokens" to Value.Number(request.maxTokens.toDouble()),
        "temperature" to Value.Number(request.temperature),
        "seed" to Value.Number(request.seed.toDouble()),
    ),
)
