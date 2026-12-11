package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlinx.coroutines.CancellationException

/** Runs every start of which throws a cancellation of its own ([TIMED_OUT]), as a reader's timeout inside it does. */
class CancelledStarts : StartRun {
    override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
        throw CancellationException(TIMED_OUT)
}

/** What a start cancelled inside itself says. */
const val TIMED_OUT = "the reader timed out"
