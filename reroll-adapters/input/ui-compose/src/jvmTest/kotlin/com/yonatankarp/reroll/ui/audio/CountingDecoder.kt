package com.yonatankarp.reroll.ui.audio

/**
 * A decoder that makes every packet 960 frames whose sample is the frame's place in the stream, counted from nought in
 * every channel, so where a sound begins and ends can be read off its samples; the packets at [damaged] are refused.
 */
class CountingDecoder(private val channels: Int = 1, private val damaged: Set<Int> = emptySet()) : OpusDecoder {
    private var packets = 0
    private var frames = 0

    override fun decode(packet: ByteArray, into: ShortArray): Int {
        if (packets++ in damaged) return -1
        for (frame in 0 until PACKET) for (channel in 0 until channels) into[frame * channels + channel] = (frames + frame).toShort()
        frames += PACKET
        return PACKET
    }

    override fun reset() {
        packets = 0
        frames = 0
    }

    companion object {
        /** Frames in each packet, 20 milliseconds. */
        const val PACKET = 960
    }
}
