package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.InstallUpdate
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Update
import java.util.concurrent.CountDownLatch

/** Updates installed as [installed] says, each once [answering] lets it; every update asked to install is kept. */
class WatchedInstalls(
    private val installed: Installed = Installed.HandedOver,
    private val answering: CountDownLatch = CountDownLatch(0),
) : InstallUpdate {
    val asked = mutableListOf<Update>()

    override fun invoke(update: Update): Installed {
        asked += update
        answering.await()
        return installed
    }
}
