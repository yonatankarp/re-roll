package com.yonatankarp.reroll.kernel.dice

/**
 * A text's hash (cyrb128) as 32 lower-case hexadecimal digits, the four words in order, each padded to eight: the same
 * text always gives the same hash, so a text that has not changed since it was last hashed is told by its hash alone.
 */
fun hashText(text: String): String =
    cyrb128(text).run { listOf(a, b, c, d) }.joinToString("") { it.toUInt().toString(16).padStart(8, '0') }

// cyrb128: a fast, non-cryptographic hash of a text's UTF-16 units, also the start of a seeded generator.
internal fun cyrb128(text: String): RngState {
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
