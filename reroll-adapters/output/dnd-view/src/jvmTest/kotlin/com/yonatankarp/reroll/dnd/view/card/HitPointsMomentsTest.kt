package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand, the fighter pregen at level 1, asked how to take level 2's Hit Points where the run asks each time, with
// a companion fighter already up a level: the level's card while it is asked, and the step drawn as the level's tiles.

private val FIGHTER = SRD_FIGHTER.build.levels.first().characterClass

private val HOLLIS_AND_AN_ALLY: DndState = DndState(listOf(HOLLIS_CHOSEN.player, fighter(ALLY)))

/** The Hit Points of Hollis's level 2 asked as the system asks them, the average of a d10 with Constitution's 2, 8. */
private val THE_HIT_POINTS_ASKED: Pending<DndFrame, DndResume> = HitPointsChoice(ActorId.PLAYER, emptyList()).let { choice ->
    Pending.OfSystem(Decision("dnd5.5e:build:player:2:hitPoints", ActorId.PLAYER, "Hit Points at level up.", HitPointsChoice.options(8), choice))
}

/** What [events] said, each told against the state the ones before it left, and the state they leave. */
private fun said(before: DndState, vararg events: DndEvent): Pair<List<Telling.Said<DndState, DndEvent>>, DndState> {
    var state = before
    return events.map { event -> Telling.Said<DndState, DndEvent>(Occurrence.Own(event), state).also { state = state.apply(event) } } to state
}

/** The awarding answer: the points, and the companion's level. */
private val AWARDED = said(HOLLIS_AND_AN_ALLY, DndEvent.XpAwarded(900), DndEvent.CharacterAdvanced(ALLY, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20))

class HitPointsMomentsTest {
    @Test
    fun `while the hit points are asked the player is choosing them, first, the companion up a level done`() {
        // Given
        val (told, asking) = AWARDED
        val hollis = Card.Member(
            "Hollis Brand", "Hollis Brand reaches level 2", null, null, "Fighter · choosing Hit Points", Icon.CrossedSwords, Card.Member.Step.Choosing,
        )
        val expected = listOf(hollis, Card.Member.Step.Done)

        // When
        val members = THE_VIEW.moment(told, THE_HIT_POINTS_ASKED, asking)?.members.orEmpty()
        val actual = listOf(members.first(), members.last().step)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hit points asked on the answer that awarded the level are its fanfare, asked after a pick they are not`() {
        // Given
        val (told, asking) = AWARDED
        val expected = listOf(true, false)

        // When
        val actual = listOf(told, emptyList()).map { THE_VIEW.moment(it, THE_HIT_POINTS_ASKED, asking)?.fanfare }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hit points asked show no card of their own, the moment shows it`() {
        // Given
        val expected: Card? = null

        // When
        val actual = THE_VIEW.card(THE_HIT_POINTS_ASKED, AWARDED.second)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hit points asked are drawn as the level's tiles, the system's words on each, the class's hit die under the roll`() {
        // Given
        val expected = listOf("Level 2", "Hit Points at level up.") to listOf(
            Creation.Choice(HitPointsChoice.AVERAGE, "Take the average (8)", "Fighter · the same every time", null, selected = false, recommended = false),
            Creation.Choice(HitPointsChoice.ROLL.id, "Roll the Hit Die", "Fighter · d10 + Constitution", null, selected = false, recommended = false),
        )

        // When
        val shown = checkNotNull(THE_VIEW.creation(THE_HIT_POINTS_ASKED, AWARDED.second))
        val actual = listOf(shown.heading, shown.intro) to shown.choices

        // Then
        assertEquals(expected, actual)
    }
}
