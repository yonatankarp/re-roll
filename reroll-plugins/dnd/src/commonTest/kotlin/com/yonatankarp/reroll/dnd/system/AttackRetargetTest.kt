package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An attack whose target is already down goes, on the attacker's own turn, to the first foe in the Initiative order
// its action reaches: within the action's reach or range, not behind Total Cover, and not one it spares. With none, or
// for an Opportunity Attack, on the attacker's turn or off it, or any other attack off its turn, the attack is lost, and told so. The goblin
// warrior on 5,4 with its Scimitar (5 feet) and its Shortbow (80 feet, 320 long), the downed player beside it on 5,5,
// the goblin's turn unless the test says otherwise.

private val PLAYER = ActorId.PLAYER
private val CROCODILE = ActorId("crocodile")
private val BITE = KnownAction.Id.Printed(0)
private val TAIL = KnownAction.Id.Printed(1)

/** The goblin's attack with [action] at the downed player, lost, nothing rolled. */
private fun lostWith(action: KnownAction.Id) =
    Attacked(listOf(Occurrence.Own(DndEvent.AttackLost(GOBLIN, action, PLAYER, DndEvent.AttackLost.Why.Down))), emptyList())

private fun theGoblinBesideTheDownedPlayer(vararg others: Pair<Actor, Square>): DndState =
    anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), *others)

/** Whom the attack roll went to, or null when none was made. */
private fun Attacked.target(): ActorId? = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
    .filterIsInstance<DndEvent.RollReported>().map { it.against }.filterIsInstance<DndEvent.RollReported.Against.Attack>()
    .singleOrNull()?.target

// The attacks rolled, each by its action and target, once the crocodile bites the player on dice showing [faces].
private fun DndState.bitingThePlayer(vararg faces: Int): List<Pair<KnownAction.Id?, ActorId>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:0|player")), *faces).events
        .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
        .map { it.action to it.target }

// The crocodile on 5,4, its turn, biting a player on 1 Hit Point beside it, an ally on [ally]'s square.
private fun theCrocodileBesideAFaintPlayer(ally: Square): DndState = anArena(
    fighter(CROCODILE, Actor.Side.Enemy, hp = 85, statBlock = A_CROCODILE) to Square(5, 4),
    thePlayer(SRD_FIGHTER, hp = 1) to Square(5, 5),
    anAlly() to ally,
)

