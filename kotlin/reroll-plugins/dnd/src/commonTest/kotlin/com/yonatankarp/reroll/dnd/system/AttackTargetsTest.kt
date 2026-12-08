package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Who a turn's attacks may go to: a foe in the Initiative order, standing, not behind Total Cover and not the one that
// charmed the attacker; a creature with no square stands beside every foe. The fights are set up by hand on open ground of 30 by 30, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE = Option(Option.Id("move"), "Move (30 ft left)")

private val LONGSWORD_KEY = "weapon:srd52:item/longsword"
private val SHORTBOW_KEY = "weapon:srd52:item/shortbow"
private val UNARMED_KEY = "unarmed-strike"

private fun DndState.offered(): List<Option> = requireNotNull(ARENA_RULES.nextDecision(this)).options

private fun atTheGoblin(vararg keys: String, target: ActorId = GOBLIN, looks: String = "unhurt") =
    keys.map { attackOption(it, target, looks) }

class AttackTargetsTest {
    @Test
    fun `a dying fighter is no target, its ally still standing is`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(20, 20),
        )
        val expected = listOf(attackOption("monster:1", ALLY, "12 HP"), MOVE) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind total cover is no target, one in the open is`() {
        // Given
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray())
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 8),
            terrain = terrainOf(wall),
        )
        val expected = listOf(attackOption(SHORTBOW_KEY, GOBLIN_2, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind three-quarters cover can still be shot`() {
        // Given
        val cover = List(30) { ".".repeat(30) }.marked('t', Square(3, 2))
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), terrain = terrainOf(cover),
        )
        val expected = listOf(attackOption(SHORTBOW_KEY, GOBLIN, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + HIDE_OPTION + studyOption(GOBLIN) +
            PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down or dead is no target`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4),
            aGoblin(GOBLIN_2, hp = 0) to Square(6, 4), aGoblin(GOBLIN_3) to Square(20, 20),
        )
        val expected = listOf(attackOption(SHORTBOW_KEY, GOBLIN_3, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN_3) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the fighter but not in the initiative order is no target`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(20, 20))
            .withOutsider(aGoblin(GOBLIN_2), Square(5, 4))
        val expected = listOf(attackOption(SHORTBOW_KEY, GOBLIN, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charmed fighter may not attack the goblin that charmed it`() {
        // Given
        val charmed = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Charmed, by = GOBLIN)))
        val fight = anArena(charmed to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = atTheGoblin(LONGSWORD_KEY, SHORTBOW_KEY, target = GOBLIN_2) + SECOND_WIND_OPTION +
            atTheGoblin(UNARMED_KEY, target = GOBLIN_2) + MOVE +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no square stands beside every foe, however far`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(25, 25)).withoutSquare(GOBLIN)
        val expected = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") } + A_GOBLINS_TACTICS +
            PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the fighter is no target`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 4), aGoblin() to Square(20, 20))
        val expected = listOf(attackOption(SHORTBOW_KEY, GOBLIN, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            helpCheckOption(ALLY) +
            PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

}
