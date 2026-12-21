package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.FIGHTING
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_CUES_PLAYED
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.Walk
import com.yonatankarp.reroll.ui.fixtures.aWalkThroughTheCues
import com.yonatankarp.reroll.ui.fixtures.aWalkUpToTheFight
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// What the game screen's holder plays over the board for an answer, the cues the answer brought about, and the plate of
// the foes the party first sees, never for a run begun, and each kind of foe once a run.
class CuesHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val theGoblins = listOf(
        Combat.Fighter.Kind("Goblin Warrior", WARRIOR_TOKEN),
        Combat.Fighter.Kind("Goblin Chief", CHIEF_TOKEN),
    )

    private fun aRunStandingAt(start: Session, chest: Chest = Chest(), opening: Opening = Opening.New(emptyMap())) =
        playHolder(cardOf(THE_OLD_ROAD), opening, theRuns(StartsAt(start), chest = chest), table, worker).also { table.advanceUntilIdle() }

    private fun aSaveKeptAt(run: Session): Pair<Chest, Opening> {
        val save = SaveName(PluginId.of(THE_OLD_ROAD), "kept")
        return Chest().apply { keep(run, save.name) } to Opening.Load(save)
    }

    private fun PlayHolder.answerFirst() {
        choose(checkNotNull(screen.value.page).numbered.first())
        table.advanceUntilIdle()
    }

    private fun PlayHolder.goUpTheHill() {
        choose(checkNotNull(screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
    }

    @Test
    fun `an answer plays the cues it brought about`() {
        // Given
        val holder = aRunStandingAt(aWalkThroughTheCues())
        val expected = RecordedView.of("combat-gained").cues

        // When
        holder.answerFirst()
        val actual = holder.screen.value.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run begun where cues were just played plays none`() {
        // Given
        val expected = emptyList<Cue>()

        // When
        val actual = aRunStandingAt(aWalkThroughTheCues().walkedTo(THE_CUES_PLAYED)).screen.value.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cues put away leave the board`() {
        // Given
        val holder = aRunStandingAt(aWalkThroughTheCues())
        holder.answerFirst()
        val expected = emptyList<Cue>()

        // When
        holder.putAwayTheCues()
        val actual = holder.screen.value.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going into the fight shows the plate of the goblins first seen`() {
        // Given
        val holder = aRunStandingAt(aWalkUpToTheFight())
        val expected = theGoblins

        // When
        holder.goUpTheHill()
        val actual = holder.screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run begun in the fight shows no plate of the goblins already there`() {
        // Given
        val expected = emptyList<Combat.Fighter.Kind>()

        // When
        val actual = aRunStandingAt(aWalkUpToTheFight().walkedTo(FIGHTING)).screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins seen once are not shown again when the fight is come to again`() {
        // Given
        val holder = aRunStandingAt(aWalkUpToTheFight().copy(forgiving = true))
        holder.goUpTheHill()
        holder.undo()
        table.advanceUntilIdle()
        val expected = emptyList<Combat.Fighter.Kind>()

        // When
        holder.goUpTheHill()
        val actual = holder.screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up in the fight shows no plate of the goblins already there`() {
        // Given
        val (chest, opening) = aSaveKeptAt(aWalkUpToTheFight().walkedTo(FIGHTING))
        val expected = emptyList<Combat.Fighter.Kind>()

        // When
        val actual = aRunStandingAt(aWalkUpToTheFight(), chest, opening).screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up where cues were just played plays none`() {
        // Given
        val (chest, opening) = aSaveKeptAt(aWalkThroughTheCues().walkedTo(THE_CUES_PLAYED))
        val expected = emptyList<Cue>()

        // When
        val actual = aRunStandingAt(aWalkThroughTheCues(), chest, opening).screen.value.cues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally with a picture of its own is no foe first seen`() {
        // Given
        val holder = aRunStandingAt(aWalkUpToAFightWithAWolfAtTheirSide())
        val expected = theGoblins

        // When
        holder.goUpTheHill()
        val actual = holder.screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }

    /** The walk up to the fight on the road, where Bram fights as a wolf, with a picture of its own. */
    private fun aWalkUpToAFightWithAWolfAtTheirSide(): Walk {
        val walk = aWalkUpToTheFight()
        val fighting = walk.stops.getValue(FIGHTING)
        val fight = checkNotNull(fighting.combat)
        val wolf = fight.fighters.map { fighter ->
            if (fighter.side == Combat.Side.Enemy) fighter else Combat.Fighter(
                fighter.id, fighter.name, fighter.side, fighter.acting, fighter.details, fighter.square, fighter.picture,
                health = fighter.health, kind = Combat.Fighter.Kind("Wolf", WARRIOR_TOKEN),
            )
        }
        return walk.copy(stops = walk.stops + (FIGHTING to fighting.copy(combat = Combat(fight.title, wolf, fight.board))))
    }

    @Test
    fun `the plate put away leaves the page`() {
        // Given
        val holder = aRunStandingAt(aWalkUpToTheFight())
        holder.goUpTheHill()
        val expected = emptyList<Combat.Fighter.Kind>()

        // When
        holder.putAwayTheSight()
        val actual = holder.screen.value.sighted

        // Then
        assertEquals(expected, actual)
    }
}
