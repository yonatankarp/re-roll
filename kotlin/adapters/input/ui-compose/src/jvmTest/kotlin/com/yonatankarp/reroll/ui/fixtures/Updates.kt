package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version

/** Re-roll 1.2.0, a newer release than the one installed, with its installer for a Mac with Apple silicon. */
val RE_ROLL_1_2 = Update(
    Version.of("1.2.0"),
    Installer(Platform.MAC_ARM64, "https://example.org/Re-roll-1.2.0-darwin-aarch64.dmg", "0".repeat(64), 70_000_000),
)

/** What the shelf asks of the update to 1.2.0. */
const val UPDATE_OFFERED = "Re-roll 1.2.0 is out. Install it now? The game closes while the installer runs."

/** What the shelf says while the installer of 1.2.0 is fetched. */
const val UPDATE_INSTALLING = "Getting Re-roll 1.2.0…"

/** The answers to an update offered, and the button that puts away one that was not installed. */
const val NOT_NOW = "Not now"
const val INSTALL = "Install"
const val OK = "OK"
const val CANCEL = "Cancel"
