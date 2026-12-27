package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.AutosaveService
import com.yonatankarp.reroll.application.usecase.DeleteSaveService
import com.yonatankarp.reroll.application.usecase.ListSavesService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.blackbox.BlackBox
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.run.start.Seed
import java.nio.file.Path

/**
 * A black box playing the adventures [content] opens, each run from the seed its case names, with its saves, the
 * player's and the game's own, kept, listed and deleted as files in [saves].
 */
fun blackBox(content: ContentSource, saves: Path): BlackBox {
    val store = FileSaveStore(saves)
    // One autosave for every start and answer, so its pruning and its one write at a time cover them all.
    val autosave = AutosaveService(store)
    return BlackBox(
        { StartRunService(content, CaseSeed(it), autosave) }, AnswerDecisionService(autosave), SaveRunService(store),
        LoadRunService(content, store), ListSavesService(content, store), DeleteSaveService(store),
    )
}

/** The seed a case names, given for its run. */
internal class CaseSeed(private val seed: Seed) : SeedSource {
    override fun next(): Seed = seed
}
