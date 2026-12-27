package com.yonatankarp.reroll.application.port.input.update

/**
 * An update the player chose to install: its installer downloaded, checked against the game's release key, and handed
 * to the system's installer to run, or why it was not.
 */
interface InstallUpdate {
    operator fun invoke(update: Update): Installed
}
