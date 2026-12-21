package com.yonatankarp.reroll.importer.model

/** A model's answer: its [text] and why it stopped ([finishReason], `length` where it was cut off). */
data class ModelResponse(val text: String, val finishReason: String)
