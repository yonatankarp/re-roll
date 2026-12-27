package com.yonatankarp.reroll.ui.audio

/** What was wrong with a sound's Ogg bytes: the sound is refused for it, or the part of it is passed over. */
enum class OggFlaw {
    /** No page of an Ogg stream begins there. */
    NotOgg,

    /** The stream is not Opus this game plays: its head or the tags after it are missing or of another kind. */
    NotOpus,

    /** A page whose checksum does not match, or bytes between pages that are not a page; passed over. */
    Damaged,

    /** The bytes end inside a page, which is passed over with the rest. */
    Truncated,

    /** A page of another stream than the first, multiplexed or chained after it; not read. */
    OtherStream,
}
