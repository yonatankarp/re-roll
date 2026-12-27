package com.yonatankarp.reroll.application.port.input.update

import com.yonatankarp.reroll.kernel.version.Version

/** A newer release of the game, its [version], and the [installer] of it for this machine. */
data class Update(val version: Version, val installer: Installer)
