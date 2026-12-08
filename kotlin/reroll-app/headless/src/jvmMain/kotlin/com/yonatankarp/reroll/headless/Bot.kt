package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.ReplayRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.bot.BotCommandLine
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * The bot's command line over the adventures [content] opens, each adventure's runs from seeds numbered after the
 * prefix, its tactics under `--smart` the rule system's own.
 */
fun botCommandLine(content: ContentSource): BotCommandLine =
    BotCommandLine(ListAdventuresService(content), { StartRunService(content, NumberedSeeds(it)) }, AnswerDecisionService, ReplayRunService, SuggestAnswerService)

/** The random bot over the d6 packs, run from the repository's folder: `[runs] [adventure] [--seed-prefix=<prefix>]`. */
fun main(args: Array<String>) {
    val content = d6Adventures(Path.of("").toAbsolutePath(), listOf(D6_PACKS))
    exitProcess(botCommandLine(content).run(args.toList(), ::println, System.err::println))
}
