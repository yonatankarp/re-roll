package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Which objects on the map the fighter on 5,5 is offered to attack on its turn, and with what.

class ObjectOfferedTest {
    @Test
    fun `a crate beside the fighter is offered to the longsword, the shortbow and an Unarmed Strike`() {
        // Given
        val expected = listOf(smashOption(WITH_THE_LONGSWORD), smashOption(WITH_THE_SHORTBOW), smashOption(BARE_HANDED))

        // When
        val actual = theFighterBeside(aCrate()).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate 10 feet off is out of the longsword's reach and offered to the shortbow alone`() {
        // Given
        val expected = listOf(smashOption(WITH_THE_SHORTBOW))

        // When
        val actual = theFighterBeside(aCrate(Square(5, 3))).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a large crate is reached at its nearest square`() {
        // Given
        val expected = listOf(smashOption(WITH_THE_LONGSWORD), smashOption(WITH_THE_SHORTBOW), smashOption(BARE_HANDED))

        // When
        val actual = theFighterBeside(aCrate(Square(7, 3), Square(6, 3), Square(7, 4), Square(6, 4))).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate behind a wall is behind total cover and not offered`() {
        // Given
        val wall = walledOn(*(0 until 30).map { Square(it, 3) }.toTypedArray())
        val expected = emptyList<Option>()

        // When
        val actual = theFighterBeside(aCrate(Square(5, 1)), terrain = wall).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a destroyed crate is not offered`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = theFighterBeside(aCrate(), hp = 0).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the fighter is offered no crate`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER).copy(budget = ACTION_SPENT)
        val expected = emptyList<Option>()

        // When
        val actual = anArenaWith(listOf(Combat.Thing(aCrate(), 10)), fighter to Square(5, 5), aGoblin() to Square(20, 20))
            .smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion beside a crate is offered no attack on it, as only the player attacks objects yet`() {
        // Given
        val ally = anAlly()
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(), 10)), ally to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(20, 20),
            aGoblin() to Square(25, 25),
        )
        val expected = emptyList<TurnChoice.Smash>()

        // When
        val actual = ally.smashes(fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside a crate is never offered it`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = anArenaWith(listOf(Combat.Thing(aCrate(), 10)), aGoblin() to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(20, 20))
            .smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the fog a crate the party has not seen is not offered`() {
        // Given
        val expected = emptyList<Option>()

        // When
        val actual = aFoggedFightWith(revealed = emptySet()).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the fog a crate the party has seen is offered`() {
        // Given
        val expected = listOf(smashOption(WITH_THE_LONGSWORD), smashOption(WITH_THE_SHORTBOW), smashOption(BARE_HANDED))

        // When
        val actual = aFoggedFightWith(revealed = setOf(Square(2, 2))).smashesOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter attacks the crate with disadvantage`() {
        // Given
        val prone = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = ActorId.PLAYER)))
        val fight = anArenaWith(listOf(Combat.Thing(aCrate(), 10)), prone to Square(5, 5), aGoblin() to Square(20, 20))
        val expected = listOf(rolledAgainst(3, 8, 15, hit = false, setAside = 15))

        // When
        val actual = fight.smashing(15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the fighter gives its shortbow disadvantage against the crate`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(5, 2)), 10)), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(6, 6),
        )
        val expected = DndEvent.RollReported.Against.Object(THE_CRATE, 15, AttackOutcome.Miss, WITH_THE_SHORTBOW)

        // When
        val actual = fight.smashing(15, 3, action = WITH_THE_SHORTBOW).filterIsInstance<DndEvent.RollReported>().single().against

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter aims at the crate's square with the least cover, though another square is nearer`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(5, 2), Square(6, 3)), 10)), thePlayer(SRD_FIGHTER) to Square(5, 5),
            aGoblin() to Square(20, 20), terrain = groundWith(half = setOf(Square(6, 4))),
        )
        val expected = DndEvent.RollReported.Against.Object(THE_CRATE, 15, AttackOutcome.Hit(critical = false), WITH_THE_SHORTBOW)

        // When
        val actual = fight.smashing(13, 4, action = WITH_THE_SHORTBOW).filterIsInstance<DndEvent.RollReported>().single().against

        // Then
        assertEquals(expected, actual)
    }

    // From 5,5 the barricade's 3,2 is behind three-quarters cover, and 3,2 would give 2,2 half cover were it a wall.
    @Test
    fun `a barricade's own squares give none of its squares cover`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(2, 2), Square(3, 2), fills = true), 10)), thePlayer(SRD_FIGHTER) to Square(5, 5),
            aGoblin() to Square(20, 20),
            terrain = groundWith(walls = setOf(Square(2, 2), Square(3, 2)), threeQuarters = setOf(Square(4, 3))),
        )
        val expected = DndEvent.RollReported.Against.Object(THE_CRATE, 15, AttackOutcome.Hit(critical = false), WITH_THE_SHORTBOW)

        // When
        val actual = fight.smashing(12, 4, action = WITH_THE_SHORTBOW).filterIsInstance<DndEvent.RollReported>().single().against

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin between the fighter and the crate gives the crate no cover`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(5, 1)), 10)), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 0) to Square(5, 3),
        )
        val expected = DndEvent.RollReported.Against.Object(THE_CRATE, 15, AttackOutcome.Hit(critical = false), WITH_THE_SHORTBOW)

        // When
        val actual = fight.smashing(13, 4, action = WITH_THE_SHORTBOW).filterIsInstance<DndEvent.RollReported>().single().against

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin between the fighter and the crate gives the crate half cover, 2 more armor class`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(5, 1)), 10)), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 3),
        )
        val expected = DndEvent.RollReported.Against.Object(THE_CRATE, 17, AttackOutcome.Miss, WITH_THE_SHORTBOW)

        // When
        val actual = fight.smashing(13, 4, action = WITH_THE_SHORTBOW).filterIsInstance<DndEvent.RollReported>().single().against

        // Then
        assertEquals(expected, actual)
    }
}

// The fighter on 2,3 of the fogged room, a goblin on 10,3, and a crate on 2,2, seen by the party where [revealed] says.
private fun aFoggedFightWith(revealed: Set<Square>): DndState {
    val room = checkNotNull(aFoggedFight(thePlayer(SRD_FIGHTER) to Square(2, 3)).combat)
    return anArenaWith(
        listOf(Combat.Thing(aCrate(Square(2, 2)), 10)), thePlayer(SRD_FIGHTER) to Square(2, 3), aGoblin() to Square(10, 3),
        terrain = room.terrain, picture = room.picture, revealed = revealed,
    )
}
