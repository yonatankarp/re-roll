package com.yonatankarp.reroll.application.port.output

/** What downloading an installer came to. */
sealed interface Downloaded {
    /** The installer's [bytes], whose signature matches the game's release key. */
    class Signed(val bytes: ByteArray) : Downloaded

    /** The installer's bytes do not match its signature under the game's release key. */
    data object Tampered : Downloaded

    /** The installer could not be downloaded, for what [said] says. */
    data class Failed(val said: String) : Downloaded
}
