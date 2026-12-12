// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.UndoAnswerService
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

// Taking back an answer in D&D's goblin ambush from the seed bot-0: under Story any answer, even the one that ends the
// adventure; under Normal, the default, only while making a hero, between choosing how to make one and its sheet's
// steps, never the answer that begins the adventure. After each step, whether an answer can now be taken back and the
// decision waited on, or why taking one back was refused.

private val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")

/** What the player sees after a step: whether an answer can be taken back, and the decision waited on, if any. */
private data class Standing(val undoable: Boolean, val decision: String?)

private const val CHOOSE = "dnd5.5e:chooseCharacter"
private const val SHEET = "dnd5.5e:build:player:sheet"
private const val ROAD = "scene:road"

private val NOTHING = Undone.Reason.NothingToUndo
private val NOT_ALLOWED = Undone.Reason.NotAllowed

private fun anAmbush(difficulty: String?): Session =
    when (val started = StartRunService(theDndAdventures(), OneSeed("bot-0"), autosave = null)(GOBLIN_AMBUSH, difficulty?.let { mapOf(SystemSetting.Id("difficulty") to Option.Id(it)) }.orEmpty())) {
        is Started.Playing -> started.session
        is Started.Refused -> error("Refused: ${started.issues}")
    }

/** What each of [steps] leaves standing, an answer by its option's id or `undo`, played in turn from the start. */
private fun Session.walked(vararg steps: String): List<Any> {
    var now = this
    return listOf<Any>(Standing(now.undoable, now.pending?.id)) + steps.map { step ->
        if (step == "undo") {
            when (val undone = UndoAnswerService(autosave = null)(now)) {
                is Undone.Back -> undone.session.also { now = it }.let { Standing(it.undoable, it.pending?.id) }
                is Undone.Refused -> undone.reason
            }
        } else {
            when (val answered = now.answer(Option.Id(step))) {
                is Answered.Next -> answered.session.also { now = it }.let { Standing(it.undoable, it.pending?.id) }
                is Answered.Refused -> error("Refused $step: ${answered.reason}")
            }
        }
    }
}

class UndoOnDndTest {
    @Test
    fun `making a hero under normal goes back step by step to the choice of how to make one and no further`() {
        // Given
        val expected = listOf(
            Standing(false, CHOOSE), Standing(true, SHEET), Standing(true, SHEET), Standing(true, SHEET), Standing(false, CHOOSE), NOTHING,
        )

        // When
        val actual = anAmbush(null).walked("build", "next", "undo", "undo", "undo")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero chosen under normal is taken back to the choice`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), Standing(true, SHEET), Standing(false, CHOOSE))

        // When
        val actual = anAmbush(null).walked("ready:srd52:class/bard", "undo")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beginning the adventure from the sheet under normal stands`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), Standing(true, SHEET), Standing(false, ROAD), NOT_ALLOWED)

        // When
        val actual = anAmbush(null).walked("build", "accept", "undo")

        // Then
        assertEquals(expected, actual)
    }

    // A pregen begins the adventure at once; a difficulty that is none plays Normal.
    @Test
    fun `a pregen chosen under normal stands however normal was chosen`() {
        // Given
        val difficulties = listOf(null, "normal", "bogus")
        val expected = difficulties.map { listOf(Standing(false, CHOOSE), Standing(false, ROAD), NOT_ALLOWED) }

        // When
        val actual = difficulties.map { anAmbush(it).walked("srd52:pregen/fighter", "undo") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of the adventure under normal stands`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), Standing(false, ROAD), Standing(false, null), NOT_ALLOWED)

        // When
        val actual = anAmbush(null).walked("srd52:pregen/fighter", "1", "undo")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen chosen under story is taken back and can be chosen again`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), NOTHING, Standing(true, ROAD), Standing(false, CHOOSE), Standing(true, ROAD))

        // When
        val actual = anAmbush("story").walked("undo", "srd52:pregen/fighter", "undo", "srd52:pregen/fighter")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of the adventure under story is taken back to the road`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), Standing(true, ROAD), Standing(true, null), Standing(true, ROAD), Standing(true, null))

        // When
        val actual = anAmbush("story").walked("srd52:pregen/fighter", "1", "undo", "1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `making a hero under story goes back as it does under normal`() {
        // Given
        val expected = listOf(Standing(false, CHOOSE), Standing(true, SHEET), Standing(true, SHEET), Standing(true, SHEET), Standing(false, CHOOSE))

        // When
        val actual = anAmbush("story").walked("build", "next", "undo", "undo")

        // Then
        assertEquals(expected, actual)
    }

    // The save is written as files, so its waiting sheet is read back as a step that can be gone back over.
    @Test
    fun `a hero half made under normal saved and taken up again can still go back a step`() {
        // Given
        val store = FileSaveStore(Files.createTempDirectory("saves"))
        val expected = listOf(Standing(true, SHEET), Standing(true, SHEET))

        // When
        SaveRunService(store)(anAmbush(null).answered("build", "next"), "mid")
        val loaded = when (val restored = LoadRunService(theDndAdventures(), store)(SaveName(GOBLIN_AMBUSH, "mid"))) {
            is Restored.Playing -> restored.session
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
        }
        val actual = loaded.walked("undo")

        // Then
        assertEquals(expected, actual)
    }

    // A save written before a step could be marked as one to go back over holds its waiting sheet unmarked, as it was
    // asked: it is taken up as it stood, and its sheet is not gone back over, since what a log holds is never asked
    // of the rules again.
    @Test
    fun `a hero half made saved before steps were marked is taken up but cannot go back from its sheet`() {
        // Given
        val store = FileSaveStore(Files.createTempDirectory("saves"))
        val name = SaveName(GOBLIN_AMBUSH, "older")
        val written = anAmbush(null).answered("build", "next").saved().text.replace(""","revisable":true""", "")
        store.write(name, SavedText(written), SaveCard(SaveCard.Kind.Manual, Instant.parse("2026-12-08T12:00:00Z"), null, null, null, false))
        val expected = listOf(Standing(false, SHEET), NOT_ALLOWED)

        // When
        val loaded = when (val restored = LoadRunService(theDndAdventures(), store)(name)) {
            is Restored.Playing -> restored.session
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
        }
        val actual = loaded.walked("undo")

        // Then
        assertEquals(expected, actual)
    }
}

/** This session answered with each of [options] in turn. */
private fun Session.answered(vararg options: String): Session = options.fold(this) { session, option ->
    when (val answered = session.answer(Option.Id(option))) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("Refused $option: ${answered.reason}")
    }
}
