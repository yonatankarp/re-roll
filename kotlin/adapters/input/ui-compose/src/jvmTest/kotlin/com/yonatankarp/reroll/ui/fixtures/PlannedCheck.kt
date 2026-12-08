package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.CheckForUpdate
import com.yonatankarp.reroll.application.port.input.update.Checked
import java.util.concurrent.CountDownLatch

/** A check for an update that answers [checked], once [answering] lets it; how many times it was asked is kept. */
class PlannedCheck(private val checked: Checked, private val answering: CountDownLatch = CountDownLatch(0)) : CheckForUpdate {
    var asked = 0
        private set

    override fun invoke(): Checked {
        asked++
        answering.await()
        return checked
    }
}
