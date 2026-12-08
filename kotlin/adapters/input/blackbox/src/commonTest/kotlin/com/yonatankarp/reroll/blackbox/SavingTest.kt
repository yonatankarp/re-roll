package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.blackbox.fixtures.LANDS
import com.yonatankarp.reroll.blackbox.fixtures.Loading
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.Saving
import com.yonatankarp.reroll.blackbox.fixtures.Visit
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.scene
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// A run is saved under a name among its adventure's saves and taken up again by that name.
class SavingTest {
    private val gate = theGate()

    @Test
    fun `a save shows the run as it stands and tells nothing`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", emptyList()), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Save("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run is saved under the name among its adventures saves`() {
        // Given
        val kept = mutableMapOf<SaveName, Session>()
        val expected = mapOf(SaveName(LANDS, "crossroads") to Visit(gate, Seed("gate-1"), "road", listOf(scene("The road winds on."))))

        // When
        aBlackBox(Opening(gate), kept = kept).playedAfterAStart(place(1), Command.Save("crossroads"))
        val actual = kept.toMap()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save loaded shows the run where it was saved and what it told when taken up`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Save("crossroads"), place(1), Command.Load("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save is loaded by its name as written capitals and all`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", listOf("The road winds on.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Save("Crossroads"), place(1), Command.Load("Crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `play goes on from a run taken up`() {
        // Given
        val expected = Played.Shown(gate.screenAt("gate", listOf("The gate stands open.")), null)

        // When
        val actual = aBlackBox(Opening(gate))
            .playedAfterAStart(place(1), Command.Save("crossroads"), place(1), Command.Load("crossroads"), place(2))
            .last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loading a name nothing is saved under is refused and the run stays where it stood`() {
        // Given
        val expected = listOf(
            Played.Shown(gate.screenAt("road", emptyList()), Refusal.NoSuchSave),
            Played.Shown(gate.screenAt("inn", listOf("The inn is warm.")), null),
        )

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Load("nowhere"), place(1)).drop(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the saves cannot keep stops the case in their words`() {
        // Given
        val saves = listOf(Saved.NameTooLong, Saved.NotKept("The disk is full"))
        val expected = listOf(
            Played.Stopped("The name crossroads is longer than the saves can keep"),
            Played.Stopped("The disk is full"),
        )

        // When
        val actual = saves.map { aBlackBox(Opening(gate), saving = Saving(it)).playedAfterAStart(Command.Save("crossroads")).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be taken up stops the case with why`() {
        // Given
        val restored = listOf(
            Restored.NotRead("The save file isn't a save"),
            Restored.Unplayable(listOf(Issue("lands", null, "no ending to come to"), Issue("lands", "scenes.yaml", "unknown scene"))),
            Restored.Refused(listOf(Loaded.Finding.AnotherAdventure(PluginId.of("moors"), LANDS))),
            Restored.Refused(listOf(Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart), Loaded.Finding.Unresumable(Resumption.Finding.Damaged))),
        )
        val expected = listOf(
            Played.Stopped("The save file isn't a save"),
            Played.Stopped("[lands] no ending to come to\n[lands] scenes.yaml: unknown scene"),
            Played.Stopped("This save is of the adventure \"moors\", not \"lands\""),
            Played.Stopped(
                "The save has no run start\nThe save is damaged: what it holds cannot happen under the rules and the adventure as they are",
            ),
        )

        // When
        val actual = restored.map { aBlackBox(Opening(gate), loading = Loading(it)).playedAfterAStart(Command.Load("crossroads")).last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `listing and deleting saves are owed to the session layer`() {
        // Given
        val commands = listOf(Command.ListSaves, Command.Delete("crossroads"))
        val expected = commands.map { Played.Owed(it) }

        // When
        val actual = commands.map { aBlackBox(Opening(gate)).playedAfterAStart(it).last() }

        // Then
        assertEquals(expected, actual)
    }
}
