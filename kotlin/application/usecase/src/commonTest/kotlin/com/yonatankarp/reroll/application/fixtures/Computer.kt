package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.ThisMachine
import com.yonatankarp.reroll.kernel.version.Version

/**
 * A computer with [installed] of the game on [platform], whose installer starts as [started] says; each update
 * handed over is kept with its installer's bytes.
 */
internal class Computer(
    installed: String = "1.1.0",
    override val platform: Platform? = Platform.MAC_ARM64,
    private val started: Result<Unit> = Result.success(Unit),
) : ThisMachine {
    override val version: Version = Version.of(installed)
    val handedOver = mutableListOf<Pair<Update, String>>()

    override fun handOver(update: Update, bytes: ByteArray): Result<Unit> {
        handedOver += update to bytes.decodeToString()
        return started
    }
}
