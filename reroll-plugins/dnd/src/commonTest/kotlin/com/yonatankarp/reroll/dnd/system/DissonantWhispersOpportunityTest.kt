package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin beside the wizard failing its save against Dissonant Whispers flees out of the wizard's reach, its own move
// with its Reaction, so the wizard makes an Opportunity Attack before it goes, even after a Disengage the goblin took
// on its own turn, which lasted that turn only. The 3d6 come to 12 and the goblin rolls 2 on its save.

/** The wizard's Reaction spent on its Opportunity Attack. */
private val THE_WIZARDS_REACTION: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Reaction))

/** The Reactions spent and the goblin's move, in the order they come, of a cast on dice showing [faces]. */
private fun DndState.reactionsAndFlight(vararg faces: Int): List<Occurrence<DndEvent>> =
    played(whispersAtTheGoblin(), *faces).events.filter { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event
        event is DndEvent.Moved || (event is DndEvent.BudgetSpent && event.part == Actor.Budget.Part.Reaction)
    }

class DissonantWhispersOpportunityTest {
    @Test
    fun `a goblin fleeing from beside the wizard provokes its opportunity attack, then goes`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 9))
        val expected = theGoblinFleeingTo(Square(5, 3), path = through("5,9 4,8 3,7 2,6 3,5 4,4 5,3")).let { (spent, moved) -> listOf(spent, THE_WIZARDS_REACTION, moved) }

        // When
        val actual = fight.reactionsAndFlight(3, 4, 5, 2, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the opportunity attack drops stays where it stood`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aGoblin(hp = 13) to Square(5, 9))
        val expected = listOf(Occurrence.Own(THE_GOBLINS_REACTION_SPENT), THE_WIZARDS_REACTION)

        // When
        val actual = fight.reactionsAndFlight(3, 4, 5, 2, 19, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that took the disengage on its own turn still provokes fleeing on the wizard's`() {
        // Given
        val disengaged = aGoblin(hp = 30, effects = listOf(tookThe(Tactic.Disengage, by = GOBLIN)))
        val fight = theWhisperingWizardOn(Square(5, 10), disengaged to Square(5, 9))
        val expected = theGoblinFleeingTo(Square(5, 3), path = through("5,9 4,8 3,7 2,6 3,5 4,4 5,3")).let { (spent, moved) -> listOf(spent, THE_WIZARDS_REACTION, moved) }

        // When
        val actual = fight.reactionsAndFlight(3, 4, 5, 2, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of the wizard's reach provokes nothing`() {
        // Given
        val fight = theWhisperingWizardOn(Square(5, 10), aSturdyGoblin() to Square(5, 8))
        val expected = theGoblinFleeingTo(Square(5, 2), path = through("5,8 4,7 3,6 2,5 3,4 4,3 5,2"))

        // When
        val actual = fight.reactionsAndFlight(3, 4, 5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the squares as far away, a goblin takes the one that keeps it in the fighter's reach`() {
        // Given
        val fight = anArena(
            aWhisperingWizard() to Square(0, 2),
            aSturdyGoblin() to Square(1, 2),
            fighter(FIGHTER) to Square(0, 3),
            terrain = openGround(3, 5),
        )
        val expected = theGoblinFleeingTo(Square(1, 4), path = through("1,2 1,3 1,4")).let { (spent, moved) -> listOf(spent, THE_WIZARDS_REACTION, moved) }

        // When
        val actual = fight.reactionsAndFlight(3, 4, 5, 2, 1)

        // Then
        assertEquals(expected, actual)
    }
}

/** The wizard's companion, a fighter beside the goblin. */
private val FIGHTER = ActorId("fighter")
