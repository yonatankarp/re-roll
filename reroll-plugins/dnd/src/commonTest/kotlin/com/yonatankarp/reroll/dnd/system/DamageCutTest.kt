package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that cuts a hit's damage by 1d6 + 3, as Deflect Missile does: taken at once, never asked, the
// cut rolled once the hit's own damage is. A goblin warrior hits a goblin warrior made up with the cut,
// with its Scimitar (1d6 + 2 Slashing, melee) or its Shortbow (1d6 + 2 Piercing, ranged), or one of the made-up goblins
// with its Flaming Bolt, on the faces given: the hit's dice first, then the cut's.

private val ARCHER = ActorId("archer")

// Where the made-up goblins print their cut, after their Scimitar and Shortbow.
private const val THE_CUTS_PLACE = 2

private val SPENT_ON_THE_CUT: DndEvent = DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Reaction, place = THE_CUTS_PLACE)

private val A_DEFLECT_SPENT: DndEvent = DndEvent.ResourceSpent(GOBLIN, Actor.Resource.of(DEFLECT_MISSILE_USES.name), 1)

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

/** A goblin warrior with the cut [statBlock] prints, on [budget], having [spent] what it has. */
private fun aCuttingGoblin(
    statBlock: ContentId = DEFLECTING_GOBLIN,
    budget: Actor.Budget = Actor.Budget.Whole,
    spent: Actor.Spent = Actor.Spent.Nothing,
): Actor = fighter(GOBLIN, Actor.Side.Enemy, hp = 10, budget = budget, statBlock = statBlock).copy(spent = spent)

/**
 * What the archer's hit with [action] on [target] spends of the target's (its Reaction and its uses) and how much damage
 * it deals it, on [faces].
 */
private fun hitWith(action: KnownAction.Id, target: Actor, vararg faces: Int, archer: ContentId = GOBLIN_WARRIOR): Pair<List<DndEvent>, Int> {
    val fight = anArena(fighter(ARCHER, Actor.Side.Enemy, statBlock = archer) to Square(5, 0), target to Square(5, 5))
    val events = fight.hit(ARCHER, action, GOBLIN, false, Edge.None, false, null, null, ARENA_RULEBOOK, ScriptedDice(faces.toList())).events
    val own = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
    val spent = own.filter { it is DndEvent.BudgetSpent || it is DndEvent.ResourceSpent }
    return spent to own.filterIsInstance<DndEvent.Damaged>().filter { it.actor == GOBLIN }.sumOf { it.amount }
}

class DamageCutTest {
    @Test
    fun `a shortbow hit on the deflecting goblin is cut by the roll after its own, spending its reaction and its use`() {
        // Given: the shot's 4 + 2 is 6, cut by 2 + 3
        val expected = listOf(SPENT_ON_THE_CUT, A_DEFLECT_SPENT) to 1

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin(), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut larger than the hit leaves no damage at all`() {
        // Given: the shot's 1 + 2 is 3, cut by 6 + 3
        val expected = listOf(SPENT_ON_THE_CUT, A_DEFLECT_SPENT) to 0

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin(), 1, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut larger than the first type of damage takes what is left of it off the next`() {
        // Given: the bolt's 1 + 2 Piercing and 4 Fire, cut by 2 + 3, take 3 off the Piercing and 2 off the Fire
        val expected = listOf(SPENT_ON_THE_CUT) to 2

        // When
        val actual = hitWith(FLAMING_BOLT, aCuttingGoblin(statBlock = BRACING_GOBLIN), 1, 4, 2, archer = BRACING_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scimitar hit on the deflecting goblin is not cut, since it holds against ranged attacks alone`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(SCIMITAR, aCuttingGoblin(), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scimitar hit of slashing damage on a goblin deflecting ranged slashing attacks is not cut, since it is a melee attack`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(SCIMITAR, aCuttingGoblin(statBlock = RANGED_DEFLECTING_GOBLIN), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long pike hit reaching 15 feet on a goblin deflecting ranged attacks is not cut, since it prints no range`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(LONG_PIKE, aCuttingGoblin(statBlock = RANGED_DEFLECTING_GOBLIN), 4, 2, archer = RANGED_DEFLECTING_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its reaction spent takes the whole shot`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin(budget = NO_REACTION), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept from taking reactions takes the whole shot`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin().takingNoReactions(), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated goblin takes the whole shot`() {
        // Given
        val expected = emptyList<DndEvent>() to 6
        val stunned = aCuttingGoblin().copy(effects = listOf(conditioned(Condition.Incapacitated)))

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, stunned, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose deflect missile is spent and not yet recharged takes the whole shot`() {
        // Given
        val expected = emptyList<DndEvent>() to 6
        val spent = Actor.Spent(mapOf(Actor.Resource.of(DEFLECT_MISSILE_USES.name) to 1))

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin(spent = spent), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut printed against any attack and any damage cuts a scimitar hit and spends no use`() {
        // Given: the swing's 4 + 2 is 6, cut by 2 + 3
        val expected = listOf(SPENT_ON_THE_CUT) to 1

        // When
        val actual = hitWith(SCIMITAR, aCuttingGoblin(statBlock = BRACING_GOBLIN), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut printed against slashing damage alone leaves a piercing shot whole`() {
        // Given
        val expected = emptyList<DndEvent>() to 6

        // When
        val actual = hitWith(GOBLIN_SHORTBOW, aCuttingGoblin(statBlock = SLASH_BRACING_GOBLIN), 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent deflect missile comes back on a 5 rolled as the goblins turn starts`() {
        // Given
        val expected = listOf(DndEvent.ResourceRestored(GOBLIN, Actor.Resource.of(DEFLECT_MISSILE_USES.name), DndEvent.ResourceRestored.Restoring.All))
        val spent = Actor.Spent(mapOf(Actor.Resource.of(DEFLECT_MISSILE_USES.name) to 1))

        // When
        val actual = aCuttingGoblin(spent = spent).recharged(ARENA_RULEBOOK, ScriptedDice(listOf(5)))

        // Then
        assertEquals(expected, actual)
    }
}
