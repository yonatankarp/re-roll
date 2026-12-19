package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.aFreshGoblin
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A goblin warrior in a dark corner of a room the party knows only by what it sees, out of the sight of Hollis, who
// has no Darkvision: what is done to the goblin is not told, what it does to the party is.

private val THE_DARK_CORNER = Square(9, 0)

private val A_ROOM = Picture.of("room.webp", Picture.Crop(0, 0, 1000, 1000), 10, 10)

/** Hollis on 0,0 and the goblin in the dark corner, in fog when the map is cropped from a [picture]. */
private fun aGoblinInTheDark(picture: Picture? = A_ROOM): DndState {
    val goblin = aFreshGoblin(ROADSIDE_GOBLIN_1)
    val terrain = Terrain(
        GridSize(10, 10), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(), dark = setOf(THE_DARK_CORNER),
    )
    val combat = Combat(
        A_FIGHT, listOf(ActorId.PLAYER, goblin.id), 0, 1,
        placed(10, 10, ActorId.PLAYER to Square(0, 0), goblin.id to THE_DARK_CORNER), terrain, NO_WAY_OUT, null, 0,
        emptyMap(), null, emptyList(), picture,
    )
    return DndState(listOf(HOLLIS_CHOSEN.player, goblin), combat = combat)
}

class UnseenFoeLinesTest {
    @Test
    fun `a foe the party does not see falling is not told`() {
        // Given
        val fight = aGoblinInTheDark()

        // When
        val actual = told(NarrativeEvent.ActorDefeated(ROADSIDE_GOBLIN_1), fight)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a foe the party does not see taking damage is not told`() {
        // Given
        val fight = aGoblinInTheDark()

        // When
        val actual = told(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 3, critical = false, massive = false), fight)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a foe the party does not see attacking the hero is told by name`() {
        // Given
        val fight = aGoblinInTheDark()
        val roll = DndEvent.RollReported(
            ROADSIDE_GOBLIN_1, D20Face.of(12), 16,
            DndEvent.RollReported.Against.Attack(ActorId.PLAYER, 19, AttackOutcome.Miss),
        )
        val expected = "Goblin Warrior attacks Hollis Brand: rolled 12, total 16 against AC 19, miss."

        // When
        val actual = told(roll, fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same foe falling in a fight with no fog is told`() {
        // Given
        val fight = aGoblinInTheDark(picture = null)
        val expected = "Goblin Warrior is defeated."

        // When
        val actual = told(NarrativeEvent.ActorDefeated(ROADSIDE_GOBLIN_1), fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero is told of in the fog`() {
        // Given
        val fight = aGoblinInTheDark()
        val expected = "Hollis Brand regains 6 HP."

        // When
        val actual = told(DndEvent.Healed(ActorId.PLAYER, 6), fight)

        // Then
        assertEquals(expected, actual)
    }
}
