package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CombatTest {
    private val theRoad = Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet())

    private fun theHeroOn(square: Combat.Square?) = Combat.Fighter(ActorId.PLAYER, "Corin Vale", Combat.Side.Ally, acting = true, listOf("HP 8 of 8"), square, null)

    @Test
    fun `a fight keeps its fighters as they were whatever becomes of the list given`() {
        // Given
        val fighters = mutableListOf(theHeroOn(Combat.Square(5, 4)))
        val fight = Combat("Initiative, round 1", fighters, theRoad)
        val expected = listOf(theHeroOn(Combat.Square(5, 4)))

        // When
        fighters += theHeroOn(Combat.Square(6, 4))
        val actual = fight.fighters

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board keeps its walls as they were whatever becomes of the set given`() {
        // Given
        val walls = mutableSetOf(Combat.Square(0, 0))
        val board = Combat.Board(16, 11, null, walls, emptyList(), emptySet())
        val expected = setOf(Combat.Square(0, 0))

        // When
        walls += Combat.Square(1, 0)
        val actual = board.walls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board cannot have revealed a square it does not have`() {
        // Given
        val fog = Combat.Board.Fog(revealed = setOf(Combat.Square(0, 11)), seen = setOf(Combat.Square(0, 0)))
        val expected = "Squares off a board of 16 by 11: [Square(x=0, y=11)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), fog = fog) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board cannot hide a square it does not have`() {
        // Given
        val fog = Combat.Board.Fog(revealed = setOf(Combat.Square(0, 0)), seen = setOf(Combat.Square(16, 0)))
        val expected = "Squares off a board of 16 by 11: [Square(x=16, y=0)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), fog = fog) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter cannot stand past the boards last column`() {
        // Given
        val expected = "Fighters stand off the board: [Square(x=16, y=4)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat("Initiative, round 1", listOf(theHeroOn(Combat.Square(16, 4))), theRoad) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter cannot stand on a square in a fight with no board`() {
        // Given
        val expected = "Fighters stand off the board: [Square(x=0, y=0)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat("Initiative, round 1", listOf(theHeroOn(Combat.Square(0, 0))), null) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter off the board stands on no square`() {
        // Given
        val expected = listOf(theHeroOn(null))

        // When
        val actual = Combat("Initiative, round 1", listOf(theHeroOn(null)), null).fighters

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a risky square cannot lie past the boards last row`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=3, y=11)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Board(16, 11, null, emptySet(), emptyList(), setOf(Combat.Square(3, 11)))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall cannot lie past the boards last column`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=16, y=0)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Board(16, 11, null, setOf(Combat.Square(16, 0)), emptyList(), emptySet())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `difficult ground cannot lie past the boards last row`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=0, y=11)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Board(16, 11, null, emptySet(), listOf(Combat.Board.Ground(Combat.Square(0, 11), Combat.Board.Ground.Kind.Difficult)), emptySet())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board has at least one row`() {
        // Given
        val expected = "A board is at least one square, not 16 by 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 0, null, emptySet(), emptyList(), emptySet()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a board has at least one column`() {
        // Given
        val expected = "A board is at least one square, not 0 by 11"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(0, 11, null, emptySet(), emptyList(), emptySet()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square is counted from nought`() {
        // Given
        val expected = "A square is counted from 0, not (-1, 0)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Square(-1, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a battle maps crop is at least a pixel wide`() {
        // Given
        val expected = "Not a part of a picture: 0 by 1100 at (0, 0)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board.BattleMap.Crop(0, 0, 0, 1100) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square that answers cannot be walked to over a square past the boards last row`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=5, y=11)]"
        val throughTheEdge = Combat.Board.Spot(Combat.Square(5, 10), listOf(Option.Id("move"), Option.Id("5,10")), "30 ft", "30 ft", listOf(Combat.Square(5, 11), Combat.Square(5, 10)))

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), listOf(throughTheEdge)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square that answers cannot lie past the boards last column`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=16, y=4)]"
        val pastTheEdge = Combat.Board.Spot(Combat.Square(16, 4), listOf(Option.Id("move"), Option.Id("16,4")), "30 ft", "30 ft", emptyList())

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), listOf(pastTheEdge)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square that answers nothing is refused`() {
        // Given
        val expected = "A square answers something, not nothing at Square(x=4, y=0)"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board.Spot(Combat.Square(4, 0), emptyList(), "20 ft", "20 ft", emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk cannot spend more than the turns whole movement`() {
        // Given
        val expected = "A walk spends a share of the turn's movement from 0 to 1, not 1.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Board.Spot(Combat.Square(4, 0), listOf(Option.Id("move"), Option.Id("4,0")), "45 ft", "45 ft", emptyList(), spends = 1.5f)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter whose melee reaches no square has no reach rather than none`() {
        // Given
        val expected = "A reach is at least a square, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Fighter(ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Unhurt"), Combat.Square(10, 7), null, reach = 0)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square that answers keeps its route as it was whatever becomes of the list given`() {
        // Given
        val route = mutableListOf(Combat.Square(4, 3))
        val spot = Combat.Board.Spot(Combat.Square(4, 3), listOf(Option.Id("move"), Option.Id("4,3")), "5 ft", "5 ft", route)
        val expected = listOf(Combat.Square(4, 3))

        // When
        route += Combat.Square(4, 2)
        val actual = spot.route

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area aimed at a square cannot land past the boards last column`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=16, y=7)]"
        val atTheEdge = Combat.Board.Spot(
            Combat.Square(15, 7), listOf(Option.Id("15,7")), "P8: catches nobody", null, emptyList(), area = setOf(Combat.Square(15, 7), Combat.Square(16, 7)),
        )

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), listOf(atTheEdge)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with a picture cannot be drawn as a plain figure`() {
        // Given
        val expected = "A fighter drawn as a plain figure has no picture, not a/chief.webp"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Fighter(ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Unhurt"), Combat.Square(10, 7), Likeness(PicturePath.of("a/chief.webp")), silhouette = true)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter cannot be chosen fewer than no times`() {
        // Given
        val expected = "A fighter is chosen no times or more, not -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Fighter(ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Unhurt"), Combat.Square(10, 7), null, chosen = -1)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter cannot have more of its hit points left than all of them`() {
        // Given
        val expected = "What is left of a fighter's hit points is a share from 0 to 1, not 1.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Fighter(ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Unhurt"), Combat.Square(10, 7), null, health = 1.5f)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter cannot have less than none of its hit points left`() {
        // Given
        val expected = "What is left of a fighter's hit points is a share from 0 to 1, not -0.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat.Fighter(ActorId("rearguard:chief-1"), "Goblin Chief", Combat.Side.Enemy, acting = false, listOf("Down"), Combat.Square(10, 7), null, health = -0.5f)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area aimed at a square keeps the squares it lands on as they were whatever becomes of the set given`() {
        // Given
        val area = mutableSetOf(Combat.Square(10, 7))
        val spot = Combat.Board.Spot(Combat.Square(10, 7), listOf(Option.Id("10,7")), "K8: catches Goblin Chief", null, emptyList(), area)
        val expected = setOf(Combat.Square(10, 7))

        // When
        area += Combat.Square(9, 7)
        val actual = spot.area

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn cannot have more movement left than all of it`() {
        // Given
        val expected = "The movement left is a share from 0 to 1, not 1.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Turn.Movement(1.5f, "45 of 30 ft left") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn cannot have less than none of its movement left`() {
        // Given
        val expected = "The movement left is a share from 0 to 1, not -0.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Turn.Movement(-0.5f, "-15 of 30 ft left") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn keeps its marks as they were whatever becomes of the list given`() {
        // Given
        val marks = mutableListOf(Combat.Turn.Mark("Action", spent = false))
        val turn = Combat.Turn(marks, null)
        val expected = listOf(Combat.Turn.Mark("Action", spent = false))

        // When
        marks += Combat.Turn.Mark("Reaction", spent = true)
        val actual = turn.marks

        // Then
        assertEquals(expected, actual)
    }

    private val theSafeWay = listOf(Option.Id("move"), Option.Id("7,4"))
    private val theShorterWay = listOf(Option.Id("move"), Option.Id("7,4,shorter"))

    private fun aShorterWay(
        answers: List<Option.Id> = theShorterWay,
        route: List<Combat.Square> = listOf(Combat.Square(4, 4), Combat.Square(5, 3), Combat.Square(6, 3), Combat.Square(7, 4)),
        spends: Float? = 0.67f,
        provokes: Int = 1,
    ) = Combat.Board.Spot.Way(answers, "20 ft, the shorter way, gives an Opportunity Attack", "20 ft", route, spends, provokes)

    private fun theSpotAt74(shorter: Combat.Board.Spot.Way?) =
        Combat.Board.Spot(Combat.Square(7, 4), theSafeWay, "25 ft, the safer way", "25 ft", listOf(Combat.Square(7, 4)), shorter = shorter)

    @Test
    fun `a square whose shorter way runs past the boards last row is off the board`() {
        // Given
        val expected = "Squares off a board of 16 by 11: [Square(x=7, y=11)]"
        val spot = theSpotAt74(aShorterWay(route = listOf(Combat.Square(7, 11), Combat.Square(7, 4))))

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Combat.Board(16, 11, null, emptySet(), emptyList(), emptySet(), listOf(spot)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square keeps its shorter way, with its route as it was whatever becomes of the list given`() {
        // Given
        val route = mutableListOf(Combat.Square(6, 4), Combat.Square(7, 4))
        val spot = theSpotAt74(aShorterWay(route = route))
        val expected = listOf(Combat.Square(6, 4), Combat.Square(7, 4))

        // When
        route.clear()
        val actual = spot.shorter?.route

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way that answers as the square itself is refused`() {
        // Given
        val expected = "A shorter way to Square(x=7, y=4) answers other than the square's own"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { theSpotAt74(aShorterWay(answers = theSafeWay)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way that ends on another square is refused`() {
        // Given
        val expected = "A shorter way to Square(x=7, y=4) ends on it, not [Square(x=6, y=4)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { theSpotAt74(aShorterWay(route = listOf(Combat.Square(6, 4)))) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way that answers nothing is refused`() {
        // Given
        val expected = "A way answers something, not nothing"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aShorterWay(answers = emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way that walks no square is refused`() {
        // Given
        val expected = "A way walks at least one square"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aShorterWay(route = emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way that gives no Opportunity Attack is refused`() {
        // Given
        val expected = "A shorter way gives at least one Opportunity Attack, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aShorterWay(provokes = 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shorter way cannot spend more than the turns whole movement`() {
        // Given
        val expected = "A way spends a share of the turn's movement from 0 to 1, not 1.5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aShorterWay(spends = 1.5f) }.message

        // Then
        assertEquals(expected, actual)
    }
}
