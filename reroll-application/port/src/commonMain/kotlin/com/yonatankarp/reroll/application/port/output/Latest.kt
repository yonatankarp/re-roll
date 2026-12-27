package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.kernel.version.Version

/** What reading the newest release came to. */
sealed interface Latest {
    /** The newest release is [version], with an installer for each platform it was built for. */
    data class Found(val version: Version, val installers: Map<Platform, Installer>) : Latest

    /** The newest release could not be read, for what [said] says: not reached, or not a release. */
    data class Failed(val said: String) : Latest
}
