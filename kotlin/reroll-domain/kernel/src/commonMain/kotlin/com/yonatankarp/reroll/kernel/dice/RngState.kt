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

// cyrb128: a fast, non-cryptographic hash.
private fun cyrb128(text: String): RngState {
    val m1 = 597399067
    val m2 = 2869860233u.toInt()
    val m3 = 951274213
    val m4 = 2716044179u.toInt()
    var h1 = 1779033703
    var h2 = 3144134277u.toInt()
    var h3 = 1013904242
    var h4 = 2773480762u.toInt()
    for (unit in text) {
        val code = unit.code
        h1 = h2 xor ((h1 xor code) * m1)
        h2 = h3 xor ((h2 xor code) * m2)
        h3 = h4 xor ((h3 xor code) * m3)
        h4 = h1 xor ((h4 xor code) * m4)
    }
    h1 = (h3 xor (h1 ushr 18)) * m1
    h2 = (h4 xor (h2 ushr 22)) * m2
    h3 = (h1 xor (h3 ushr 17)) * m3
    h4 = (h2 xor (h4 ushr 19)) * m4
    h1 = h1 xor h2 xor h3 xor h4
    return RngState(h1, h2 xor h1, h3 xor h1, h4 xor h1)
}
