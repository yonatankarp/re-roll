package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.update.Installer

/** Where the game's releases live. */
interface ReleaseSource {
    /** The newest release and its installers, once what lists them is checked against the game's release key, or why not. */
    fun latest(): Latest

    /** The bytes of [installer], once they are checked against its listed SHA-256 and size, or why they are not given. */
    fun download(installer: Installer): Downloaded
}
