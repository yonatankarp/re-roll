package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.model.ModelResponse

/** A model that gives its [answers] in turn, keeping each request it is sent; asked once more than it has answers, it fails. */
class AnsweringModel(answers: List<ModelResponse>) : ModelClient {
    private val left = ArrayDeque(answers)

    val requests = mutableListOf<ModelRequest>()

    override fun complete(request: ModelRequest): ModelResponse {
        requests += request
        return left.removeFirst()
    }
}
