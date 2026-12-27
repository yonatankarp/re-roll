package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The "Level up!" card while the player picks what their level gives: Hollis Brand, the fighter pregen at level 1,
// asked a pick for level 2 (a subclass, as the view words any choice it is handed), with a companion fighter already
// up a level, or alone.

private val FIGHTER = SRD_FIGHTER.build.levels.first().characterClass

/** Hollis at level 1, with the companion fighter where [withAnAlly]. */
private fun hollisAtLevel1(withAnAlly: Boolean): DndState = DndState(listOfNotNull(HOLLIS_CHOSEN.player, fighter(ALLY).takeIf { withAnAlly }))

/** What [events] said, each told against the state the ones before it left, and the state they leave. */
private fun said(before: DndState, vararg events: DndEvent): Pair<List<Telling.Said<DndState, DndEvent>>, DndState> {
    var state = before
    return events.map { event -> Telling.Said<DndState, DndEvent>(Occurrence.Own(event), state).also { state = state.apply(event) } } to state
}

/** The level's pick of Hollis's subclass, with [answered] already picked for it. */
private fun theSubclassAsked(answered: List<CharacterBuild.Answer> = emptyList()): Pending<DndFrame, DndResume> {
    val choice = LevelChoice(ActorId.PLAYER, answered, Level.of(2), CharacterClass.Choice.Subclass, listOf(Pick.Subclass(CHAMPION)))
    return Pending.OfSystem(Decision(choice.key, ActorId.PLAYER, choice.prompt, choice.options, choice))
}

/** The awarding answer for the party of [before]: the points, and the companion's level where it has one. */
private fun awarded(before: DndState): Pair<List<Telling.Said<DndState, DndEvent>>, DndState> {
    val companion = DndEvent.CharacterAdvanced(ALLY, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20)
    return if (before.actors.containsKey(ALLY)) said(before, DndEvent.XpAwarded(900), companion) else said(before, DndEvent.XpAwarded(900))
}

private val HOLLIS_CHOOSING = Card.Member(
    "Hollis Brand", "Hollis Brand reaches level 2", null, null, "Fighter · choosing a subclass", Icon.CrossedSwords, Card.Member.Step.Choosing,
)

class PickMomentsTest {
    @Test
    fun `while the player picks, the companion already up a level is done and the player is choosing, the player first`() {
        // Given
        val (told, picking) = awarded(hollisAtLevel1(withAnAlly = true))
        val companion = checkNotNull(THE_VIEW.moment(told, picking)).members.single().copy(step = Card.Member.Step.Done)
        val expected = Card.of("Level up!", null, null, listOf(HOLLIS_CHOOSING, companion), fanfare = true)

        // When
        val actual = THE_VIEW.moment(told, theSubclassAsked(), picking)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the player picks with nobody else up a level, the card has the player's row alone`() {
        // Given
        val (told, picking) = awarded(hollisAtLevel1(withAnAlly = false))
        val expected = listOf(HOLLIS_CHOOSING)

        // When
        val actual = THE_VIEW.moment(told, theSubclassAsked(), picking)?.members

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the answer that awarded the level is a fanfare, not the next pick of the same level`() {
        // Given
        val (told, picking) = awarded(hollisAtLevel1(withAnAlly = true))
        val expected = listOf(true, false)

        // When
        val actual = listOf(told to emptyList(), emptyList<Telling.Said<DndState, DndEvent>>() to listOf(CharacterBuild.Answer.Subclass(CHAMPION)))
            .map { (said, answered) -> THE_VIEW.moment(said, theSubclassAsked(answered), picking)?.fanfare }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's pick shows no card of its own, the moment shows it`() {
        // Given
        val (_, picking) = awarded(hollisAtLevel1(withAnAlly = true))
        val expected: Card? = null

        // When
        val actual = THE_VIEW.card(theSubclassAsked(), picking)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the last pick the level's card is the plain one, with no row at a step`() {
        // Given
        val (_, picking) = awarded(hollisAtLevel1(withAnAlly = true))
        val (told, after) = said(picking, DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20))
        val expected = listOf("Hollis Brand reaches level 2" to null)

        // When
        val actual = THE_VIEW.moment(told, after)?.members?.map { it.heading to it.step }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion still at the player's level, who has not gone up with the party, is not done`() {
        // Given: Hollis and the companion both at level 2, Hollis asked a pick for level 3, the companion left behind
        val companion = DndEvent.CharacterAdvanced(ALLY, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20)
        val hollis = HOLLIS_CHOSEN.withHollis(hp = 20, build = fighterPregen(2).built()).player
        val picking = DndState(listOf(hollis, fighter(ALLY))).apply(companion)
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(3), CharacterClass.Choice.Subclass, listOf(Pick.Subclass(CHAMPION)))
        val asked = Pending.OfSystem<DndFrame, DndResume>(Decision(choice.key, ActorId.PLAYER, choice.prompt, choice.options, choice))
        val expected = listOf("Hollis Brand reaches level 3" to Card.Member.Step.Choosing)

        // When
        val actual = THE_VIEW.moment(emptyList(), asked, picking)?.members?.map { it.heading to it.step }

        // Then
        assertEquals(expected, actual)
    }
}
