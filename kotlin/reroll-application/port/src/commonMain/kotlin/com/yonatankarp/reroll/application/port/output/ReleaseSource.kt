package com.yonatankarp.reroll.application.port.output

/** Where the game's releases live. */
interface ReleaseSource {
    /** The newest release and its installers, once what lists them is checked against the game's release key, or why not. */
    fun latest(): Latest
}
