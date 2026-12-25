package com.yonatankarp.reroll.ui.fixtures

/*
 * Small Ogg Opus sounds made with ffmpeg's libopus encoder, and what ffmpeg's own decoder makes of them, which the
 * game's reading and decoding are checked against:
 *   a short tone   ffmpeg -f lavfi -i "sine=frequency=440:sample_rate=48000:duration=0.1" -c:a libopus -b:a 32k
 *                  3 pages (head, tags, 6 packets of 20 ms); pre-skip 312; last granule 5112; 4,800 frames heard
 *   a stereo chord 440 and 660 Hz merged, 0.25 s, -b:a 64k; 3 pages; last granule 12312; 12,000 frames heard
 *   a long tone    330 Hz, 3 s, -page_duration 200000; 18 pages, 10 packets on each audio page but the last, which holds one; last granule 144312;
 *                  144,000 frames heard
 *   a hush         ffmpeg -f lavfi -i "anullsrc=r=48000:cl=mono" -t 5 -c:a libopus -b:a 16k; five seconds of silence
 * and a.s16 beside each of the first two: ffmpeg's decode, 16-bit little-endian, the channels side by side.
 */

/** The bytes of the sound [name] among the tests' resources. */
fun aSound(name: String): ByteArray =
    requireNotNull(object {}.javaClass.getResourceAsStream("/sounds/$name")) { "No test sound $name" }.use { it.readBytes() }

/** A tenth of a second of a 440 Hz tone, in one channel. */
fun aShortTone(): ByteArray = aSound("a-short-tone.ogg")

/** A quarter of a second of 440 and 660 Hz, one in each channel. */
fun aStereoChord(): ByteArray = aSound("a-stereo-chord.ogg")

/** Three seconds of a 330 Hz tone, in one channel, over sixteen pages of audio, ten packets on all but the last. */
fun aLongTone(): ByteArray = aSound("a-long-tone.ogg")

/**
 * A short Ogg Opus stream of one channel whose one audio packet, damaged, trips the desktop decoder's own checks, which
 * throw an assertion error whether or not assertions are on.
 */
fun aTrippingPacket(): ByteArray = aSound("a-tripping-packet.ogg")

/** Five seconds of silence, in one channel: a recording heard as nothing. */
fun aHush(): ByteArray = aSound("a-hush.ogg")

/** How many frames ffmpeg hears in the short tone, the stereo chord and the long tone. */
const val SHORT_TONE_FRAMES = 4_800L
const val STEREO_CHORD_FRAMES = 12_000L
const val LONG_TONE_FRAMES = 144_000L

/** Where each Ogg page of [bytes] starts, read from the pages' own lengths. */
fun pageStarts(bytes: ByteArray): List<Int> = generateSequence(0) { at ->
    val count = bytes[at + 26].toInt() and 0xFF
    val end = at + 27 + count + (0 until count).sumOf { bytes[at + 27 + it].toInt() and 0xFF }
    end.takeIf { it < bytes.size }
}.toList()

/** [bytes] with the byte at [at] turned to its opposite bits. */
fun flipped(bytes: ByteArray, at: Int): ByteArray = bytes.copyOf().also { it[at] = it[at].toInt().inv().toByte() }

/** [bytes] with [count] bytes of noise put in at [at]. */
fun withNoise(bytes: ByteArray, at: Int, count: Int): ByteArray =
    bytes.copyOfRange(0, at) + ByteArray(count) { (it * 37 + 11).toByte() } + bytes.copyOfRange(at, bytes.size)

/**
 * [bytes] with the page starting at [page] given a fresh checksum, worked out bit by bit as the Ogg format describes it
 * (polynomial 0x04C11DB7, from the highest bit, starting at nought, over the page with its checksum field as zeros), so
 * a page a test changed on purpose still checks out.
 */
