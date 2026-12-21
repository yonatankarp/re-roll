package com.yonatankarp.reroll.importer.draft

/** Whether a draft's entry plays its rules ([Encoded]) or only tells them ([TextOnly]), by the [word] its file says. */
enum class DraftStatus(val word: String) {
    Encoded("encoded"),
    TextOnly("textOnly"),
}
