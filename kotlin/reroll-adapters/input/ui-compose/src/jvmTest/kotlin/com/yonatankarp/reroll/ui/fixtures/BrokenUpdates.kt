package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.CheckForUpdate
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.InstallUpdate
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update

/** A check for an update, and an install, that throw what they [said] rather than tell it. */
class BrokenUpdates(private val said: String) : CheckForUpdate, InstallUpdate {
    override fun invoke(): Checked = throw IllegalStateException(said)

    override fun invoke(update: Update): Installed = throw IllegalStateException(said)
}
