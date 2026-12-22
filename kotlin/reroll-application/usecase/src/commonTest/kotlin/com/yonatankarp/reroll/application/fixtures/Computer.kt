package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.ThisMachine
import com.yonatankarp.reroll.kernel.version.Version

/** A computer with [installed] of the game on [platform], which opens a release page as [shown] says; each update shown is kept. */
internal class Computer(
    installed: String = "1.1.0",
    override val platform: Platform? = Platform.MAC_ARM64,
    private val opened: Result<Unit> = Result.success(Unit),
) : ThisMachine {
    override val version: Version = Version.of(installed)
    val shown = mutableListOf<Update>()

    override fun showRelease(update: Update): Result<Unit> {
        shown += update
        return opened
    }
}
