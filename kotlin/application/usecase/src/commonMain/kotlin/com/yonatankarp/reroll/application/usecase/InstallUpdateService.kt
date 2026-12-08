package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.update.InstallUpdate
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.ReleaseSource
import com.yonatankarp.reroll.application.port.output.ThisMachine

/** [InstallUpdate]: the installer downloaded from [releases] and, only once its signature matches, run on [machine]. */
class InstallUpdateService(private val releases: ReleaseSource, private val machine: ThisMachine) : InstallUpdate {
    override operator fun invoke(update: Update): Installed = when (val downloaded = releases.download(update.installer)) {
        is Downloaded.Signed -> machine.handOver(update.installer, downloaded.bytes).fold(
            onSuccess = { Installed.HandedOver },
            onFailure = { Installed.Failed(it.message ?: it.toString()) },
        )
        Downloaded.Tampered -> Installed.Tampered
        is Downloaded.Failed -> Installed.Failed(downloaded.said)
    }
}
