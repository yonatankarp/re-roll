package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a battle board reads of a fight, each the answer of the rule the fight is played by. On open ground of 30 by 30
// unless a test draws a room: the fighter on 5,5 with a goblin warrior beside it on 5,4.

/** The rules of a run with the SRD's pregens, monsters and gear and the goblins made up for tactics. */
private val RULEBOOK = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
        SRD_MONSTERS + TACTIC_GOBLINS,
        items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val READS = FightReads.of(RULEBOOK)

private val THE_FIGHTER = thePlayer(SRD_FIGHTER)

private val THE_FIGHTER_BESIDE_A_GOBLIN = anArena(THE_FIGHTER to Square(5, 5), aGoblin() to Square(5, 4))

class FightReadsTest {
    @Test
    fun `the squares seen now are those the party sees in the dark room`() {
        // Given
        val fight = aGoblinInTheDarkBesideTheFighter()
        val expected = fight.partySight(RULEBOOK).squares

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
    fun `the squares to move to are the walks the rules offer the fighter beside a goblin`() {
        // Given
        val expected = THE_FIGHTER.squaresToMove(THE_FIGHTER_BESIDE_A_GOBLIN, RULEBOOK)

        // When
        val actual = READS.squaresToMove(THE_FIGHTER_BESIDE_A_GOBLIN, THE_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping out of the goblin's reach provokes the goblin`() {
        // Given
        val away = THE_FIGHTER.squaresToMove(THE_FIGHTER_BESIDE_A_GOBLIN, RULEBOOK).first { it.reach.square == Square(5, 7) }
        val expected = listOf(GOBLIN)

        // When
        val actual = READS.provokedBy(THE_FIGHTER_BESIDE_A_GOBLIN, THE_FIGHTER, away)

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
    fun `sleep aimed at a square spans it and every square beside it`() {
        // Given
        val wizard = aWizard(1)
        val fight = anArena(wizard to Square(5, 16))
        val expected = (3..5).flatMap { y -> (4..6).map { x -> Square(x, y) } }.toSet()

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
