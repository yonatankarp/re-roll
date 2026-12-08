package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.kernel.version.Version

/** The machine the game is installed on. */
interface ThisMachine {
    /** The version of the game installed. */
    val version: Version

    /** What the machine installs, or none where no release has an installer for it. */
    val platform: Platform?

    /** Starts the system's installer on [bytes], the checked download of [installer], or says why it could not. */
    fun handOver(installer: Installer, bytes: ByteArray): Result<Unit>
}