fun withChecksum(bytes: ByteArray, page: Int): ByteArray {
    val copy = bytes.copyOf()
    val count = copy[page + 26].toInt() and 0xFF
    val end = page + 27 + count + (0 until count).sumOf { copy[page + 27 + it].toInt() and 0xFF }
    for (at in 22..25) copy[page + at] = 0
    var crc = 0L
    for (at in page until end) {
        crc = crc xor ((copy[at].toLong() and 0xFF) shl 24)
        repeat(8) { crc = if (crc and 0x80000000L != 0L) ((crc shl 1) xor 0x04C11DB7L) and 0xFFFFFFFFL else (crc shl 1) and 0xFFFFFFFFL }
    }
    for (at in 0 until 4) copy[page + 22 + at] = (crc shr (8 * at)).toByte()
    return copy
}

/**
 * An Opus head of [channels] in [family], at [version], with [preSkip] and [gain] in 256ths of a decibel, laid out as
 * the Ogg Opus format has it.
 */
fun anOpusHead(channels: Int = 1, preSkip: Int = 312, gain: Int = 0, family: Int = 0, version: Int = 1): ByteArray =
    "OpusHead".encodeToByteArray() + byteArrayOf(
        version.toByte(), channels.toByte(), preSkip.toByte(), (preSkip shr 8).toByte(),
        0x80.toByte(), 0xBB.toByte(), 0, 0, gain.toByte(), (gain shr 8).toByte(), family.toByte(),
    )

/** The short tone with its head, the first page's only packet, put in place of its own by [head], of the same length. */
fun aShortToneWithHead(head: ByteArray): ByteArray {
    val tone = aShortTone()
    head.copyInto(tone, 28)
    return withChecksum(tone, 0)
}

/** A tenth of a second of 440 and 550 Hz at 256 kb/s: six packets of 640 bytes, three segments each, on one page. */
fun aRichChord(): ByteArray = aSound("a-rich-chord.ogg")

/**
 * [bytes], a sound whose audio is all on its third and last page, with that page cut into pages of [segments] segments
 * each, so the packets run on from one page to the next; only the last page tells the granule position.
 */
fun withAudioRepaged(bytes: ByteArray, segments: Int): ByteArray {
    val audio = pageStarts(bytes)[2]
    val count = bytes[audio + 26].toInt() and 0xFF
    val lacing = (0 until count).map { bytes[audio + 27 + it].toInt() and 0xFF }
    var body = audio + 27 + count
    val pieces = lacing.map { length -> bytes.copyOfRange(body, body + length).also { body += length } }
    var result = bytes.copyOfRange(0, audio)
    pieces.chunked(segments).forEachIndexed { index, chunk ->
        val first = index * segments
        val continues = first > 0 && lacing[first - 1] == 255
        val last = first + chunk.size == pieces.size
        val header = bytes.copyOfRange(audio, audio + 27)
        header[5] = ((if (continues) 1 else 0) or (if (last) 4 else 0)).toByte()
        if (!last) for (at in 6..13) header[at] = 0xFF.toByte()
        val sequence = 2 + index
        for (at in 0 until 4) header[18 + at] = (sequence shr (8 * at)).toByte()
        header[26] = chunk.size.toByte()
        val page = header + ByteArray(chunk.size) { chunk[it].size.toByte() } + chunk.reduce(ByteArray::plus)
        result += withChecksum(page, 0)
    }
    return result
}

/** A byte more than the 64 KiB a packet may be, more than any Opus packet holds. */
const val OVERSIZED_PACKET = 65_537

/**
 * [bytes], a sound whose audio is all on its third page, with a packet of [OVERSIZED_PACKET] bytes put before that page,
 * on two pages of its own that place no granule, and the pages after them numbered on.
 */
