package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// The player played by the policy, as a bot plays it, in a fight it may run from: it runs when the foes still standing
// have more than three times the Hit Points of its side still standing, unless the party has run from this fight
// before, and otherwise plays as a companion would. The fighter player on 5,5, a goblin beside it on 5,4.

/** The player at [hp] with [effects] on it, beside a goblin at [goblinHp], with [others] about, in a fight it may run from. */
private fun thePlayerAt(
    hp: Int,
    goblinHp: Int = 10,
    vararg others: Pair<Actor, Square>,
    effects: List<ActiveEffect> = emptyList(),
) = anArena(
    thePlayer(SRD_FIGHTER, hp = hp, effects = effects) to Square(5, 5),
    aGoblin(hp = goblinHp) to Square(5, 4),
    *others,
).withAWayOut()

private val FLEEING = fleeOption().id

/** The run as the party left the fight [encounter] when it ran from it, with no foe of it standing yet. */
private fun ranFrom(encounter: Encounter.Id) = DndEvent.Retreated(encounter, Retreat(emptyMap(), emptySet()))

/** Another fight than the arena's, one the party ran from elsewhere. */
private val ANOTHER_FIGHT = Encounter.Id("another")

private val SECOND_WIND = SECOND_WIND_OPTION.id

/** The player's choice of Second Wind. */
private val SECOND_WINDING = USING_SECOND_WIND.choice

class PartyFleeingTest {
    @Test
    fun `on 3 hit points against a goblin on 10, more than three times as many, the player flees`() {
        // Given
        val expected = FLEEING

        // When
        val actual = thePlayerAt(3).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on 4 hit points against a goblin on 10 the player stays and takes its second wind`() {
        // Given
        val expected = SECOND_WIND

        // When
        val actual = thePlayerAt(4).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on 3 hit points against a goblin on 9, exactly three times as many, the player stays`() {
        // Given
        val expected = SECOND_WIND

        // When
        val actual = thePlayerAt(3, goblinHp = 9).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outlasted in a fight the party has run from before, the player stays and takes its second wind`() {
        // Given
        val fight = thePlayerAt(3).after(ranFrom(A_FIGHT))
        val expected = SECOND_WIND

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outlasted after running from another fight, the player still flees this one`() {
        // Given
        val fight = thePlayerAt(3).after(ranFrom(ANOTHER_FIGHT))
        val expected = FLEEING

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion still standing on 1 hit point counts, and the player stays`() {
        // Given
        val fight = thePlayerAt(3, 10, aCompanion(hp = 1) to Square(9, 9))
        val expected = SECOND_WIND

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying companion does not count, and the player flees`() {
        // Given
        val fight = thePlayerAt(3, 10, aDyingCompanion(ALLY) to Square(9, 9))
        val expected = FLEEING

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins on 5 count and one dropped does not, and the player flees`() {
        // Given
        val fight = thePlayerAt(
            3,
            5,
            aGoblin(GOBLIN_2, hp = 5) to Square(6, 4),
            aGoblin(ActorId("goblin-3"), hp = 0) to Square(7, 4),
        )
        val expected = FLEEING

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no way out the outlasted player takes its second wind`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 3) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = SECOND_WIND

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `unhurt beside a goblin the player attacks rather than flee`() {
        // Given
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = thePlayerAt(12).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stunned, the outlasted player can only end its turn`() {
        // Given
        val fight = thePlayerAt(3, effects = listOf(given(Condition.Stunned, by = GOBLIN)))
        val expected = TurnChoice.Pass.option.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's second wind is worth twice the risk of falling a companion's is, as its fall ends the run`() {
        // Given
        val expected = 3.078477326171875

        // When
        val actual = thePlayerAt(4).worthOfTheTurns(SECOND_WINDING)

        // Then
        assertEquals(expected, actual)
    }
}
