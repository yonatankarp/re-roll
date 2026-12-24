// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.SaveRunService
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.json.fixtures.aBout
import com.yonatankarp.reroll.json.fixtures.answered
import com.yonatankarp.reroll.json.fixtures.ringTable
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.state.EndReason
import java.nio.file.Files
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// Bouts saved to files and loaded from them, through the use cases a player's saving and loading go through.
class SavedToFilesTest {
    private val root = Files.createTempDirectory("saves").toRealPath()
    private val store = FileSaveStore(root)
    private val shelf = object : ContentSource {
        override fun adventures() = listOf(AdventureCard(THE_RING, "The Ring", null, null, null))

        override fun open(adventure: PluginId) = Opened.Ready(ringTable)

        override fun plugins() = setOf(THE_RING)

        override fun rootsOutside() = emptyList<String>()
    }
    private val save = SaveRunService(store)
    private val load = LoadRunService(shelf, store)

    private fun loaded(name: String): Session = when (val restored = load(SaveName(THE_RING, name))) {
        is Restored.Playing -> restored.session
        Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
    }

    @Test
    fun `a bout saved to a file while the bell waits plays on once loaded as the run that never stopped`() {
        // Given
        val moves = listOf("fight", "flee", "yield")
        val waiting = aBout("bell", "0")
        val expected = moves.map { waiting.answered(it) }

        // When
        save(waiting, "bell")
        val actual = moves.map { loaded("bell").answered(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bout saved to a file after its partys defeat is loaded ended in defeat as it was saved`() {
        // Given
        val lost = aBout("lost", "0", "yield")
        val expected = Triple(EndReason.Defeat, null, lost.saved())

        // When
        save(lost, "lost")
        val actual = loaded("lost").let { Triple(it.ended, it.pending, it.saved()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bout saved over is loaded where the later save stood`() {
        // Given
        val later = aBout("over", "0", "flee")
        val expected = later.saved()

        // When
        save(aBout("over", "0"), "slot")
        save(later, "slot")
        val actual = loaded("slot").saved()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose file was cut short is refused as no save`() {
        // Given
        val expected = listOf<Loaded.Finding>(Loaded.Finding.Unreadable(SaveFlaw.Garbled))

        // When
        save(aBout("cut", "0"), "cut")
        val file = root.resolve("the-ring/cut.json")
        file.writeText(file.readText().dropLast(9))
        val actual = when (val restored = load(SaveName(THE_RING, "cut"))) {
            is Restored.Refused -> restored.findings
            is Restored.Playing, Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable -> error("Not refused: $restored")
        }

        // Then
        assertEquals(expected, actual)
    }
}
