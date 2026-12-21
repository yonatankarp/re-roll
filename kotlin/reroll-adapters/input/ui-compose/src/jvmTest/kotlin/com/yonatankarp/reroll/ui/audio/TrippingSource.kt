package com.yonatankarp.reroll.ui.audio

/** A sound that fails one of its own checks the moment it is read, as a decoder's assertion does. */
class TrippingSource : Source {
    override fun read(into: FloatArray, frames: Int): Int = throw AssertionError("A check of this sound failed")
}