fun withAnOversizedPacket(bytes: ByteArray): ByteArray {
    val audio = pageStarts(bytes)[2]
    val full = OVERSIZED_PACKET / 255
    val lacings = listOf(List(255) { 255 }, List(full - 255) { 255 } + (OVERSIZED_PACKET % 255))
    val pages = lacings.mapIndexed { index, lacing ->
        val header = bytes.copyOfRange(audio, audio + 27)
        header[5] = (if (index > 0) 1 else 0).toByte()
        for (at in 6..13) header[at] = 0xFF.toByte()
        for (at in 0 until 4) header[18 + at] = ((2 + index) shr (8 * at)).toByte()
        header[26] = lacing.size.toByte()
        val page = header + ByteArray(lacing.size) { lacing[it].toByte() } + ByteArray(lacing.sum()) { (it * 31).toByte() }
        withChecksum(page, 0)
    }
    val moved = bytes.copyOfRange(audio, bytes.size).also { it[18] = (2 + pages.size).toByte() }
    return bytes.copyOfRange(0, audio) + pages.reduce(ByteArray::plus) + withChecksum(moved, 0)
}

/**
 * The short tone's head and tags followed by [count] false starts of a page, each with a header that claims as long a
 * page as there can be and a checksum that never matches, close together, with room after them for every page claimed.
 */
fun withFalsePages(count: Int): ByteArray {
    val tone = aShortTone()
    val heads = tone.copyOfRange(0, pageStarts(tone)[2])
    val falseStart = tone.copyOfRange(0, 27).also {
        it[5] = 0
        it[26] = 0xFF.toByte()
    } + ByteArray(255) { 0xFF.toByte() }
    val pages = ByteArray(falseStart.size * count).also { for (index in 0 until count) falseStart.copyInto(it, index * falseStart.size) }
    return heads + pages + ByteArray(255 * 255)
}

/**
 * The short tone with [count] false starts of a page, as [withFalsePages] makes them, between its tags and its audio,
 * and room after them for every page claimed before the audio comes.
 */
fun withFalsePagesBeforeTheAudio(count: Int): ByteArray {
    val tone = aShortTone()
    val audio = pageStarts(tone)[2]
    val falseStarts = withFalsePages(count).copyOfRange(audio, audio + 282 * count)
    return tone.copyOfRange(0, audio) + falseStarts + ByteArray(255 * 255) + tone.copyOfRange(audio, tone.size)
}

/** [bytes] with its last page placing [granule], given a fresh checksum. */
fun withLastGranule(bytes: ByteArray, granule: Long): ByteArray {
    val last = pageStarts(bytes).last()
    val copy = bytes.copyOf()
    for (at in 0 until 8) copy[last + 6 + at] = (granule shr (8 * at)).toByte()
    return withChecksum(copy, last)
}

/**
 * [bytes], a sound of three pages (head, tags, audio), with its tags made [size] bytes long, as a cover picture among
 * them would make them, laid over as many pages as they need, and the audio page numbered on after them.
 */
fun withTagsOf(bytes: ByteArray, size: Int): ByteArray {
    val (tags, audio) = pageStarts(bytes).let { it[1] to it[2] }
    val packet = "OpusTags".encodeToByteArray() + ByteArray(size - 8) { 'x'.code.toByte() }
    val segments = List(size / 255) { 255 } + (size % 255)
    var body = 0
    val pages = segments.chunked(255).mapIndexed { index, lacing ->
        val header = bytes.copyOfRange(tags, tags + 27)
        header[5] = (if (index > 0) 1 else 0).toByte()
        for (at in 6..13) header[at] = 0
        for (at in 0 until 4) header[18 + at] = ((1 + index) shr (8 * at)).toByte()
        header[26] = lacing.size.toByte()
        val content = packet.copyOfRange(body, body + lacing.sum()).also { body += it.size }
        withChecksum(header + ByteArray(lacing.size) { lacing[it].toByte() } + content, 0)
    }
    val moved = bytes.copyOfRange(audio, bytes.size)
    for (at in 0 until 4) moved[18 + at] = ((1 + pages.size) shr (8 * at)).toByte()
    return bytes.copyOfRange(0, tags) + pages.reduce(ByteArray::plus) + withChecksum(moved, 0)
}
