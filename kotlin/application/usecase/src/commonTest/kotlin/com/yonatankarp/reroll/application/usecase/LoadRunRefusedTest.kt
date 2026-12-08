package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.AT_THE_SHORE
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.SHORE
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.refusal
import com.yonatankarp.reroll.application.fixtures.screen
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.unplayable
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Save
import kotlin.test.Test
import kotlin.test.assertEquals

// Loading what is not there, what belongs elsewhere, and saves of the lighthouse on the stairs that were damaged.
class LoadRunRefusedTest {
    private val keeping = Keeping()
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)
    private val kept = SaveName(LIGHTHOUSE, "kept")
    private val onTheStairs = keeping.saveOf(keeping.aRunOf(LIGHTHOUSE, "bot-0").answering("0"))
    private val house = PluginId.of("house")
    private val d6 = PluginId.of("d6")

    private fun unresumable(vararg findings: Resumption.Finding) = findings.map(Loaded.Finding::Unresumable)

    @Test
    fun `nothing saved under a name is no such save`() {
        // Given
        val expected = Restored.NoSuchSave

        // When
        val actual = loadRun(SaveName(LIGHTHOUSE, "nothing"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save its store cannot read is not read for what the store said`() {
        // Given
        val said = "the disk cannot be read"
        val unreadable = LoadRunService(keeping.shelf, RefusingChest(unread = SaveStore.Read.NotRead(said)))
        val expected = Restored.NotRead(said)

        // When
        val actual = unreadable(kept)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save its store cannot read opens no adventure`() {
        // Given
        keeping.shelf.opened.clear()
        val unreadable = LoadRunService(keeping.shelf, RefusingChest(unread = SaveStore.Read.NotRead("unreadable")))
        val expected = emptyList<PluginId>()

        // When
        unreadable(kept)
        val actual = keeping.shelf.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing saved under a name opens no adventure`() {
        // Given
        keeping.shelf.opened.clear()
        val expected = emptyList<PluginId>()

        // When
        loadRun(SaveName(LIGHTHOUSE, "nothing"))
        val actual = keeping.shelf.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the lighthouse kept among the ambushs saves is refused as the lighthouses`() {
        // Given
        keeping.keep(SaveName(GOBLIN_AMBUSH, "kept"), onTheStairs)
        val expected = listOf(Loaded.Finding.AnotherAdventure(LIGHTHOUSE, GOBLIN_AMBUSH))

        // When
        val actual = loadRun(SaveName(GOBLIN_AMBUSH, "kept")).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose adventure cannot be opened is refused for each of its issues in order`() {
        // Given
        keeping.keep(kept, onTheStairs)
        val expected = listOf(
            Issue("lighthouse", "scenes.yaml", "unknown scene \"attic\""),
            Issue("lighthouse", "variants.yaml", "weights must be whole numbers"),
            Issue("d6-base", null, "missing plugin"),
        )
        val broken = Shelf(LIGHTHOUSE to Opened.Refused(expected))

        // When
        val actual = LoadRunService(broken, keeping.chest)(kept).unplayable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text its format cannot read is refused as unreadable for what the format found`() {
        // Given
        keeping.chest.write(kept, SavedText("scribbles"), aPlayersCard())
        val expected = listOf(Loaded.Finding.Unreadable(SaveFlaw.Malformed("scribbles")))

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save made under another rule system is refused naming that system and d6`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header.copy(system = house), onTheStairs.log))
        val expected = unresumable(Resumption.Finding.AnotherSystem(house, d6))

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save under another rule system that lost its start is refused for both in that order`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header.copy(system = house), onTheStairs.log.drop(1)))
        val expected = unresumable(Resumption.Finding.AnotherSystem(house, d6), Resumption.Finding.NoRunStart)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose log lost its start is refused as having no run start`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header, onTheStairs.log.drop(1)))
        val expected = unresumable(Resumption.Finding.NoRunStart)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose log runs backwards is refused as having no run start and starting it after an answer`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header, onTheStairs.log.reversed()))
        val expected = unresumable(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose log holds nothing is refused as having no run start`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header, emptyList()))
        val expected = unresumable(Resumption.Finding.NoRunStart)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that starts its run twice is refused as started twice`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header, listOf(onTheStairs.log.first()) + onTheStairs.log))
        val expected = unresumable(Resumption.Finding.StartedTwice)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cut before its start had settled is refused as unsettled`() {
        // Given
        val start = onTheStairs.log.first()
        keeping.keep(kept, Save(onTheStairs.header, listOf(LogEntry(start.input, start.events.take(1)))))
        val expected = unresumable(Resumption.Finding.Unsettled)

        // When
        val actual = loadRun(kept).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose log lost its last answer is loaded where the run stood before it`() {
        // Given
        keeping.keep(kept, Save(onTheStairs.header, onTheStairs.log.dropLast(1)))
        val expected = aSceneScreen("shore", SHORE, emptyList(), *AT_THE_SHORE)

        // When
        val actual = loadRun(kept).session.screen

        // Then
        assertEquals(expected, actual)
    }
}
