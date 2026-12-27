package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.ChapterOpeningService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.RestartRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.UndoAnswerService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A chapter's title page over the shipped goblin ambush, its road given a picture by an art index: from the content to
// what is still to show, through undo, saves, a new start of the app and a new start of the run.
class ChapterOpeningTest {
    private val storage = Files.createTempDirectory("content").also { copy ->
        check(bundled.toFile().copyRecursively(copy.toFile(), overwrite = true))
        val adventure = copy.toFile().walk().first { it.name == "goblin-ambush" && it.resolve("scenes.yaml").exists() }
        adventure.resolve("assets").mkdirs()
        val index = adventure.resolve("assets/index.json")
        val entry = """{ "file": "road.png", "chapter": ["goblin-ambush:road"] }"""
        val kept = if (index.exists()) index.readText().trim().removePrefix("[").removeSuffix("]").trim() else ""
        index.writeText(if (kept.isEmpty()) "[$entry]" else "[$entry, $kept]")
        adventure.resolve("assets/road.png").writeText("a picture")
    }
    private val content = shippedAdventures(storage)
    private val store = FileSaveStore(Files.createTempDirectory("saves"))
    private val shown = Files.createTempDirectory("shown").resolve("seen-chapters")

    // The app as it is when opened: the file is read anew.
    private fun openings() = ChapterOpeningService(SeenChaptersFile(shown))

    private fun started(): Session = playing(StartRunService(content, OneSeed(SEED), autosave = null)(ADVENTURE, mapOf(DIFFICULTY to Option.Id("story"))))

    private fun playing(started: Started): Session = when (started) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

    private fun Session.answered(answer: String): Session =
        (AnswerDecisionService(autosave = null)(this, Option.Id(answer)) as Answered.Next).session

    private fun loaded(name: String): Session = (LoadRunService(content, store)(SaveName(ADVENTURE, name)) as Restored.Playing).session

    @Test
    fun `the art index gives the road its title page once the hero is chosen`() {
        val choosing = started()
        assertNull(choosing.chapter)

        val onTheRoad = choosing.answered(WIZARD)

        assertEquals("goblin-ambush:road", openings().unseen(onTheRoad)?.chapter)
    }

    @Test
    fun `once shown it stays shown after undo, an earlier save and a new start of the app`() {
        val choosing = started()
        SaveRunService(store)(choosing, "before")
        val onTheRoad = choosing.answered(WIZARD)
        openings().markSeen(onTheRoad, "goblin-ambush:road")

        val undone = (UndoAnswerService(autosave = null)(onTheRoad) as Undone.Back).session
        assertNull(openings().unseen(undone.answered(WIZARD)))
        assertNull(openings().unseen(loaded("before").answered(WIZARD)))
    }

    @Test
    fun `a run started again shows it again`() {
        val onTheRoad = started().answered(WIZARD)
        openings().markSeen(onTheRoad, "goblin-ambush:road")

        val restarted = playing(RestartRunService(StartRunService(content, RandomSeeds, autosave = null))(onTheRoad))

        assertEquals("goblin-ambush:road", openings().unseen(restarted.answered(WIZARD))?.chapter)
    }

    private companion object {
        val ADVENTURE = PluginId.of("goblin-ambush")
        const val SEED = "bot-0"
        val DIFFICULTY = SystemSetting.Id("difficulty")
        const val WIZARD = "srd52:pregen/wizard"
    }
}
