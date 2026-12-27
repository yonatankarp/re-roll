package com.yonatankarp.reroll.ui.audio

/** Each byte's CRC under the Ogg polynomial, 0x04C11DB7, its bits read from the highest, as Ogg checks its pages. */
private val table = IntArray(256) { byte ->
    var crc = byte shl 24
    repeat(8) { crc = if (crc < 0) (crc shl 1) xor 0x04C11DB7 else crc shl 1 }
    crc
}

/**
 * The checksum of the Ogg page in [bytes] from [from] to [to], its own checksum field, the four bytes at
 * [from] + 22, read as zeros, as the page's writer counted it.
 */
internal fun oggCrc(bytes: ByteArray, from: Int, to: Int): Int {
    var crc = 0
    for (at in from until to) {
        val byte = if (at - from in CRC_FIELD) 0 else bytes[at].toInt() and 0xFF
        crc = (crc shl 8) xor table[((crc ushr 24) xor byte) and 0xFF]
    }
    return crc
}

private val CRC_FIELD = 22..25
