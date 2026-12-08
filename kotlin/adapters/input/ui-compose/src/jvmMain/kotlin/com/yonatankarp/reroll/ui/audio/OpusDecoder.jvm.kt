package com.yonatankarp.reroll.ui.audio

import org.concentus.OpusException

/** The desktop decodes Opus with Concentus, the Java port of the Opus reference library. */
actual fun opusDecoder(channels: Int): OpusDecoder? = ConcentusDecoder(channels)

private class ConcentusDecoder(channels: Int) : OpusDecoder {
    private val decoder = org.concentus.OpusDecoder(RATE, channels)

    // A damaged packet can trip the decoder anywhere in its arithmetic, or one of its own checks, which throw an
    // AssertionError whether or not assertions are on, so whatever it throws marks the packet damaged.
    override fun decode(packet: ByteArray, into: ShortArray): Int = try {
        decoder.decode(packet, 0, packet.size, into, 0, MOST_FRAMES_IN_A_PACKET, false)
    } catch (_: OpusException) {
        DAMAGED
    } catch (_: RuntimeException) {
        DAMAGED
    } catch (_: AssertionError) {
        DAMAGED
    }

    override fun reset() = decoder.resetState()

    private companion object {
        const val RATE = 48_000
        const val DAMAGED = -1
    }
}
