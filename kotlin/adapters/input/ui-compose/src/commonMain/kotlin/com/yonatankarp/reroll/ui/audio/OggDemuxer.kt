package com.yonatankarp.reroll.ui.audio

/**
 * The Opus stream in [bytes], read from its Ogg pages: the first stream's packets joined across pages, its head and
 * tags first. A page whose checksum does not match, or that follows a page lost, loses the packet broken across it and
 * is passed over, the reading going on at the next page found; bytes that end inside a page end the reading there. Only
 * packets whose end a page's granule position places are kept, so the sound's length is known. Every step reads on by
 * a byte or more, so no input, however damaged, holds the reading.
 */
fun readOggOpus(bytes: ByteArray): OggOpus {
    val skipped = mutableListOf<OggFlaw>()
    val packets = mutableListOf<ByteArray>()
    var serial: Int? = null
    var nextSequence = 0
    var partial: ByteArray? = null
    var placed = 0
    var lastGranule = -1L
    var at = 0
    while (at < bytes.size) {
        if (!bytes.capturedAt(at)) {
            skipped += OggFlaw.Damaged
            at = bytes.nextCapture(at + 1) ?: break
            continue
        }
        val page = bytes.pageAt(at)
        if (page == null) {
            skipped += OggFlaw.Truncated
            break
        }
        if (bytes[at + 4].toInt() != 0 || oggCrc(bytes, at, page.end) != bytes.int32(at + 22)) {
            skipped += OggFlaw.Damaged
            partial = null
            at = bytes.nextCapture(at + 1) ?: break
            continue
        }
        val type = bytes[at + 5].toInt()
        val pageSerial = bytes.int32(at + 14)
        if (serial == null && type and BEGINS != 0) serial = pageSerial
        if (pageSerial != serial) {
            skipped += OggFlaw.OtherStream
            at = page.end
            continue
        }
        val sequence = bytes.int32(at + 18)
        if (sequence != nextSequence || type and CONTINUES == 0) partial = null
        nextSequence = sequence + 1
        var dropping = type and CONTINUES != 0 && partial == null
        var body = page.body
        for (segment in page.lacing) {
            if (!dropping) partial = (partial ?: ByteArray(0)) + bytes.copyOfRange(body, body + segment)
            body += segment
            if (segment < FULL_SEGMENT) {
                partial?.let { packets += it }
                partial = null
                dropping = false
            }
        }
        val granule = bytes.int64(at + 6)
        if (granule != -1L) {
            lastGranule = granule
            placed = packets.size
        }
        at = page.end
        if (type and ENDS != 0) {
            if (at < bytes.size) skipped += OggFlaw.OtherStream
            break
        }
    }
    if (serial == null) return OggOpus.Refused(OggFlaw.NotOgg)
    val head = packets.firstOrNull()?.let(OpusHead::parse)
    if (head == null || packets.getOrNull(1)?.startsWith(TAGS) != true) return OggOpus.Refused(OggFlaw.NotOpus)
    val audio = packets.subList(HEADERS, maxOf(HEADERS, placed))
    return OggOpus.Read(head, audio, maxOf(0L, lastGranule - head.preSkip), skipped)
}

private const val CAPTURE = "OggS"
private const val TAGS = "OpusTags"
private const val HEADER = 27
private const val HEADERS = 2
private const val FULL_SEGMENT = 255
private const val CONTINUES = 0x01
private const val BEGINS = 0x02
private const val ENDS = 0x04

/** Where a page's lacing values say its segments are, and where it ends. */
private class Page(val lacing: List<Int>, val body: Int, val end: Int)

/** The page that starts at [at], or none when the bytes end inside it. */
private fun ByteArray.pageAt(at: Int): Page? {
    if (size - at < HEADER) return null
    val count = this[at + 26].toInt() and 0xFF
    val body = at + HEADER + count
    if (body > size) return null
    val lacing = (0 until count).map { this[at + HEADER + it].toInt() and 0xFF }
    val end = body + lacing.sum()
    return Page(lacing, body, end).takeIf { end <= size }
}

private fun ByteArray.capturedAt(at: Int): Boolean =
    at + CAPTURE.length <= size && CAPTURE.indices.all { this[at + it] == CAPTURE[it].code.toByte() }

private fun ByteArray.nextCapture(from: Int): Int? = (from until size).firstOrNull(::capturedAt)

private fun ByteArray.startsWith(magic: String): Boolean =
    size >= magic.length && magic.indices.all { this[it] == magic[it].code.toByte() }

private fun ByteArray.int32(at: Int): Int = (0 until 4).sumOf { (this[at + it].toInt() and 0xFF) shl (8 * it) }

private fun ByteArray.int64(at: Int): Long = (0 until 8).sumOf { (this[at + it].toLong() and 0xFF) shl (8 * it) }
