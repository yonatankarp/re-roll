package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.update.CheckForUpdate
import com.yonatankarp.reroll.application.port.input.update.Checked
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.application.port.output.ReleaseSource
import com.yonatankarp.reroll.application.port.output.ThisMachine

/**
 * [CheckForUpdate] from the newest of [releases] for [machine]: offered only when it is after the version installed,
 * never the same or an older one, and has an installer for the machine's platform.
 */
class CheckForUpdateService(private val releases: ReleaseSource, private val machine: ThisMachine) : CheckForUpdate {
    override operator fun invoke(): Checked = when (val latest = releases.latest()) {
        is Latest.Failed -> Checked.Failed(latest.said)
        is Latest.Found -> {
            val installer = machine.platform?.let(latest.installers::get)
            if (installer != null && latest.version > machine.version) Checked.Ready(Update(latest.version, installer)) else Checked.UpToDate
        }
    }
}
