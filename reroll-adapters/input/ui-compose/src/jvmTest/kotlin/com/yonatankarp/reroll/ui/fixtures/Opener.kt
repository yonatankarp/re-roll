package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.OpenContentFolder

/** Showing a content folder, which counts how often it is shown, or throws what [said] says where it cannot be. */
class Opener(private val said: String? = null) : OpenContentFolder {
    var shown = 0
        private set

    override fun invoke() {
        said?.let { throw IllegalStateException(it) }
        shown++
    }
}
