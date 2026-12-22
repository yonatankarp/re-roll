package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version

/** Re-roll 1.2.0, a newer release than the one installed, with its archive for a Mac with Apple silicon. */
val RE_ROLL_1_2 = Update(
    Version.of("1.2.0"),
    Installer(Platform.MAC_ARM64, "https://example.org/Re-roll-1.2.0-darwin-aarch64.zip", "0".repeat(64), 70_000_000),
)

/** What the shelf asks of the update to 1.2.0. */
const val UPDATE_OFFERED = "Re-roll 1.2.0 is ready"

/** What the shelf says while the installer of 1.2.0 is fetched. */
const val UPDATE_INSTALLING = "Opening the page of Re-roll 1.2.0…"

/** The answers to an update offered, and the button that puts away one that was not installed. */
const val NOT_NOW = "Not now"
const val DOWNLOAD = "Download"
const val PAGE_OPENED = "The download page is open in your browser."
const val OK = "OK"
const val CANCEL = "Cancel"
