package com.yonatankarp.reroll.ui.audio

/** What a sound's bytes read as: an Opus stream in Ogg, or the flaw it is refused for. */
sealed interface OggOpus {
    /**
     * An Opus stream: its [head], its audio [packets] in order, and how many [frames] of what they decode to are heard,
     * the head's pre-skip passed over at the start and the end cut where the last page's granule position says it
     * ends. A part that could not be read is passed over and its flaw told in [skipped].
     */
    class Read(val head: OpusHead, packets: List<ByteArray>, val frames: Long, val skipped: List<OggFlaw>) : OggOpus {
        val packets: List<ByteArray> = packets.toList()
    }

    /** No sound can be read from the bytes, for [flaw]. */
    data class Refused(val flaw: OggFlaw) : OggOpus
}
