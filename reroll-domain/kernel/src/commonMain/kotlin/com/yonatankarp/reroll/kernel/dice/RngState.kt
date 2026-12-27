package com.yonatankarp.reroll.kernel.dice

/** The state of an sfc32 generator. It uses only integer operations, so every platform gives the same sequence. */
data class RngState(val a: Int, val b: Int, val c: Int, val d: Int) {
    internal fun next(): Pair<RngState, UInt> {
        val value = a + b + d
        return RngState(b xor (b ushr 9), c + (c shl 3), c.rotateLeft(21) + value, d + 1) to value.toUInt()
    }

    companion object {
        fun fromSeed(seed: String): RngState {
            var state = cyrb128(seed)
            repeat(12) { state = state.next().first }
            return state
        }
    }
}
