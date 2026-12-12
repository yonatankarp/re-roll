package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting

/**
 * [StartRun] with the adventures [content] opens and the seeds [seeds] gives, the run begun kept by [autosave] where the
 * game keeps one at the start; one not kept plays on all the same.
 */
class StartRunService(
    private val content: ContentSource,
    private val seeds: SeedSource,
    private val autosave: Autosave? = null,
) : StartRun {
    override operator fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
        when (val opened = content.open(adventure)) {
            is Opened.Ready -> Started.Playing(opened.table.start(seeds.next(), settings).also { autosave?.invoke(it) })
            is Opened.Refused -> Started.Refused(opened.issues)
        }
}
