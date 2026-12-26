package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Each attack checks its reach as it is made: on the attacker's own turn a target still standing that the action no
// longer reaches (pushed away since the routine began, or behind Total Cover) is passed over for the first foe in the
// Initiative order the action reaches, and with none the attack is lost. An Opportunity Attack, on the attacker's turn
// or off it, is made before the mover sets out and is not checked while the mover stands where it provoked it. The attacker's turn
// unless the test says otherwise; the fighter mastering a warhammer, a heavy crossbow or a glaive plays by MASTERY_RULES.

private val PLAYER = ActorId.PLAYER
private val WARHAMMER = swinging("warhammer")
private val HEAVY_CROSSBOW = swinging("heavy-crossbow")
private val A_GLAIVE = swinging("glaive")

/** Whom the attack roll went to, or null when none was made. */
private fun List<Occurrence<DndEvent>>.target(): ActorId? = filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
    .filterIsInstance<DndEvent.RollReported>().map { it.against }.filterIsInstance<DndEvent.RollReported.Against.Attack>()
    .singleOrNull()?.target

/** The fighter's attack roll with [action] at [target] by MASTERY_RULES, on d20s showing [faces]: whom it went to, and the d20s it took. */
private fun DndState.fighterAttacking(action: KnownAction.Id, target: ActorId, vararg faces: Int): Pair<ActorId?, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val result = MASTERY_RULES.runFrame(DndFrame.AttackRoll(PLAYER, action, target), this, dice)
    return result.events.target() to faces.take(faces.size - dice.left.size)
}

/** The fighter's hit with [action] on the goblin, its d20 an 18 and its damage dice (Savage Attacker's two) 1s, pushing it 10 feet. */
private fun DndState.pushingTheGoblin(action: KnownAction.Id): DndState =
    played(DndFrame.AttackRoll(PLAYER, action, GOBLIN), 18, 1, 1, rules = MASTERY_RULES).state

/** [attacker]'s Opportunity Attack with [action] at [mover], provoked from [from], on d20s showing [faces]: whom it went to. */
private fun DndState.opportunityAttack(attacker: ActorId, action: KnownAction.Id, mover: ActorId, from: Square, vararg faces: Int): ActorId? =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(attacker, action, mover, opportunity = true, provokedFrom = from), this, ScriptedDice(faces.toList()))
        .events.target()

