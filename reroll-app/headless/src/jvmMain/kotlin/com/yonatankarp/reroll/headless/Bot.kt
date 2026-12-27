package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.application.usecase.TryChoiceService
import com.yonatankarp.reroll.bot.BotCommandLine
import com.yonatankarp.reroll.bot.DefeatBand
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * The bot's command line over the adventures [content] opens, each adventure's runs from seeds numbered after the
 * prefix, its tactics under `--smart` the rule system's own, and `--check` holding them to [bands], or to those of the
 * bands file `--bands=` names, read by [readBands], where it is handed one, each band's difficulty one its adventure's
 * rule system offers.
 */
fun botCommandLine(
    content: ContentSource,
    bands: List<DefeatBand> = emptyList(),
    readBands: ((String) -> String?)? = null,
): BotCommandLine = BotCommandLine(
    ListAdventuresService(content), { StartRunService(content, NumberedSeeds(it), autosave = null) }, AnswerDecisionService(autosave = null),
    ReplayRunService, SuggestAnswerService, bands, TryChoiceService, readBands, SettingsForService(content),
)

/** The random bot over the d6 packs, run from the repository's folder: `[runs] [adventure] [--seed-prefix=<prefix>]`. */
fun main(args: Array<String>) {
    val content = d6Adventures(Path.of("").toAbsolutePath(), listOf(D6_PACKS))
    exitProcess(botCommandLine(content).run(args.toList(), ::println, System.err::println))
}
