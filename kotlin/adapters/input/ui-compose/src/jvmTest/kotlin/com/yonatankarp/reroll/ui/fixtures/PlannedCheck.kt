package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.update.CheckForUpdate
import com.yonatankarp.reroll.application.port.input.update.Checked
import java.util.concurrent.CountDownLatch

/** A check for an update that answers [checked], once [answering] lets it. */
class PlannedCheck(private val checked: Checked, private val answering: CountDownLatch = CountDownLatch(0)) : CheckForUpdate {
    override fun invoke(): Checked {
        answering.await()
        return checked
    }
}
