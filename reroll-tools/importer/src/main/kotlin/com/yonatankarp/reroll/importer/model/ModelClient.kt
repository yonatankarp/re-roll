package com.yonatankarp.reroll.importer.model

/** A model that answers requests. One it cannot ask throws a [ModelFailure], so a run stops and says so. */
fun interface ModelClient {
    fun complete(request: ModelRequest): ModelResponse
}
