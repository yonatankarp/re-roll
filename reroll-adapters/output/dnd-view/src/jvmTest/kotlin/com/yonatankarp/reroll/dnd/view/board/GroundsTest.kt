package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Combat.Board.Ground.Kind
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.ROADSIDE_IN_ROWS
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.WordsOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The board a fight is fought on, from the run alone: a cellar and a room drawn by hand, each cropped from a picture,
// a corridor, and the roadside fought with no map.

/** A cellar of 5 by 3: walls #, rubble ~, crates h, a pillar t, Dim Light d and Darkness x. */
private val THE_CELLAR = listOf(
    "#h.~d",
    "x~t.#",
    "..h#d",
)

private fun boardOf(rows: List<String>) =
    theFightAt(aFightOn(groundOf(rows), HOLLIS to Square(1, 2), picture = THE_ROOM_CROPPED))?.board

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Combat.Square(x, y) }

class GroundsTest {
    @Test
    fun `the board is as many squares across and down as the map`() {
        // Given
        val expected = Pair(5, 3)

        // When
        val actual = boardOf(THE_CELLAR)?.let { Pair(it.columns, it.rows) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the walls are the map's`() {
        // Given
        val expected = squares(0 to 0, 4 to 1, 3 to 2).toSet()

        // When
        val actual = boardOf(THE_CELLAR)?.walls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ground that is not open is shown kind by kind, each in reading order`() {
        // Given
        val expected = listOf(
            Combat.Board.Ground(Combat.Square(3, 0), Kind.Difficult),
            Combat.Board.Ground(Combat.Square(1, 1), Kind.Difficult),
            Combat.Board.Ground(Combat.Square(1, 0), Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(2, 2), Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(2, 1), Kind.ThreeQuartersCover),
            Combat.Board.Ground(Combat.Square(4, 0), Kind.Dim),
            Combat.Board.Ground(Combat.Square(4, 2), Kind.Dim),
            Combat.Board.Ground(Combat.Square(0, 1), Kind.Dark),
        )

        // When
        val actual = boardOf(THE_CELLAR)?.ground

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shallow water shows as water and deep water as deep water, after cover and before light`() {
        // Given: a pool of shallow w and deep W squares by the shore, with a crate h and Dim Light d
        val pool = listOf(
            "wWh",
            "Wwd",
            "...",
        )
        val expected = listOf(
            Combat.Board.Ground(Combat.Square(2, 0), Kind.HalfCover),
            Combat.Board.Ground(Combat.Square(0, 0), Kind.Water),
            Combat.Board.Ground(Combat.Square(1, 1), Kind.Water),
            Combat.Board.Ground(Combat.Square(1, 0), Kind.DeepWater),
            Combat.Board.Ground(Combat.Square(0, 1), Kind.DeepWater),
            Combat.Board.Ground(Combat.Square(2, 1), Kind.Dim),
        )

        // When
        val actual = boardOf(pool)?.ground

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's light shows the squares it brightens as lit, and the dim and dark beyond as they fall now`() {
        // Given: a dark passage, a goblin on its west end holding a light 5 feet bright and 5 dim, Hollis on its east end
        val light = ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/light"), GOBLIN,
            ActiveEffect.What.Changes(Modifier.Lit(Glow.Shining(5, 5), null, Spell.Level.of(0))), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = aFightOn(groundOf(listOf("xxxxx")), aGoblin(effects = listOf(light)) to Square(0, 0), HOLLIS to Square(4, 0))
        val expected = listOf(
            Combat.Board.Ground(Combat.Square(2, 0), Kind.Dim),
            Combat.Board.Ground(Combat.Square(3, 0), Kind.Dark),
            Combat.Board.Ground(Combat.Square(4, 0), Kind.Dark),
            Combat.Board.Ground(Combat.Square(0, 0), Kind.Lit),
            Combat.Board.Ground(Combat.Square(1, 0), Kind.Lit),
        )

        // When
        val actual = theFightAt(fight)?.board?.ground

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's darkness shows dark on ground in bright light`() {
        // Given: a passage in Bright Light, a goblin on its west end holding a darkness 5 feet round its fourth square
        val darkness = ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/darkness"), GOBLIN,
            ActiveEffect.What.Changes(Modifier.Lit(Glow.Darkness(5), Square(3, 0), Spell.Level.of(2))), ActiveEffect.Lasts.WhileConcentrating,
        )
        val fight = aFightOn(groundOf(listOf(".....")), aGoblin(effects = listOf(darkness)) to Square(0, 0), HOLLIS to Square(1, 0))
        val expected = listOf(
            Combat.Board.Ground(Combat.Square(2, 0), Kind.Dark),
            Combat.Board.Ground(Combat.Square(3, 0), Kind.Dark),
            Combat.Board.Ground(Combat.Square(4, 0), Kind.Dark),
        )

        // When
        val actual = theFightAt(fight)?.board?.ground

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the party has seen of the picture shows on the board where the map is cropped from it`() {
        // Given: the room cropped 2 squares right and 1 down, so the picture's cell 2,1 is the board's 0,0; the cells
        // seen left of the crop and right of it are off the board, and what was seen of the road is another picture's
        val revealed = drawn(
            listOf(
                "ooo.............",
                ".oo.............",
                "....o.........o.",
            ),
            'o',
        )
        val fight = aFightOn(
            groundOf(THE_ROOM), HOLLIS to Square(1, 2), picture = THE_ROOM_CROPPED, revealed = revealed,
            elsewhere = mapOf(THE_ROAD.id to setOf(Square(5, 3))),
        )
        val expected = squares(0 to 0, 2 to 1).toSet()

        // When
        val actual = theFightAt(fight)?.board?.fog?.revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the picture seen, only what the party sees now shows as seen now, not what a wall hides`() {
        // Given
        val corridor = Picture.of("corridor.webp", Picture.Crop(0, 0, 500, 100), 5, 1)
        val everyCell = (0..4).map { Square(it, 0) }.toSet()
        val fight = aFightOn(groundOf(listOf("..#..")), HOLLIS to Square(0, 0), picture = corridor, revealed = everyCell)
        val expected = squares(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0).toSet() to false

        // When
        val actual = theFightAt(fight)?.board?.fog?.let { it.revealed to (Combat.Square(4, 0) in it.seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the fog that the party has seen nothing of yet shows nothing seen before`() {
        // Given
        val expected = emptySet<Combat.Square>()

        // When
        val actual = boardOf(THE_ROOM)?.fog?.revealed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map cropped from a picture is drawn on that picture in the adventure's folder, cropped as its battlemap crops it`() {
        // Given
        val view = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, root = "plugins/adventures/the-cellar"))
        val expected = Combat.Board.BattleMap(PicturePath.of("plugins/adventures/the-cellar/test.webp"), Combat.Board.BattleMap.Crop(200, 100, 1200, 700))

        // When
        val actual = theFightAt(aFightOn(groundOf(THE_ROOM), HOLLIS to Square(1, 2), picture = THE_ROOM_CROPPED), view)?.board?.map

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map whose picture the content does not have is a bare grid`() {
        // Given
        val expected = null

        // When
        val actual = boardOf(THE_ROOM)?.map

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight with no map is a bare grid with no walls, no ground and no fog`() {
        // Given
        val expected = listOf(10, 9, null, emptySet<Combat.Square>(), emptyList<Combat.Board.Ground>(), null)

        // When
        val actual = theFightAt(HOLLIS_CHOSEN.fighting(ROADSIDE_IN_ROWS, "start-0"))?.board
            ?.let { listOf(it.columns, it.rows, it.map, it.walls, it.ground, it.fog) }

        // Then
        assertEquals(expected, actual)
    }
}
