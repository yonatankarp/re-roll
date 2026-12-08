package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.update.Installer

/** Where the game's releases live. */
interface ReleaseSource {
    /** The newest release and its installers, or why it could not be read. */
    fun latest(): Latest

    /** The bytes of [installer], once they are checked against its signature, or why they are not given. */
    fun download(installer: Installer): Downloaded
}
