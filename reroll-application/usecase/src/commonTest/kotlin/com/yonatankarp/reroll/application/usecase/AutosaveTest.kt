package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.run.log.Save
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// The game keeping each run after every answer: the haunted house from bot-3 and the goblin ambush from bot-4.
class AutosaveTest {
    private val keeping = Keeping()
    private val autosave = AutosaveService(keeping.chest, StoppedClock())
    private val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
    private val anAutosaveCard = aPlayersCard(NOON, SaveCard.Kind.Autosave)

    /** The run kept under [name], as its format reads it again. */
    private fun runUnder(name: SaveName): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>? =
        when (val read = keeping.chest.read(name)) {
            is SaveStore.Read.Found -> keeping.saveOf(read.text)
            SaveStore.Read.Missing, is SaveStore.Read.NotRead -> null
        }

    @Test
    fun `a run is kept under an autosave of its own named for its seed`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, "bot-3-autosave"))

        // When
        autosave(inTheHallway)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the run kept after the next answer takes the place of the one before`() {
        // Given
        val pastTheDoor = inTheHallway.answering("0")
        autosave(inTheHallway)
        val expected = keeping.saveOf(pastTheDoor)

        // When
        autosave(pastTheDoor)
        val actual = runUnder(SaveName(HAUNTED_HOUSE, "bot-3-autosave"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each adventures run keeps its own autosave`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, "bot-3-autosave"), SaveName(GOBLIN_AMBUSH, "bot-4-autosave"))

        // When
        autosave(inTheHallway)
        autosave(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4"))
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave is the run as its format writes it`() {
        // Given
        val expected = keeping.saveOf(inTheHallway)

        // When
        autosave(inTheHallway)
        val actual = runUnder(SaveName(HAUNTED_HOUSE, "bot-3-autosave"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves keep is told as kept`() {
        // Given
        val expected = Saved.Kept

        // When
        val actual = autosave(inTheHallway)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves cannot keep is told why`() {
        // Given
        val expected = Saved.NotKept("No room is left on the disk")

        // When
        val actual = AutosaveService(RefusingChest(expected), StoppedClock())(inTheHallway)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another run of the adventure keeps an autosave of its own beside the one before`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, "bot-3-autosave"), SaveName(HAUNTED_HOUSE, "bot-5-autosave"))

        // When
        autosave(inTheHallway)
        autosave(keeping.aRunOf(HAUNTED_HOUSE, "bot-5"))
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run autosaved past five autosaves throws away the oldest of the others`() {
        // Given
        (1..5).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = (2..6).map { SaveName(HAUNTED_HOUSE, "run-$it-autosave") }.toSet()

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 6.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a runs earlier autosave stays as long as the run kept newest does`() {
        // Given
        keeping.chest.write(SaveName(HAUNTED_HOUSE, "bot-3-earlier-autosave"), keeping.saves.write(keeping.saveOf(inTheHallway)), anAutosaveCard)
        (1..4).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        AutosaveService(keeping.chest, StoppedClock(NOON + 5.minutes))(inTheHallway)
        val expected = setOf("bot-3-autosave", "bot-3-earlier-autosave", "run-2-autosave", "run-3-autosave", "run-4-autosave", "run-6-autosave")

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 6.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = keeping.chest.names.map { it.name }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a runs earlier autosave goes with the run kept longest ago`() {
        // Given
        keeping.chest.write(SaveName(HAUNTED_HOUSE, "bot-3-earlier-autosave"), keeping.saves.write(keeping.saveOf(inTheHallway)), anAutosaveCard)
        AutosaveService(keeping.chest, StoppedClock(NOON))(inTheHallway)
        (1..4).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = (1..5).map { "run-$it-autosave" }.toSet()

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 5.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-5"))
        val actual = keeping.chest.names.map { it.name }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oldest autosaves are thrown away whatever adventure they are of`() {
        // Given
        AutosaveService(keeping.chest, StoppedClock(NOON))(keeping.aRunOf(GOBLIN_AMBUSH, "old"))
        (1..4).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = false

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 5.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-5"))
        val actual = SaveName(GOBLIN_AMBUSH, "old-autosave") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of autosaves kept at the same time the one whose name comes first is thrown away`() {
        // Given
        (1..5).forEach { AutosaveService(keeping.chest, StoppedClock(NOON))(keeping.aRunOf(HAUNTED_HOUSE, "run-$it")) }
        val expected = false

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 1.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = SaveName(HAUNTED_HOUSE, "run-1-autosave") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the players own saves are never thrown away`() {
        // Given
        keeping.keep(SaveName(HAUNTED_HOUSE, "by the door"), keeping.saveOf(inTheHallway))
        (1..5).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = true

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 6.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = SaveName(HAUNTED_HOUSE, "by the door") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the player kept under a name ending as autosaves do is never thrown away`() {
        // Given
        keeping.keep(SaveName(HAUNTED_HOUSE, "run-0-autosave"), keeping.saveOf(inTheHallway))
        (1..5).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = true

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 6.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = SaveName(HAUNTED_HOUSE, "run-0-autosave") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave is thrown away by its card whatever it is named`() {
        // Given
        keeping.chest.write(SaveName(HAUNTED_HOUSE, "kept-by-the-game"), keeping.saves.write(keeping.saveOf(inTheHallway)), anAutosaveCard)
        (1..4).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = false

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 5.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-5"))
        val actual = SaveName(HAUNTED_HOUSE, "kept-by-the-game") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the one autosave an adventure kept before runs had their own is never thrown away`() {
        // Given
        keeping.keep(SaveName(HAUNTED_HOUSE, "autosave"), keeping.saveOf(inTheHallway))
        (1..5).forEach { minute -> AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-$minute")) }
        val expected = true

        // When
        AutosaveService(keeping.chest, StoppedClock(NOON + 6.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val actual = SaveName(HAUNTED_HOUSE, "autosave") in keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run kept after answer after answer lists the saves only the first time`() {
        // Given
        val pastTheDoor = inTheHallway.answering("0")
        autosave(inTheHallway)
        val expected = 1

        // When
        autosave(pastTheDoor)
        val actual = keeping.chest.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run kept again once others have thrown its autosave away throws away the oldest of the others`() {
        // Given
        (1..6).forEach { autosave(keeping.aRunOf(HAUNTED_HOUSE, "run-$it")) }
        val expected = setOf("run-1-autosave", "run-3-autosave", "run-4-autosave", "run-5-autosave", "run-6-autosave")

        // When
        autosave(keeping.aRunOf(HAUNTED_HOUSE, "run-1"))
        val actual = keeping.chest.names.map { it.name }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an old autosave the saves would not throw away is tried again at the next answer`() {
        // Given
        val others = (1..5).map { SaveStore.Listed.Carded(SaveName(HAUNTED_HOUSE, "run-$it-autosave"), anAutosaveCard) }
        val stuck = RefusingChest(refused = Saved.Kept, listed = others)
        val autosaveIntoStuck = AutosaveService(stuck, StoppedClock())
        autosaveIntoStuck(inTheHallway)
        val expected = 2

        // When
        autosaveIntoStuck(inTheHallway.answering("0"))
        val actual = stuck.listings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run kept again after another runs old autosave would not go lists the saves again`() {
        // Given
        val others = (1..5).map { SaveStore.Listed.Carded(SaveName(HAUNTED_HOUSE, "run-$it-autosave"), anAutosaveCard) }
        val stuck = RefusingChest(refused = Saved.Kept, listed = others)
        val autosaveIntoStuck = AutosaveService(stuck, StoppedClock())
        autosaveIntoStuck(keeping.aRunOf(HAUNTED_HOUSE, "run-1"))
        autosaveIntoStuck(keeping.aRunOf(HAUNTED_HOUSE, "run-6"))
        val expected = 3

        // When
        autosaveIntoStuck(keeping.aRunOf(HAUNTED_HOUSE, "run-1"))
        val actual = stuck.listings

        // Then
        assertEquals(expected, actual)
    }
}
