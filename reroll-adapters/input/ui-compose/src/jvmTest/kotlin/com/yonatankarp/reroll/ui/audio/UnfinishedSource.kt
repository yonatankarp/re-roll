package com.yonatankarp.reroll.ui.audio

/** A sound whose reading was never written: each read throws an error that is neither an exception nor a failed check. */
class UnfinishedSource : Source {
    override fun read(into: FloatArray, frames: Int): Int = throw NotImplementedError(UNFINISHED)

    companion object {
        const val UNFINISHED = "This sound was never finished"
    }
}