class AttackRetargetTest {
    @Test
    fun `an attack at a downed player goes to a foe within the scimitar's reach`() {
        // Given
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 3))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, ALLY, 11, A_HIT)), listOf(15))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe out of the scimitar's reach is passed over for one in reach later in the order`() {
        // Given
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 2), anAlly(ALLY_2) to Square(6, 3))
        val expected = ALLY_2

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no foe within the scimitar's reach the attack is lost`() {
        // Given: the ally 10 feet off
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 2))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(lostWith(SCIMITAR), actual)
    }

    @Test
    fun `the shortbow's attack goes to a foe within its long range that the scimitar does not reach`() {
        // Given: the ally 100 feet off
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 24))
        val expected = ALLY

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe beyond the shortbow's long range is not attacked`() {
        // Given: the ally 325 feet off, on a strip 70 squares long
        val fight = anArena(
            aGoblin() to Square(1, 1), thePlayer(SRD_FIGHTER, hp = 0) to Square(1, 2), anAlly() to Square(1, 66),
            terrain = openGround(3, 70),
        )

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 15)

        // Then
        assertEquals(lostWith(GOBLIN_SHORTBOW), actual)
    }

    @Test
    fun `a foe behind total cover is passed over for one in the open`() {
        // Given: a wall down column 3 between the goblin on 1,2 and the ally on 5,2, the second ally in the open
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray())
        val fight = anArena(
            aGoblin() to Square(1, 2), thePlayer(SRD_FIGHTER, hp = 0) to Square(1, 3), anAlly() to Square(5, 2),
            anAlly(ALLY_2) to Square(1, 8), terrain = terrainOf(wall),
        )
        val expected = ALLY_2

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every foe in range behind total cover the attack is lost`() {
        // Given
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray())
        val fight = anArena(
            aGoblin() to Square(1, 2), thePlayer(SRD_FIGHTER, hp = 0) to Square(1, 3), anAlly() to Square(5, 2),
            terrain = terrainOf(wall),
        )

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 15)

        // Then
        assertEquals(lostWith(GOBLIN_SHORTBOW), actual)
    }

    @Test
    fun `in fog the shortbow's attack passes over a goblin the party does not see for one it does`() {
        // Given: the fighter on 1,4, a goblin beside it in the darkness, another seen on 4,1, a third down beside it
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 4), aGoblin() to Square(1, 5), aGoblin(GOBLIN_2) to Square(4, 1),
            aGoblin(GOBLIN_3, hp = 0) to Square(2, 4), rows = THE_DARK_ROOM,
        )
        val expected = GOBLIN_2

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN_3, 15, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off the goblin's turn an attack at the downed player is lost`() {
        // Given: the ally beside the goblin, its turn
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 3)).onTurnOf(ALLY)

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15)

        // Then
        assertEquals(lostWith(SCIMITAR), actual)
    }

    @Test
    fun `on the goblin's own turn its opportunity attack at the downed player is lost, as it goes only to the creature that provoked it`() {
        // Given: the ally beside the goblin
        val fight = theGoblinBesideTheDownedPlayer(anAlly() to Square(5, 3))

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER, opportunity = true, provokedFrom = Square(5, 5)), fight, ScriptedDice(listOf(15)),
        ).events

        // Then
        assertEquals(lostWith(SCIMITAR).events, actual)
    }

    @Test
    fun `on the goblin's own turn with its reaction spent its attack at the downed player still goes to the ally in reach`() {
        // Given: the goblin's Reaction spent earlier in its turn, the ally beside it
        val spent = aGoblin().copy(budget = Actor.Budget(action = true, bonusAction = true, reaction = false))
        val fight = anArena(spent to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(5, 3))
        val expected = ALLY

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the wizard's own turn its opportunity attack at a goblin its whispers send fleeing is lost once another drops it`() {
        // Given: the ally first in the order beside the goblin on 13 Hit Points, the wizard's turn, a second goblin
        // beside the wizard
        val fight = anArena(
            anAlly() to Square(6, 9), aWhisperingWizard() to Square(5, 10), aGoblin(hp = 13) to Square(5, 9),
            aGoblin(GOBLIN_2) to Square(4, 10),
        ).onTurnOf(PLAYER)
        val expected = listOf(GOBLIN)

        // When: 12 Psychic, the save failed, each Opportunity Attack a 19 for 4
        val actual = fight.played(whispersAtTheGoblin(), 3, 4, 5, 2, 19, 4, 19, 4).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
            .map { it.target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tail at a downed ally passes over the creature the crocodile grapples for one in reach`() {
        // Given: the player beside the crocodile and held by it, a second ally 10 feet off
        val fight = anArena(
            fighter(CROCODILE, Actor.Side.Enemy, hp = 85, statBlock = A_CROCODILE) to Square(5, 4),
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Grappled, by = CROCODILE))) to Square(5, 5),
            anAlly(hp = 0) to Square(5, 3), anAlly(ALLY_2) to Square(5, 6),
        )
        val expected = ALLY_2

        // When
        val actual = attacked(fight, CROCODILE, TAIL, ALLY, 15).target()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the crocodile's tail goes to the ally within its reach once its bite drops the player`() {
        // Given: the ally 10 feet off
        val fight = theCrocodileBesideAFaintPlayer(ally = Square(5, 6))
        val expected = listOf<Pair<KnownAction.Id?, ActorId>>(BITE to PLAYER, TAIL to ALLY)

        // When
        val actual = fight.bitingThePlayer(19, 5, 5, 5, 10, 4, 4, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the crocodile's tail is lost once its bite drops the player with the ally beyond its reach`() {
        // Given: the ally 15 feet off
        val fight = theCrocodileBesideAFaintPlayer(ally = Square(5, 7))
        val expected = listOf<Pair<KnownAction.Id?, ActorId>>(BITE to PLAYER)

        // When
        val actual = fight.bitingThePlayer(19, 5, 5, 5, 10, 4, 4, 4)

        // Then
        assertEquals(expected, actual)
    }
}
