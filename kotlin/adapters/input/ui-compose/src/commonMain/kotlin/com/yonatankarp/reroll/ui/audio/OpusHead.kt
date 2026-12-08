package com.yonatankarp.reroll.ui.audio

import kotlin.math.pow

/**
 * The head an Ogg Opus stream opens with: its [channels], one or two, the [preSkip], how many frames its decoder gives
 * before the sound begins, and the [gain] to play it at, in 256ths of a decibel.
 */
class OpusHead private constructor(val channels: Int, val preSkip: Int, val gain: Int) {
    /** The head's gain as the factor each sample is multiplied by. */
    val loudness: Float get() = 10.0.pow(gain / GAIN_STEPS_PER_TENFOLD).toFloat()

    companion object {
        private const val SIZE = 19
        private const val MAGIC = "OpusHead"

        // 20 decibels make a tenfold amplitude, and the gain counts 256ths of a decibel.
        private const val GAIN_STEPS_PER_TENFOLD = 20.0 * 256

        /**
         * The head [packet] holds, or none when it is not one this game plays: not an Opus head, a version whose
         * layout differs, or channels other than one or two in Opus's own order (family 0); a sound of more channels,
         * which needs Opus's other channel families, is not played.
         */
        fun parse(packet: ByteArray): OpusHead? {
            if (packet.size < SIZE || packet.decodeToString(0, MAGIC.length) != MAGIC) return null
            val version = packet[8].toInt() and 0xFF
            val channels = packet[9].toInt() and 0xFF
            val family = packet[18].toInt() and 0xFF
            if (version and MAJOR_VERSION != 0 || channels !in 1..2 || family != 0) return null
            val preSkip = (packet[10].toInt() and 0xFF) or ((packet[11].toInt() and 0xFF) shl 8)
            val gain = ((packet[16].toInt() and 0xFF) or (packet[17].toInt() shl 8)).toShort().toInt()
            return OpusHead(channels, preSkip, gain)
        }

        // A head of a later major version may be laid out otherwise; the minor versions keep this layout.
        private const val MAJOR_VERSION = 0xF0
    }
}
