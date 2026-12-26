package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a battle board reads of a fight, each the answer of the rule the fight is played by. On open ground of 30 by 30
// unless a test draws another: the fighter on 5,5 with a goblin warrior beside it on 5,4.

/** The rules of a run with the SRD's pregens, monsters and gear and the goblins made up for tactics. */
internal val READS_RULEBOOK = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
        SRD_MONSTERS + TACTIC_GOBLINS,
        items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

internal val READS = FightReads.of(READS_RULEBOOK)

private val THE_FIGHTER = thePlayer(SRD_FIGHTER)

private val THE_FIGHTER_BESIDE_A_GOBLIN = anArena(THE_FIGHTER to Square(5, 5), aGoblin() to Square(5, 4))

class FightReadsTest {
    @Test
    fun `the fighter in the corner of the room sees its half of it and through the door`() {
        // Given
        val fight = aFoggedFight(THE_FIGHTER to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = seenOn(
            "ooooooo-----",
            "ooooooo-----",
            "ooooooo-----",
            "ooooooooo---",
            "oooooooooooo",
            "ooooooo-oooo",
            "ooooooo--ooo",
        )

        // When
        val actual = READS.seenNow(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter that walked 10 of its 30 feet has 20 left`() {
        // Given
        val fight = THE_FIGHTER_BESIDE_A_GOBLIN.apply(DndEvent.Moved(ActorId.PLAYER, Square(5, 5), 10))
        val expected = 20

        // When
        val actual = READS.feetLeft(fight, THE_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter alone at the end of a corridor walks up to 15 feet along it`() {
        // Given
        val fight = anArena(THE_FIGHTER to Square(0, 0), terrain = openGround(4, 1))
        val expected = setOf(
            aWalk(5, Square(1, 0)),
            aWalk(10, Square(1, 0), Square(2, 0)),
            aWalk(15, Square(1, 0), Square(2, 0), Square(3, 0)),
        )

        // When
        val actual = READS.squaresToMove(fight, THE_FIGHTER).toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping out of the goblin's reach provokes the goblin`() {
        // Given
        val away = aWalk(10, Square(5, 6), Square(5, 7))
        val expected = listOf(GOBLIN)

        // When
        val actual = READS.provokedBy(THE_FIGHTER_BESIDE_A_GOBLIN, THE_FIGHTER, away)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins strike in the order the walk leaves them, not the initiative order`() {
        // Given
        val first = aGoblin(GOBLIN_2)
        val second = aGoblin()
        val fight = anArena(THE_FIGHTER to Square(5, 5), first to Square(6, 4), second to Square(4, 6))
        val east = aWalk(15, Square(6, 5), Square(7, 5), Square(8, 5))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = READS.provokedBy(fight, THE_FIGHTER, east)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind another has half cover against the fighter`() {
        // Given
        val target = aGoblin()
        val fight = anArena(THE_FIGHTER to Square(1, 2), target to Square(5, 2), aGoblin(GOBLIN_2) to Square(3, 2))
        val expected = Cover.Half

        // When
        val actual = READS.coverAgainst(fight, THE_FIGHTER, target)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past a wall's corner has half cover from the fighter, though the fighter has none from it`() {
        // Given
        val goblin = aGoblin()
        val rows = listOf("......", "..#...", "......", "......")
        val fight = anArena(THE_FIGHTER to Square(0, 0), goblin to Square(3, 1), terrain = terrainOf(rows))
        val expected = Cover.Half to Cover.None

        // When
        val actual = READS.coverAgainst(fight, THE_FIGHTER, goblin) to READS.coverAgainst(fight, goblin, THE_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `thunderwave aimed north spans the three rows of three just past the wizard`() {
        // Given
        val wizard = aThunderingWizard()
        val fight = anArena(wizard to Square(5, 5))
        val expected = (2..4).flatMap { y -> (4..6).map { x -> Square(x, y) } }.toSet()

        // When
        val actual = READS.areaSquares(fight, wizard, THUNDERWAVE.id, Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed at a square spans it and the three south and east of it`() {
        // Given
        val wizard = aWizard(1)
        val fight = anArena(wizard to Square(5, 16))
        val expected = setOf(Square(5, 4), Square(6, 4), Square(5, 5), Square(6, 5))

        // When
        val actual = READS.areaSquares(fight, wizard, SLEEP.id, Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with a scimitar and then a glaive reaches 10 feet`() {
        // Given
        val expected = 10

        // When
        val actual = READS.meleeReach(aGlaiveGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with only its shortbow has no melee reach`() {
        // Given
        val expected: Int? = null

        // When
        val actual = READS.meleeReach(anArcherGoblin())

        // Then
        assertEquals(expected, actual)
    }
}
