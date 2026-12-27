package com.yonatankarp.reroll.ui.audio

/** Turns an Opus stream's packets, one after another, into its samples at 48,000 frames a second. */
interface OpusDecoder {
    /**
     * The samples of [packet] written to [into], the channels of each frame side by side: how many frames it held, or
     * a negative number when the packet is damaged.
     */
    fun decode(packet: ByteArray, into: ShortArray): Int

    /** Forgets the packets decoded so far, so the stream can be decoded again from its first. */
    fun reset()
}

/** The most frames an Opus packet holds: 120 milliseconds at 48,000 a second. */
const val MOST_FRAMES_IN_A_PACKET = 5760

/** This platform's decoder of an Opus stream of [channels], or none where the platform decodes none yet. */
expect fun opusDecoder(channels: Int): OpusDecoder?
