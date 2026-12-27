package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version

/** The machine the game is installed on. */
interface ThisMachine {
    /** The version of the game installed. */
    val version: Version

    /** What the machine installs, or none where no release has an installer for it. */
    val platform: Platform?

    /** Opens the release page of [update] in the system's browser, or says why it could not. */
    fun showRelease(update: Update): Result<Unit>
}
