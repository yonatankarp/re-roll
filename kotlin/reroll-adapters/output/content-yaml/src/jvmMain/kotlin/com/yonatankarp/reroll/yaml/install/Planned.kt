package com.yonatankarp.reroll.yaml.install

/** What a zip would install, or why it installs nothing. */
internal sealed interface Planned {
    /** The [parts] the zip installs, in the order met. */
    class Ready(val parts: List<Part>) : Planned

    /** Nothing is installed, for what [said] tells the player. */
    data class Refused(val said: String) : Planned
}
