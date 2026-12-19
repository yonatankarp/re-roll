package com.yonatankarp.reroll.application.port.output

/** What downloading an installer came to. */
sealed interface Downloaded {
    /** The installer's [bytes], whose SHA-256 and size are the ones the release's signed latest.json lists. */
    class Signed(val bytes: ByteArray) : Downloaded

    /** The installer's bytes are not the ones the release's signed latest.json lists. */
    data object Tampered : Downloaded

    /** The installer could not be downloaded, for what [said] says. */
    data class Failed(val said: String) : Downloaded
}
