package com.yonatankarp.reroll.application.port.input.update

/** Whether a newer release of the game than the one installed has an installer for this machine. */
interface CheckForUpdate {
    operator fun invoke(): Checked
}
