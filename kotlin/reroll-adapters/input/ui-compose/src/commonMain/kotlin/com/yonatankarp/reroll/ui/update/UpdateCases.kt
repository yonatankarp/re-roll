package com.yonatankarp.reroll.ui.update

import com.yonatankarp.reroll.application.port.input.update.CheckForUpdate
import com.yonatankarp.reroll.application.port.input.update.InstallUpdate

/**
 * The use cases an installed game is updated through: a newer release looked for by [check] once the shelf is first
 * shown, and installed by [install] only when the player says so.
 */
class UpdateCases(val check: CheckForUpdate, val install: InstallUpdate)