class AttackReachTest {
    @Test
    fun `the next swing at a goblin the warhammer pushed out of reach goes to a goblin in reach`() {
        // Given: the goblin on 5,4 pushed to 5,2, a second goblin beside the fighter
        val fight = anArena(
            theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(4, 5),
        ).pushingTheGoblin(WARHAMMER)
        val expected = GOBLIN_2

        // When
        val actual = fight.fighterAttacking(WARHAMMER, GOBLIN, 15).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next swing at a goblin the warhammer pushed out of reach is lost with no other goblin in reach`() {
        // Given: a second goblin 15 feet off
        val fight = anArena(
            theFighterMastering("warhammer") to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 8),
        ).pushingTheGoblin(WARHAMMER)
        val expected = null to emptyList<Int>()

        // When
        val actual = fight.fighterAttacking(WARHAMMER, GOBLIN, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next bolt at a goblin the heavy crossbow pushed past its normal range has disadvantage`() {
        // Given: the goblin 95 feet off pushed to 105, past the crossbow's 100
        val fight = anArena(theFighterMastering("heavy-crossbow") to Square(5, 1), aGoblin() to Square(5, 20))
            .pushingTheGoblin(HEAVY_CROSSBOW)
        val expected = GOBLIN to listOf(15, 3)

        // When
        val actual = fight.fighterAttacking(HEAVY_CROSSBOW, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glaive still reaches a goblin 10 feet off`() {
        // Given
        val fight = anArena(theFighterMastering("glaive") to Square(5, 5), aGoblin() to Square(5, 3))
        val expected = GOBLIN

        // When
        val actual = fight.fighterAttacking(A_GLAIVE, GOBLIN, 15).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glaive's attack at a goblin 15 feet off is lost`() {
        // Given
        val fight = anArena(theFighterMastering("glaive") to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = null to emptyList<Int>()

        // When
        val actual = fight.fighterAttacking(A_GLAIVE, GOBLIN, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown at a goblin within its long range is still made`() {
        // Given: the goblin 50 feet off, within the dagger's 60
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 14), aGoblin() to Square(5, 4))
        val expected = GOBLIN

        // When
        val actual = attacked(fight, PLAYER, THROWN_DAGGER, GOBLIN, 15, 15).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin standing behind total cover from the archer is passed over for one in the open`() {
        // Given: a wall down column 3 between the fighter on 1,2 and the goblin on 5,2, the second goblin in the open
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray())
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 8),
            terrain = terrainOf(wall),
        )
        val expected = GOBLIN_2

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 15, 15).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's attack at a player 10 feet off on its own turn goes to the ally beside it`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6), anAlly() to Square(5, 3))
        val expected = ALLY

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off the goblin's turn its opportunity attack at the player 10 feet off is still made, as a walk's opportunity attack comes before the walk`() {
        // Given: the player's turn, setting out from 10 feet off on a walk through the goblin's reach
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6)).onTurnOf(PLAYER)
        val expected = PLAYER

        // When
        val actual = fight.opportunityAttack(GOBLIN, SCIMITAR, PLAYER, Square(5, 6), 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the fighter's own turn its opportunity attack at a goblin 10 feet off is still made`() {
        // Given: the fighter's turn, its Reaction kept for the Opportunity Attack at a goblin its spell sends fleeing
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 3))
        val expected = GOBLIN

        // When
        val actual = fight.opportunityAttack(PLAYER, LONGSWORD, GOBLIN, Square(5, 3), 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the fighter's own turn with its reaction spent its own attack at a goblin 10 feet off is lost`() {
        // Given: the fighter's turn, its Reaction spent earlier (Shield), the goblin 10 feet off and none nearer
        val fighter = thePlayer(SRD_FIGHTER).copy(budget = Actor.Budget(action = true, bonusAction = true, reaction = false))
        val fight = anArena(fighter to Square(5, 5), aGoblin() to Square(5, 3))
        val expected = null

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 15).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking through the goblin's reach from 10 feet off is still attacked as it leaves, though it set out out of reach`() {
        // Given: the fighter on 3,5, 10 feet from the goblin, walking to 7,4 past it with the 20 feet it has left, too few
        // to go round its reach
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(3, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(3, 5), moved = 10)
        val expected = listOf(PLAYER)

        // When: the goblin's Opportunity Attack a 2, a miss
        val actual = fight.played(DndFrame.Move(PLAYER, Square(7, 4)), 2).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
            .map { it.target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off the fighter's turn its attack that is no opportunity attack, as a reroll of one, at a goblin 10 feet off is still made`() {
        // Given: the goblin's turn, the goblin 10 feet off; an attack roll off the attacker's turn with no mark of an
        // Opportunity Attack (Cleave's, or a reroll of an attack that was not one)
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 3)).onTurnOf(GOBLIN)
        val expected = GOBLIN

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 15).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glaive's opportunity attack at a goblin still where it provoked it is made though a wall stands between`() {
        // Given: the goblin's turn, setting out from 3,2, 10 feet from the fighter on 1,2 across the wall down column 2;
        // the attack comes as it leaves the fighter's reach later on its walk, not where it set out
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(2, it) }.toTypedArray())
        val fight = anArena(theFighterMastering("glaive") to Square(1, 2), aGoblin() to Square(3, 2), terrain = terrainOf(wall))
            .onTurnOf(GOBLIN)
        val expected = GOBLIN

        // When
        val actual = MASTERY_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, A_GLAIVE, GOBLIN, opportunity = true, provokedFrom = Square(3, 2)), fight, ScriptedDice(listOf(15, 1, 1)),
        ).events.target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the fighter's own turn its rerolled opportunity attack at a goblin since moved out of reach is lost, not sent to another`() {
        // Given: the fighter's turn; the goblin provoked it from 5,4 and now stands on 5,2, 15 feet off; a second
        // goblin beside the fighter on 4,5
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(4, 5))
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.played(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), 15).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
            .map { it.target }

        // Then
        assertEquals(expected, actual)
    }
}
