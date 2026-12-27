package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.after
import com.yonatankarp.reroll.dnd.view.choice.atThePlayersFirstTurn
import com.yonatankarp.reroll.dnd.view.choice.labels
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Corin Vale at the roadside, asked where to walk, where to aim Sleep, and where Magic Missile's darts go: the squares
// that answer on the board, the squares an area lands on, the picking bar, and how often each goblin is chosen.

private const val MOVE = "move"
private const val SLEEP = "spell:srd52:spell/sleep|aim"
private const val MAGIC_MISSILE = "spell:srd52:spell/magic-missile|pick"
private const val ONE_AT_THE_FIRST_GOBLIN = "+roadside:goblin-warrior-1"

/** The board once Corin's first turn at the roadside is answered with each of [answers] in turn, and the list drawn then. */
private fun theBoardAfter(vararg answers: String): Pair<Combat?, List<Pair<String, String>>> {
    var (playing: Playing, asked: Decision<DndFrame, DndResume>) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
    for (answer in answers) asked = playing.after(asked, answer).first
    return THE_VIEW.combat(Pending.OfSystem(asked), playing.state) to playing.shown(asked).labels()
}

private fun Combat?.of(id: ActorId): Combat.Fighter = this?.fighters.orEmpty().first { it.id == id }

class SpotsTest {
    @Test
    fun `asked where to walk, each square listed answers it on the board, said as listed`() {
        // Given
        val (board, listed) = theBoardAfter(MOVE)
        val expected = listed.filterNot { it.first == STAY }

        // When
        val actual = board?.board?.spots.orEmpty().map { it.answers.single().value to it.said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square to walk to is where its answer names and costs the feet walked`() {
        // Given
        val expected = Triple(Combat.Square(8, 3), listOf(Option.Id("8,3")), "30 ft")

        // When
        val actual = theBoardAfter(MOVE).first?.board?.spots?.first()?.let { Triple(it.square, it.answers, it.cost) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `staying put while asked where to walk is on corin's own token`() {
        // Given
        val expected = listOf(Option.Id(STAY))

        // When
        val actual = theBoardAfter(MOVE).first.of(ActorId.PLAYER).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming sleep, each square listed answers it on the board, said as listed`() {
        // Given
        val (board, listed) = theBoardAfter(SLEEP)
        val expected = listed.filterNot { it.first == BACK }

        // When
        val actual = board?.board?.spots.orEmpty().map { it.answers.single().value to it.said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming sleep at a square in the open, it lands on that square and the three south and east of it, costing nothing`() {
        // Given
        val expected = setOf(Combat.Square(6, 6), Combat.Square(7, 6), Combat.Square(6, 7), Combat.Square(7, 7)) to null

        // When
        val actual = theBoardAfter(SLEEP).first?.board?.spots.orEmpty().first { it.square == Combat.Square(6, 6) }.let { it.area to it.cost }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming sleep at the map's corner, it lands only on the squares of the board`() {
        // Given
        val expected = setOf(Combat.Square(0, 0), Combat.Square(1, 0), Combat.Square(0, 1), Combat.Square(1, 1))

        // When
        val actual = theBoardAfter(SLEEP).first?.board?.spots.orEmpty().first { it.square == Combat.Square(0, 0) }.area

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming sleep, the picking bar asks where it lands and turns back, with nothing to cast yet`() {
        // Given
        val expected = Combat.Picking("Choose where it lands", null, Option.Id(BACK))

        // When
        val actual = theBoardAfter(SLEEP).first?.picking

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aiming sleep, turning back is on corin's own token too`() {
        // Given
        val expected = listOf(Option.Id(BACK))

        // When
        val actual = theBoardAfter(SLEEP).first.of(ActorId.PLAYER).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking magic missile's darts, the picking bar counts those chosen, with nothing to cast until all are`() {
        // Given
        val expected = Combat.Picking("1 of 3 chosen", null, Option.Id(BACK))

        // When
        val actual = theBoardAfter(MAGIC_MISSILE, ONE_AT_THE_FIRST_GOBLIN).first?.picking

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking magic missile's darts, it can be cast once every dart is aimed`() {
        // Given
        val expected = Combat.Picking("3 of 3 chosen", Option.Id(CAST), Option.Id(BACK))

        // When
        val actual = theBoardAfter(MAGIC_MISSILE, ONE_AT_THE_FIRST_GOBLIN, ONE_AT_THE_FIRST_GOBLIN, ONE_AT_THE_FIRST_GOBLIN).first?.picking

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking magic missile's darts, a goblin is chosen once for each dart at it and holds adding and taking back`() {
        // Given
        val expected = 2 to listOf(Option.Id(ONE_AT_THE_FIRST_GOBLIN), Option.Id("-roadside:goblin-warrior-1"))

        // When
        val actual = theBoardAfter(MAGIC_MISSILE, ONE_AT_THE_FIRST_GOBLIN, ONE_AT_THE_FIRST_GOBLIN).first.of(ROADSIDE_GOBLIN_1)
            .let { it.chosen to it.aimedAt }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking magic missile's darts, casting and turning back are on no token, only in the picking bar`() {
        // Given
        val expected = emptyList<Option.Id>()

        // When
        val actual = theBoardAfter(MAGIC_MISSILE, ONE_AT_THE_FIRST_GOBLIN, ONE_AT_THE_FIRST_GOBLIN, ONE_AT_THE_FIRST_GOBLIN)
            .first.of(ActorId.PLAYER).aimedAt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the turn itself each square listed once move is taken answers move and then that square, and nothing is picked`() {
        // Given
        val walks = theBoardAfter(MOVE).second.map { it.first }.filterNot { it == STAY }.map { listOf(MOVE, it) }.toSet()
        val expected = Triple(walks, null, 0)

        // When
        val actual = theBoardAfter().first.let { board ->
            Triple(board?.board?.spots.orEmpty().map { spot -> spot.answers.map { it.value } }.toSet(), board?.picking, board.of(ROADSIDE_GOBLIN_1).chosen)
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val STAY = "stay"
        const val BACK = "back"
        const val CAST = "cast"
    }
}
