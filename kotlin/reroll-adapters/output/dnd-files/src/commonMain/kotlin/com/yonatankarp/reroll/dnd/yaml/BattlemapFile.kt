package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The map a fight is fought on: the part of its `image` it shows, cropped (`crop`) from a picture `imageWidth` by
 * `imageHeight` pixels; `columns` by `rows` squares; one row of codes for each row of squares (`walls`); and the squares
 * the party and the monsters start on. Its own `light` everywhere its codes do not darken, dim or dark, is not played
 * yet and keeps the fight from playing, since a lit map changes what is seen; bright, as it is without one, writes
 * nothing. Once its keys read well, the map as a whole is checked: first what is wrong with a key's value, then
 * a crop past the picture's edge, then how the rows, the squares and the starts fit together.
 */
// The light a map may be lit by everywhere its codes do not darken.
private const val BRIGHT = "bright"
private val LIGHTS = listOf(BRIGHT, "dim", "dark").associateWith { it }

internal val battlemap: Reads<Battlemap> = Keys.map {
    val image = required("image", Values.words)
    val width = required("imageWidth", Values.whole(least = 1))
    val height = required("imageHeight", Values.whole(least = 1))
    val crop = required("crop", cropped)
    val columns = required("columns", Values.whole())
    val rows = required("rows", Values.whole())
    val codes = required("walls", Values.list(Values.text))
    optional("light", Values.oneOf(LIGHTS))?.takeIf { it != BRIGHT }?.let { refuseAt("light", it) }
    val party = required("party", Values.list(square))
    val monsters = required("monsters", Values.list(square))
    if (image != null && width != null && height != null && crop != null && columns != null && rows != null &&
        codes != null && party != null && monsters != null
    ) {
        val picture = if (columns >= 1 && rows >= 1) Picture.of(image, crop, columns, rows) else null
        val pastTheEdge = crop.x.toLong() + crop.width > width || crop.y.toLong() + crop.height > height
        when (val result = Battlemap.of(columns, rows, codes, party, monsters, picture)) {
            is Battlemap.Result.Built -> result.battlemap.takeUnless { pastTheEdge }
                .also { if (pastTheEdge) refuseWhole(Problem.InvalidInput) }
            is Battlemap.Result.Refused -> {
                val (ofKeys, ofTheWhole) = result.findings.partition(::isOfAKey)
                ofKeys.forEach { refuse(it) }
                if (pastTheEdge) refuseWhole(Problem.InvalidInput)
                ofTheWhole.forEach { refuse(it) }
                null
            }
        }
    } else {
        null
    }
}

// The part of the picture a map shows, in its pixels.
private val cropped: Reads<Picture.Crop> = Keys.map {
    val x = required("x", Values.whole(least = 0))
    val y = required("y", Values.whole(least = 0))
    val width = required("width", Values.whole(least = 1))
    val height = required("height", Values.whole(least = 1))
    if (x != null && y != null && width != null && height != null) Picture.Crop(x, y, width, height) else null
}

// A square as its column and row, each counted from 0.
private val square: Reads<Square> = { value, at, found ->
    Values.list(Values.whole(least = 0))(value, at, found)?.let { xy ->
        when {
            xy.size < 2 -> null.also { found.flaws += Flaw(at, Problem.TooFew(2)) }
            xy.size > 2 -> null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
            else -> Square(xy[0], xy[1])
        }
    }
}

// Whether a finding is about one key's value, as a key the map reads finds it, rather than about how keys fit together.
private fun isOfAKey(finding: Battlemap.Finding): Boolean = when (finding) {
    is Battlemap.Finding.ColumnsOutOfRange, is Battlemap.Finding.RowsOutOfRange, is Battlemap.Finding.UnknownCode,
    is Battlemap.Finding.NoStarts,
    -> true
    is Battlemap.Finding.WrongRowCount, is Battlemap.Finding.WrongRowLength, is Battlemap.Finding.StartNotOpen,
    Battlemap.Finding.MonstersOutOfReach,
    -> false
}

private fun Keys.refuse(finding: Battlemap.Finding) {
    when (finding) {
        is Battlemap.Finding.ColumnsOutOfRange -> refuse("columns", sizeProblem(finding.columns))
        is Battlemap.Finding.RowsOutOfRange -> refuse("rows", sizeProblem(finding.rows))
        is Battlemap.Finding.UnknownCode -> refuse("walls.${finding.row}", Problem.InvalidInput)
        is Battlemap.Finding.NoStarts -> refuse(sideKey(finding.side), Problem.TooFew(1))
        is Battlemap.Finding.WrongRowCount, is Battlemap.Finding.WrongRowLength, is Battlemap.Finding.StartNotOpen,
        Battlemap.Finding.MonstersOutOfReach,
        -> refuseWhole(Problem.InvalidInput)
    }
}

private fun sideKey(side: Battlemap.Side): String = when (side) {
    Battlemap.Side.Party -> "party"
    Battlemap.Side.Monsters -> "monsters"
}

// A map is 2 to 60 squares each way.
private fun sizeProblem(squares: Int): Problem = if (squares < LEAST) Problem.TooSmall(LEAST) else Problem.TooBig(MOST)

private const val LEAST = 2
private const val MOST = 60
