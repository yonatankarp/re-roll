package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenAsThief
import com.yonatankarp.reroll.dnd.character.thiefPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The Thief's Second-Story Work: a Climb Speed, which goes over the map's difficult terrain at no extra cost, and a Long
// Jump by the higher of Strength and Dexterity, which clears the squares of creatures it passes. The level 3 Thief has a
// Dexterity of 17 and a Strength of 8; a rogue with no subclass walks, and jumps by its Strength.

/** The roadside fight with the rogue pregen playing [build], moved to 10,2 by the brambles, having Disengaged. */
private fun theRogueByTheBrambles(build: CharacterBuild): DndState =
    aRunAs(SRD_ROGUE).fighting(ROADSIDE_FIGHT, "start-0").withPlayer { it.copy(build = build) }
        .standing(ActorId.PLAYER, Square(10, 2)).disengaged()

/** The level 3 rogue playing [build], with nothing to hand, on 4,7 in an open field ringed by stunned goblins. */
private fun theRogueRingedByStunnedFoes(build: CharacterBuild): DndState {
    val ring = listOf(3 to 6, 4 to 6, 5 to 6, 3 to 7, 5 to 7, 3 to 8, 4 to 8, 5 to 8)
    val stunned = ring.mapIndexed { n, (x, y) ->
        goblin(ActorId("foe-$n")).copy(effects = listOf(conditioned(Condition.Stunned))) to Square(x, y)
    }
    return aField(*stunned.toTypedArray()).withPlayer { it.copy(build = build, inventory = Actor.Inventory(emptyList(), emptyList())) }
}

/** The fighter as a Thief with nothing to hand, having dashed, on 4,8 below stunned goblins filling rows 3 to 5. */
private fun aStrongThiefBelowABandOfStunnedFoes(): DndState {
    val thief = aRunAs(SRD_FIGHTER).player.copy(
        build = fighterPregenAsThief().built(), inventory = Actor.Inventory(emptyList(), emptyList()),
        effects = listOf(tookThe(Tactic.Dash, by = ActorId.PLAYER)),
    )
    val band = (3..5).flatMap { y ->
        (0..9).map { x -> goblin(ActorId("foe-$x-$y")).copy(effects = listOf(conditioned(Condition.Stunned))) to Square(x, y) }
    }
    val standing = listOf(thief to Square(4, 8)) + band
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1,
        placed(10, 9, *standing.map { (actor, square) -> actor.id to square }.toTypedArray()), openGround(10, 9),
        NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(),
    )
    return DndState(standing.map { it.first }, combat = combat)
}

class SecondStoryWorkTest {
    @Test
    fun `a thief climbs over the brambles at no extra cost`() {
        // Given
        val expected = A_THIEF_BY_THE_BRAMBLES

        // When
        val actual = theRogueByTheBrambles(thiefPregen().built()).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with no subclass walks through the brambles at double the cost`() {
        // Given
        val expected = A_ROGUE_BY_THE_BRAMBLES

        // When
        val actual = theRogueByTheBrambles(A_LEVEL_THREE_ROGUE).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thief jumps by its dexterity over the squares of stunned foes`() {
        // Given
        val expected = A_THIEF_RINGED_BY_STUNNED_FOES

        // When
        val actual = theRogueRingedByStunnedFoes(thiefPregen().built()).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with no subclass jumps by its strength over none of them`() {
        // Given
        val expected = A_ROGUE_RINGED_BY_STUNNED_FOES

        // When
        val actual = theRogueRingedByStunnedFoes(A_LEVEL_THREE_ROGUE).reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thief climbs the brambles and jumps a stunned goblin in one move`() {
        // Given
        val fight = theRogueByTheBrambles(thiefPregen().built()).withStunned(listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2))
        val expected = A_THIEF_BY_THE_BRAMBLES_AND_STUNNED_GOBLINS

        // When
        val actual = fight.reachesOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thief stronger than it is dexterous jumps by its strength`() {
        // Given
        val expected = A_STRONG_THIEF_BELOW_A_BAND_OF_STUNNED_FOES

        // When
        val actual = aStrongThiefBelowABandOfStunnedFoes().reachesOf()

        // Then
        assertEquals(expected, actual)
    }
}

/** The same fight with [goblins] stunned. */
private fun DndState.withStunned(goblins: List<ActorId>): DndState = DndState(
    actors.values.map { if (it.id in goblins) it.copy(effects = listOf(conditioned(Condition.Stunned))) else it },
    gold, difficulty, combat,
)
