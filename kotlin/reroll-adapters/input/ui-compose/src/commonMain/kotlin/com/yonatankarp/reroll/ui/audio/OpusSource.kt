package com.yonatankarp.reroll.ui.audio

/**
 * The Opus [stream] played through [decoder], a packet decoded only when its frames are wanted, so a long piece is
 * never held decoded whole: the head's pre-skip passed over, the end cut where the stream says it ends, at the head's
 * gain, a sound of one channel in both. A [looping] sound starts again from its beginning when it ends. A damaged
 * packet ends the sound there.
 */
class OpusSource(private val stream: OggOpus.Read, private val decoder: OpusDecoder, private val looping: Boolean = false) : Source {
    private val channels = stream.head.channels
    private val loudness = stream.head.loudness
    private val decoded = ShortArray(MOST_FRAMES_IN_A_PACKET * channels)
    private var next = 0
    private var held = 0
    private var taken = 0
    private var toSkip = stream.head.preSkip
    private var remaining = stream.frames
    private var broken = false

    override fun read(into: FloatArray, frames: Int): Int {
        var written = 0
        while (written < frames) {
            if (remaining == 0L && !(looping && startAgain())) break
            if (taken == held && !decodeNext()) break
            val passed = minOf(toSkip, held - taken)
            taken += passed
            toSkip -= passed
            val count = minOf(frames - written, held - taken, minOf(remaining, Int.MAX_VALUE.toLong()).toInt())
            for (frame in 0 until count) {
                val left = decoded[(taken + frame) * channels] * loudness / FULL_SCALE
                val right = decoded[(taken + frame) * channels + channels - 1] * loudness / FULL_SCALE
                into[(written + frame) * 2] = left
                into[(written + frame) * 2 + 1] = right
            }
            taken += count
            written += count
            remaining -= count
        }
        return written
    }

    /** Decodes the next packet, or tells there is none, or that it was damaged. */
    private fun decodeNext(): Boolean {
        if (broken || next == stream.packets.size) return false
        val count = decoder.decode(stream.packets[next++], decoded)
        broken = count < 0
        held = maxOf(count, 0)
        taken = 0
        return !broken
    }

    /** Back to the stream's first packet, once there was something to hear and nothing broke. */
    private fun startAgain(): Boolean {
        if (broken || stream.frames == 0L) return false
        decoder.reset()
        next = 0
        held = 0
        taken = 0
        toSkip = stream.head.preSkip
        remaining = stream.frames
        return true
    }

    private companion object {
        const val FULL_SCALE = 32768f
    }
}
