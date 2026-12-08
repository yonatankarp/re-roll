package com.yonatankarp.reroll.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.yonatankarp.reroll.application.port.output.SeedSource
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.application.usecase.ReadPictureService
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.headless.D6_PACKS
import com.yonatankarp.reroll.headless.d6Adventures
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.yaml.art.FilePictureSource
import java.nio.file.Path

/**
 * The game's screens over the adventures in the d6 packs of [storage], their pictures read from it, each run started
 * from the next of [seeds]; the title the window wears is sent to [onTitle].
 */
@Composable
fun Desktop(storage: Path, seeds: SeedSource, onTitle: (String?) -> Unit = {}) {
    val content = remember(storage) { d6Adventures(storage, listOf(D6_PACKS)) }
    val pictures = remember(storage) { ReadPictureService(FilePictureSource(storage)) }
    val starts = remember(content, seeds) { StartRunService(content, seeds) }
    ReRoll(
        remember(content) { ListAdventuresService(content) },
        remember(content) { SettingsForService(content) },
        pictures,
        starts,
        AnswerDecisionService,
        onTitle,
    )
}
