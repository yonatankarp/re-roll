package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** [StartRun] with the adventures [content] opens and the seeds [seeds] gives. */
class StartRunService(private val content: ContentSource, private val seeds: SeedSource) : StartRun {
    override operator fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
        when (val opened = content.open(adventure)) {
            is Opened.Ready -> Started.Playing(opened.table.start(seeds.next(), settings))
            is Opened.Refused -> Started.Refused(opened.issues)
        }
}
