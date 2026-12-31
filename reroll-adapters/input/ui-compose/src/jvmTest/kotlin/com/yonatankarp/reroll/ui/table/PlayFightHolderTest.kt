package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.shorterWay
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.MOVE
import com.yonatankarp.reroll.ui.fixtures.ROAD_MAP
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TWO_WAYS_TO
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.WHERE_TO_READS
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aRetargetOnTheRoad
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkToASquare
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theFightWithTwoWays
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The game screen's holder in the fight on the road as recorded: the fight it shows, and the battle
// map and tokens it reads for the board.
class PlayFightHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, gallery: Gallery = Gallery(), answers: WatchedAnswers = WatchedAnswers()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsAt(start), answers, pictures = theGallery(gallery)), table, worker)
            .also { table.advanceUntilIdle() }

    @Test
    fun `the page shows the fight the session shows`() {
        // Given
        val expected = RecordedView.of("combat-first-turn").combat

        // When
        val actual = aRunStandingAt(aWalkInTheFight()).screen.value.page?.combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road map and the goblins tokens are read for the board`() {
        // Given
        val expected = setOf(ROAD_MAP, WARRIOR_TOKEN, CHIEF_TOKEN)

        // When
        val actual = aRunStandingAt(aWalkInTheFight()).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tokens of goblins of no kind the plate would show are read for the board all the same`() {
        // Given
        val fight = RecordedView.of("combat-first-turn").combat
        val ofNoKind = Combat(fight.title, fight.fighters.map { with(it) { Combat.Fighter(id, name, side, acting, details, square, picture) } }, fight.board)
        val expected = setOf(ROAD_MAP, WARRIOR_TOKEN, CHIEF_TOKEN)

        // When
        val actual = aRunStandingAt(aWalkInTheFight(combat = ofNoKind)).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token the gallery has no picture for is left out so it shows its initial`() {
        // Given
        val expected = setOf(ROAD_MAP, WARRIOR_TOKEN)

        // When
        val actual = aRunStandingAt(aWalkInTheFight(), Gallery(lost = setOf(CHIEF_TOKEN))).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no fight reads nothing for a board`() {
        // Given
        val expected = emptySet<Any>()

        // When
        val actual = aRunStandingAt(aWalkAtTheCamp()).screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking to a square on the turn answers move and then the square in turn`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0"), answers = answers)
        val expected = listOf(MOVE, Option.Id("4,0"))

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking the shorter way to a square on the turn answers move and then the shorter way in turn`() {
        // Given
        val answers = WatchedAnswers()
        val twoWays = theFightWithTwoWays()
        val holder = aRunStandingAt(aWalkToASquare("10,9,shorter", fight = twoWays), answers = answers)
        val way = requireNotNull(requireNotNull(twoWays.board).spots.first { it.square == TWO_WAYS_TO }.shorterWay)
        val expected = listOf(MOVE, Option.Id("10,9,shorter"))

        // When
        holder.walk(way)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where a lost attack goes, the new goblin warrior's square answers with that warrior alone`() {
        // Given
        val answers = WatchedAnswers()
        val asking = aRetargetOnTheRoad()
        val holder = aRunStandingAt(asking, answers = answers)
        val atTheWarrior = requireNotNull(asking.fight?.board).spots.first { it.said.contains("Goblin Warrior 1") }
        val expected = atTheWarrior.answers

        // When
        holder.walk(atTheWarrior)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square the board does not offer is not walked to`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0"), answers = answers)
        val offBoard = Combat.Board.Spot(Combat.Square(4, 0), listOf(MOVE, Option.Id("4,0")), "20 ft", "20 ft", emptyList())
        val expected = emptyList<Option.Id>()

        // When
        holder.walk(offBoard)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square refused once move is taken leaves the run asking where to and says why`() {
        // Given
        val holder = aRunStandingAt(aWalkToASquare("4,0", refused = THE_PINES_BAR_THE_WAY))
        val expected = THE_PINES_BAR_THE_WAY to WHERE_TO_READS

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = holder.screen.value.let { it.refusal to it.page?.lines?.last()?.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused move walks to no square after it and says why`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0", moveRefused = THE_CHIEF_BARS_THE_WAY), answers = answers)
        val expected = listOf(MOVE) to THE_CHIEF_BARS_THE_WAY

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first } to holder.screen.value.refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square whose first answer the page no longer offers is not walked to`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0", askedWhereTo = true), answers = answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square is not walked to while the journal is open over the page`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0"), answers = answers)
        holder.toggleJournal()
        val expected = emptyList<Option.Id>()

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square whose first answer ends the adventure early is not walked to unasked`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunStandingAt(aWalkToASquare("4,0", endsEarly = setOf(MOVE)), answers = answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking the chief narrows what the number keys pick to what is aimed at the chief`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        val expected = listOf(
            "Throw Dagger: Goblin Chief (unhurt)", "Shortbow: Goblin Chief (unhurt)", "Fire Bolt: Goblin Chief (unhurt)",
            "Ray of Frost: Goblin Chief (unhurt)", "Read Spell Scroll (Magic Missile): Goblin Chief (unhurt)", "Magic Missile: Goblin Chief (unhurt)",
        )

        // When
        holder.pickFighter(THE_CHIEF)
        val actual = holder.screen.value.numbered.map { it.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin warrior with nothing aimed at it is picked to say why`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        val expected = THE_WARRIOR

        // When
        holder.pickFighter(THE_WARRIOR)
        val actual = holder.screen.value.picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bram with nothing aimed at him and nothing to say is not picked`() {
        // Given
        val holder = aRunStandingAt(aWalkInTheFight())
        val expected: ActorId? = null

        // When
        holder.pickFighter(ActorId("companion-2"))
        val actual = holder.screen.value.picked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pick is put away as the next page is shown`() {
        // Given
        val holder = aRunStandingAt(aWalkToASquare("4,0"))
        holder.pickFighter(THE_CHIEF)
        val expected: ActorId? = null

        // When
        holder.walk(theSquareByThePines())
        table.advanceUntilIdle()
        val actual = holder.screen.value.picked

        // Then
        assertEquals(expected, actual)
    }
}

private val THE_CHIEF = ActorId("rearguard:chief-1")

private val THE_WARRIOR = ActorId("rearguard:goblin-warrior-1")

private const val THE_PINES_BAR_THE_WAY = "The pines bar the way."

private const val THE_CHIEF_BARS_THE_WAY = "The chief bars the way."
