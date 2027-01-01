package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.LightSource
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The map a fight is fought on: the part of its `image` it shows, cropped (`crop`) from a picture `imageWidth` by
 * `imageHeight` pixels; `columns` by `rows` squares; one row of codes for each row of squares (`walls`); and the squares
 * the party and the monsters start on, and the `objects` on it that can be broken. Its own `light`, bright as it is
 * without one, dim or dark, lights every square its codes do not ([MapRows]), and the `lights` fixed on it, each `at` a
 * square with the feet of `bright` and of `dim` light it sheds, light it further as the fight starts. Once its keys read
 * well, the map as a whole is checked: first what is wrong with a key's value, then a crop past the picture's edge, then
 * how the rows, the squares and the starts fit together.
 */
// The light a map may be lit by everywhere its codes do not light otherwise.
private val LIGHTS = mapOf("bright" to Light.Bright, "dim" to Light.Dim, "dark" to Light.Dark)

internal val battlemap: Reads<Battlemap> = Keys.map {
    val image = required("image", Values.words)
    val width = required("imageWidth", Values.whole(least = 1))
    val height = required("imageHeight", Values.whole(least = 1))
    val crop = required("crop", cropped)
    val columns = required("columns", Values.whole())
    val rows = required("rows", Values.whole())
    val codes = required("walls", Values.list(Values.text))
    val light = optional("light", Values.oneOf(LIGHTS)) ?: Light.Bright
    val party = required("party", Values.list(square))
    val monsters = required("monsters", Values.list(square))
    val lights = optional("lights", Values.list(lightSource))
    val objects = optional("objects", Values.list(mapObject)).orEmpty()
    if (image != null && width != null && height != null && crop != null && columns != null && rows != null &&
        codes != null && party != null && monsters != null && (lights != null || !has("lights"))
    ) {
        val picture = if (columns >= 1 && rows >= 1) Picture.of(image, crop, columns, rows) else null
        val pastTheEdge = crop.x.toLong() + crop.width > width || crop.y.toLong() + crop.height > height
        val marked = MapRows.of(codes, columns, rows, light)
        val (battlemap, found) = when (val result = Battlemap.of(columns, rows, marked.marks, party, monsters, picture, objects, lights.orEmpty())) {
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
        battlemap.takeIf { marked.findings.isEmpty() && !pastTheEdge }
    } else {
        null
    }
}

// A light fixed on a map, on its square, with the feet of Bright Light it sheds and of Dim Light past them.
private val lightSource: Reads<LightSource> = Keys.map {
    val at = required("at", square)
    val bright = required("bright", Values.whole(least = 0))
    val dim = required("dim", Values.whole(least = 0))
    if (at != null && bright != null && dim != null) LightSource(at, bright, dim) else null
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
 * An object on the map that can be broken: its `id`, the `name` the player knows it by, as a sentence names it after a
 * verb (words; its id spaced unless written), the squares it stands `at`, its Armor Class (`ac`) and Hit Points (`hp`), the damage types it is
 * `immune` to, `resists` and is `vulnerable` to, its damage `threshold`, whether it `fills` its squares, what it
 * `bursts` in when destroyed, and, for a door, which must fill its squares, how it starts the fight (`door`: open,
 * closed or locked) and the DC a Strength (Athletics) check forces it at (`forceDc`).
 */
private val mapObject: Reads<MapObject> = Keys.map {
    val id = required("id", Values.words)
    val name = optional("name", Values.words)
    val at = required("at", Values.list(square, atLeastOne = true))
    val ac = required("ac", Values.whole(least = 1))
    val hp = required("hp", Values.whole(least = 1))
    val immune = optional("immune", damageTypes).orEmpty()
    val resists = optional("resists", damageTypes).orEmpty()
    val vulnerable = optional("vulnerable", damageTypes).orEmpty()
    val threshold = optional("threshold", Values.whole(least = 1))
    val fills = optional("fills", Values.trueOrFalse) ?: false
    val burst = optional("bursts", bursting)
    val door = optional("door", Values.oneOf(DOORS))
    val forceDc = optional("forceDc", difficulty)
    val doorWell = door != null || !has("door")
    if (door != null && !fills) refuse("fills", Problem.NotOneOf(listOf("true")))
    if (forceDc != null && door == null) refuse("forceDc", Problem.InvalidInput)
    val named = name != null || !has("name")
    val burstWell = burst != null || !has("bursts")
    val doorFits = (door == null || fills) && (forceDc == null || door != null) && doorWell
    if (id != null && at != null && ac != null && hp != null && named && burstWell && doorFits) {
        MapObject(MapObject.Id(id), at.toSet(), ac, hp, immune, resists, vulnerable, threshold, fills, burst, name, door, forceDc)
    } else {
        null
    }
}

/**
 * What an object goes off in as it is destroyed: the `radius` in feet it reaches from the object's squares, the
 * ability each creature caught `save`s with, against `dc`, the `damage` dice and their `type` taken on a failure, and
 * whether a success takes `half` of it (none unless written).
 */
private val bursting: Reads<MapObject.Burst> = Keys.map {
    val radius = required("radius", Values.whole(least = 1))
    val save = required("save", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    val damage = required("damage", DICE)
    val type = required("type", Values.oneOf(Words.damageTypes))
    val half = optional("half", Values.trueOrFalse) ?: false
    if (radius != null && save != null && dc != null && damage != null && type != null) {
        MapObject.Burst(radius, save, dc, damage, type, half)
    } else {
        null
    }
}

private val DOORS = mapOf("open" to MapObject.Door.Open, "closed" to MapObject.Door.Closed, "locked" to MapObject.Door.Locked)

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
    is Battlemap.Finding.ColumnsOutOfRange, is Battlemap.Finding.RowsOutOfRange, is Battlemap.Finding.NoStarts,
    is Battlemap.Finding.LightOffTheMap,
    -> true
    is Battlemap.Finding.StartNotOpen, Battlemap.Finding.MonstersOutOfReach, is Battlemap.Finding.ObjectIdTwice,
    is Battlemap.Finding.ObjectNotOpen, is Battlemap.Finding.ObjectTooBig, is Battlemap.Finding.ObjectsOverlap,
    is Battlemap.Finding.ObjectOnStart,
    -> false
}

// Whether a finding is about the map's size, which is told before its rows' codes.
private fun isOfTheSize(finding: Battlemap.Finding): Boolean = when (finding) {
    is Battlemap.Finding.ColumnsOutOfRange, is Battlemap.Finding.RowsOutOfRange -> true
    is Battlemap.Finding.NoStarts, is Battlemap.Finding.StartNotOpen, Battlemap.Finding.MonstersOutOfReach,
    is Battlemap.Finding.LightOffTheMap,
    is Battlemap.Finding.ObjectIdTwice, is Battlemap.Finding.ObjectNotOpen, is Battlemap.Finding.ObjectTooBig,
    is Battlemap.Finding.ObjectsOverlap, is Battlemap.Finding.ObjectOnStart,
    -> false
}

private fun Keys.refuse(finding: Battlemap.Finding) {
    when (finding) {
        is Battlemap.Finding.ColumnsOutOfRange -> refuse("columns", sizeProblem(finding.columns))
        is Battlemap.Finding.RowsOutOfRange -> refuse("rows", sizeProblem(finding.rows))
        is Battlemap.Finding.NoStarts -> refuse(sideKey(finding.side), Problem.TooFew(1))
        is Battlemap.Finding.LightOffTheMap -> refuse("lights.${finding.light}", Problem.InvalidInput)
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
