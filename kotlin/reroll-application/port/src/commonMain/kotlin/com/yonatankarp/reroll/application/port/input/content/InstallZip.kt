package com.yonatankarp.reroll.application.port.input.content

/** Asks the player for a zip of adventures or rules and installs it in their content folder, or says why not. */
interface InstallZip {
    operator fun invoke(): ZipInstalled
}
