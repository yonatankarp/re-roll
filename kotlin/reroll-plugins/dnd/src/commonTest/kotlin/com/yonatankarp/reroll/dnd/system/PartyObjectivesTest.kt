package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion (the fighter, carrying only its longsword) on 5,5 with the turn, beside a crate on 5,4 and a barrel on 4,4,
// the player far off on 20,20. The goblin surrenders once the crate is destroyed; nothing gives up over the barrel.

private val THE_BARREL = MapObject.Id("barrel")
private val THE_GOBLIN = ActorId("goblin")
private val OVER_THE_CRATE =
    FightPlan(emptyList(), mapOf(THE_GOBLIN to FightPlan.Breaks(null, Break.Destroyed(listOf(THE_CRATE)))), emptyList())

/** The companion's fight with the crate and the barrel, each of [goblins] on its square, under [plan]. */
private fun aFightBeside(vararg goblins: Pair<Actor, Square>, plan: FightPlan = OVER_THE_CRATE): DndState = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4)), 10), Combat.Thing(aCrate(Square(4, 4), id = THE_BARREL), 10)),
    aCompanion(carrying = items("longsword")) to Square(5, 5), *goblins, thePlayer(SRD_FIGHTER) to Square(20, 20), plan = plan,
)

/** The answer that attacks [thing] with the longsword. */
private fun smashingWithTheLongsword(thing: MapObject.Id): Option.Id = TurnChoice.Smash(WITH_THE_LONGSWORD, thing).option.id

class PartyObjectivesTest {
    @Test
    fun `a companion with the goblin beside it attacks the goblin, not the crate it surrenders over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(6, 5))
        val expected = swinging("longsword", THE_GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no foe in reach attacks the crate the goblin surrenders over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25))
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion never attacks a crate nothing gives up over, and goes after the goblin`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), plan = FightPlan.NONE)
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate a fallen goblin would have surrendered over is no longer worth attacking`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN, hp = 0) to Square(25, 25), aGoblin(ActorId("goblin-2")) to Square(25, 20))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion is offered only the crate a foe gives up over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25))
        val expected = listOf(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE), TurnChoice.Smash(BARE_HANDED, THE_CRATE))

        // When
        val actual = fight.actors.getValue(ALLY).smashes(fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no foe in reach attacks the crate the goblin flees over`() {
        // Given
        val fleeing = FightPlan(emptyList(), mapOf(THE_GOBLIN to FightPlan.Breaks(Break.Destroyed(listOf(THE_CRATE)), null)), emptyList())
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), plan = fleeing)
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's suggested answer passes over a barrel listed first for the crate the goblin surrenders over`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(4, 4), id = THE_BARREL), 10), Combat.Thing(aCrate(Square(5, 4)), 10)),
            aCompanion(ActorId.PLAYER, carrying = items("longsword")) to Square(5, 5), aGoblin(THE_GOBLIN) to Square(25, 25),
            plan = OVER_THE_CRATE,
        )
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
