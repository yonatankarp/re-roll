package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The map a fight is fought on: the part of its `image` it shows, cropped (`crop`) from a picture `imageWidth` by
 * `imageHeight` pixels; `columns` by `rows` squares; one row of codes for each row of squares (`walls`); and the squares
 * the party and the monsters start on, and the `objects` on it that can be broken. Its own `light` everywhere its codes
 * do not darken, dim or dark, is not played yet and keeps the fight from playing, since a lit map changes what is seen;
 * bright, as it is without one, writes nothing. Once its keys read well, the map as a whole is checked: first what is wrong with a key's value, then
 * a crop past the picture's edge, then how the rows, the squares and the starts fit together.
 */
// The light a map may be lit by everywhere its codes do not darken.
private const val BRIGHT = "bright"
private val LIGHTS = listOf(BRIGHT, "dim", "dark").associateWith { it }

internal val battlemap: Reads<MapRead> = Keys.map {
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
    val written = optional("objects", Values.list(mapObject)).orEmpty()
    val objects = written.filterIsInstance<ObjectRead.Kept>().map { it.thing }
    if (image != null && width != null && height != null && crop != null && columns != null && rows != null &&
        codes != null && party != null && monsters != null
    ) {
        val picture = if (columns >= 1 && rows >= 1) Picture.of(image, crop, columns, rows) else null
        val pastTheEdge = crop.x.toLong() + crop.width > width || crop.y.toLong() + crop.height > height
        val marked = MapRows.of(codes, columns, rows)
        val (battlemap, found) = when (val result = Battlemap.of(columns, rows, marked.marks, party, monsters, picture, objects)) {
            is Battlemap.Result.Built -> result.battlemap to emptyList()
            is Battlemap.Result.Refused -> null to result.findings
        }
        val (ofKeys, ofTheWhole) = found.partition(::isOfAKey)
        val (sizes, starts) = ofKeys.partition(::isOfTheSize)
        sizes.forEach { refuse(it) }
        marked.findings.filterIsInstance<MapRows.Finding.UnknownCode>().forEach { refuse("walls.${it.row}", Problem.InvalidInput) }
        starts.forEach { refuse(it) }
        if (pastTheEdge) refuseWhole(Problem.InvalidInput)
        marked.findings.filterNot { it is MapRows.Finding.UnknownCode }.forEach { refuseWhole(Problem.InvalidInput) }
        ofTheWhole.forEach { refuse(it) }
        battlemap.takeIf { marked.findings.isEmpty() && !pastTheEdge }?.let { map ->
            MapRead(map, written.filterIsInstance<ObjectRead.LeftOut>().map { it.id }.toSet())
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

/**
 * A map as read: the [battlemap], and the objects written on it that are [leftOut] of the fight, as they would play
 * otherwise than written.
 */
internal class MapRead(val battlemap: Battlemap, leftOut: Set<MapObject.Id>) {
    val leftOut: Set<MapObject.Id> = leftOut.toSet()
}

// An object as read: on the map, or told and left off it.
private sealed interface ObjectRead {
    class Kept(val thing: MapObject) : ObjectRead

    class LeftOut(val id: MapObject.Id) : ObjectRead
}

/**
 * An object on the map that can be broken: its `id`, the `name` the player would know it by (words, told, as the object
 * is called by its id), the squares it stands `at`, its Armor Class (`ac`) and Hit Points (`hp`), the damage types it is
 * `immune` to, `resists` and is `vulnerable` to, its damage `threshold`, and whether it `fills` its squares. One that
 * `bursts` when destroyed is told, and left off the map, until bursts play.
 */
private val mapObject: Reads<ObjectRead> = Keys.map {
    val id = required("id", Values.words)
    val name = optional("name", Values.words)
    // shortcut: a written name is told and the object called by its id, as the view cannot reach an encounter's content.
    if (name != null) tellAt("name", "name")
    val at = required("at", Values.list(square, atLeastOne = true))
    val ac = required("ac", Values.whole(least = 1))
    val hp = required("hp", Values.whole(least = 1))
    val immune = optional("immune", damageTypes).orEmpty()
    val resists = optional("resists", damageTypes).orEmpty()
    val vulnerable = optional("vulnerable", damageTypes).orEmpty()
    val threshold = optional("threshold", Values.whole(least = 1))
    val fills = optional("fills", Values.trueOrFalse) ?: false
    val bursts = has("bursts")
    notPlayed("bursts")
    val named = name != null || !has("name")
    when {
        id == null || at == null || ac == null || hp == null || !named -> null
        bursts -> ObjectRead.LeftOut(MapObject.Id(id))
        else -> ObjectRead.Kept(MapObject(MapObject.Id(id), at.toSet(), ac, hp, immune, resists, vulnerable, threshold, fills))
    }
}

private val damageTypes: Reads<Set<DamageType>> = { value, at, found ->
    Values.list(Values.oneOf(Words.damageTypes))(value, at, found)?.toSet()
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
    is Battlemap.Finding.ColumnsOutOfRange, is Battlemap.Finding.RowsOutOfRange, is Battlemap.Finding.NoStarts -> true
    is Battlemap.Finding.StartNotOpen, Battlemap.Finding.MonstersOutOfReach, is Battlemap.Finding.ObjectIdTwice,
    is Battlemap.Finding.ObjectNotOpen, is Battlemap.Finding.ObjectTooBig, is Battlemap.Finding.ObjectsOverlap,
    is Battlemap.Finding.ObjectOnStart,
    -> false
}

// Whether a finding is about the map's size, which is told before its rows' codes.
private fun isOfTheSize(finding: Battlemap.Finding): Boolean = when (finding) {
    is Battlemap.Finding.ColumnsOutOfRange, is Battlemap.Finding.RowsOutOfRange -> true
    is Battlemap.Finding.NoStarts, is Battlemap.Finding.StartNotOpen, Battlemap.Finding.MonstersOutOfReach,
    is Battlemap.Finding.ObjectIdTwice, is Battlemap.Finding.ObjectNotOpen, is Battlemap.Finding.ObjectTooBig,
    is Battlemap.Finding.ObjectsOverlap, is Battlemap.Finding.ObjectOnStart,
    -> false
}

private fun Keys.refuse(finding: Battlemap.Finding) {
    when (finding) {
        is Battlemap.Finding.ColumnsOutOfRange -> refuse("columns", sizeProblem(finding.columns))
        is Battlemap.Finding.RowsOutOfRange -> refuse("rows", sizeProblem(finding.rows))
        is Battlemap.Finding.NoStarts -> refuse(sideKey(finding.side), Problem.TooFew(1))
        is Battlemap.Finding.StartNotOpen, Battlemap.Finding.MonstersOutOfReach, is Battlemap.Finding.ObjectIdTwice,
        is Battlemap.Finding.ObjectNotOpen, is Battlemap.Finding.ObjectTooBig, is Battlemap.Finding.ObjectsOverlap,
        is Battlemap.Finding.ObjectOnStart,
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
