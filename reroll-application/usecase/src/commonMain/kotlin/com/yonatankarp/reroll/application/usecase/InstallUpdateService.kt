package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.update.InstallUpdate
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.ThisMachine

/** [InstallUpdate]: the release page of the update chosen, opened on [machine] for the player to download it from. */
class InstallUpdateService(private val machine: ThisMachine) : InstallUpdate {
    override operator fun invoke(update: Update): Installed = machine.showRelease(update).fold(
        onSuccess = { Installed.HandedOver },
        onFailure = { Installed.Failed(it.message ?: it.toString()) },
    )
}
