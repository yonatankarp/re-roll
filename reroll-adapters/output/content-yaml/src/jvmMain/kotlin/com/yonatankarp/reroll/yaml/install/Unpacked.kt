package com.yonatankarp.reroll.yaml.install

/** What came of unpacking a zip's parts. */
internal sealed interface Unpacked {
    /** Every part is in place. */
    data object Done : Unpacked

    /** Nothing was put in place, for a file whose path [said] could not be written. */
    data class Refused(val said: String) : Unpacked
}
