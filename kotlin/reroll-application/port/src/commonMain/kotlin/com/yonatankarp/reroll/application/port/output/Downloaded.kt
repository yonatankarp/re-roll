package com.yonatankarp.reroll.application.port.output

/** What came of downloading a package's zip from its store. */
sealed interface Downloaded {
    /** The zip's [bytes], the size and SHA-256 its store lists. */
    class Zip(val bytes: ByteArray) : Downloaded

    /** It could not be downloaded, for what [said] tells the player. */
    data class Failed(val said: String) : Downloaded
}
