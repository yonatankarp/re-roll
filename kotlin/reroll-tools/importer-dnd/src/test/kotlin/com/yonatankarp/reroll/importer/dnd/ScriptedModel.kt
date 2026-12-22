package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonValue
import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.model.ModelRequest
import com.yonatankarp.reroll.importer.model.ModelResponse
import com.yonatankarp.reroll.importer.value.Value
import java.io.File

/**
 * A model that gives the answers written in [answers] (a JSON list of `{text, finishReason}`) in turn, keeping each
 * request it is sent; asked once more than it has answers, it fails.
 */
class ScriptedModel(answers: File) : ModelClient {
    private val left = ArrayDeque(
        (jsonValue(answers.readText()) as? Value.Sequence)?.items.orEmpty().filterIsInstance<Value.Mapping>().map { answer ->
            fun text(name: String) = (answer[name] as? Value.Text)?.text.orEmpty()
            ModelResponse(text("text"), text("finishReason"))
        },
    )

    val requests = mutableListOf<ModelRequest>()

    override fun complete(request: ModelRequest): ModelResponse {
        requests += request
        return left.removeFirst()
    }
}
