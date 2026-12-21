package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.Portrait
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.THE_ROAD_PAINTED
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

// The card each save is kept with: the goblin ambush from the seed 1, on its painted road, turned back to the village
// to end it; the parlour, which shows no party.
class SaveCardTest {
    private val keeping = Keeping()
    private val onTheRoad = keeping.aRunOf(GOBLIN_AMBUSH, "1")

    private fun savedCardOf(session: Session, clock: StoppedClock = StoppedClock()): SaveCard? {
        SaveRunService(keeping.chest, clock)(session, "footsteps")
        return keeping.chest.cardOf(SaveName(session.adventure, "footsteps"))
    }

    private fun autosavedCardOf(session: Session): SaveCard? {
        AutosaveService(keeping.chest, StoppedClock())(session)
        return keeping.chest.cardOf(SaveName(session.adventure, "${session.seed}-autosave"))
    }

    /** The goblin ambush's road with the party shown as [sheet]. */
    private fun theRoadShowing(sheet: Sheet): Session =
        aRunOf(GOBLIN_AMBUSH, "1", shelf = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(keeping.saves, Portrait(sheet)))))

    @Test
    fun `a run the player saves is kept as the players`() {
        // Given
        val expected = SaveCard.Kind.Manual

        // When
        val actual = savedCardOf(onTheRoad)?.kind

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the game keeps after an answer is kept as its autosave`() {
        // Given
        val expected = SaveCard.Kind.Autosave

        // When
        val actual = autosavedCardOf(onTheRoad)?.kind

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save is kept with the time the clock says`() {
        // Given
        val evening = Instant.parse("2026-12-08T19:45:00Z")
        val expected = evening

        // When
        val actual = savedCardOf(onTheRoad, StoppedClock(evening))?.savedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave is kept with the time the clock says`() {
        // Given
        val expected = NOON

        // When
        val actual = autosavedCardOf(onTheRoad)?.savedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save shows the title of the scene it was kept in`() {
        // Given
        val expected = "Road"

        // When
        val actual = savedCardOf(onTheRoad)?.scene

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save shows the painting of the scene it was kept in`() {
        // Given
        val expected: PicturePath? = THE_ROAD_PAINTED

        // When
        val actual = savedCardOf(onTheRoad)?.picture

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save names the hero by the first sheet with its first figure`() {
        // Given
        val expected = "The hero · 2 Luck"

        // When
        val actual = savedCardOf(onTheRoad)?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save names the hero with the line under its title after a comma`() {
        // Given
        val ash = Sheet(ActorId.PLAYER, "Ash", "Human fighter", listOf(Sheet.Row("Hit points", "9 of 12")), emptyList())
        val expected = "Ash, Human fighter · 9 of 12 Hit points"

        // When
        val actual = savedCardOf(theRoadShowing(ash))?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line under the heros title that only says the title again is not said twice`() {
        // Given
        val ash = Sheet(ActorId.PLAYER, "Ash", "Ash", listOf(Sheet.Row("Hit points", "9 of 12")), emptyList())
        val expected = "Ash · 9 of 12 Hit points"

        // When
        val actual = savedCardOf(theRoadShowing(ash))?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with no figures in view is named by the title alone`() {
        // Given
        val ash = Sheet(ActorId.PLAYER, "Ash", null, emptyList(), listOf("Poisoned"))
        val expected = "Ash"

        // When
        val actual = savedCardOf(theRoadShowing(ash))?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero whose sheet has a blank title is named by the line under it and its figure`() {
        // Given
        val nobody = Sheet(ActorId.PLAYER, " ", "Human fighter", listOf(Sheet.Row("Luck", "2")), emptyList())
        val expected = "Human fighter · 2 Luck"

        // When
        val actual = savedCardOf(theRoadShowing(nobody))?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of a run that shows no party names no hero`() {
        // Given
        val expected: String? = null

        // When
        val actual = savedCardOf(aRunOf(PARLOUR, "tea"))?.hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of a story under way is not ended`() {
        // Given
        val expected = false

        // When
        val actual = savedCardOf(onTheRoad)?.ended

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of a story that has ended says so`() {
        // Given
        val expected = true

        // When
        val actual = savedCardOf(onTheRoad.answering("1"))?.ended

        // Then
        assertEquals(expected, actual)
    }

    // As the saves list counts them: the start is a step, then each answer.
    @Test
    fun `a save of a run just started counts its start as its one step`() {
        // Given
        val expected = 1

        // When
        val actual = savedCardOf(onTheRoad)?.steps

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save counts the start and each answer as the steps played`() {
        // Given
        val expected = 2

        // When
        val actual = savedCardOf(onTheRoad.answering("1"))?.steps

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave counts the steps played as a save does`() {
        // Given
        val expected = 2

        // When
        val actual = autosavedCardOf(onTheRoad.answering("1"))?.steps

        // Then
        assertEquals(expected, actual)
    }
}
