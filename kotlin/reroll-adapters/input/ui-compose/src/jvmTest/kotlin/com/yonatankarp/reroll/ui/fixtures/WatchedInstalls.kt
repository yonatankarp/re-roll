package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.InstallUpdate
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import java.util.concurrent.CountDownLatch

/**
 * Updates installed as [installed] says, each once [answering] lets it; every update asked to install is kept, and
 * [interrupted] counts down when one is stopped while it waits, which then throws, or answers [whenStopped] if given:
 * an installer already started by then.
 */
class WatchedInstalls(
    private val installed: Installed = Installed.HandedOver,
    private val answering: CountDownLatch = CountDownLatch(0),
    private val whenStopped: Installed? = null,
) : InstallUpdate {
    val asked = mutableListOf<Update>()
    val interrupted = CountDownLatch(1)

    override fun invoke(update: Update): Installed {
        asked += update
        try {
            answering.await()
        } catch (stopped: InterruptedException) {
            interrupted.countDown()
            return whenStopped ?: throw stopped
        }
        return installed
    }
}
