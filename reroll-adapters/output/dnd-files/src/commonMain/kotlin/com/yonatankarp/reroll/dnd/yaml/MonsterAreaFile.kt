package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * The area a stat block's save action fills, as the rules play it: a cone or a line from the monster (`range: self`),
 * as long as its `radius`, a line as wide as its `width` or else 5 feet, an emanation from it that many feet out
 * (`range: self` too), or a sphere of that radius or a cube that many feet across round a point within `range` feet;
 * every creature in it is caught (`side: enemy`, as a breath weapon prints it). Any other shape, a cube or a sphere
 * from the monster, a cone, a line or an emanation away from it, a size the grid cannot lay out in whole squares, a
 * choice of the creatures in it, and every other way of picking them are told. A targeting with a key no area reader
 * knows of is told whole, its keys left unchecked.
 */
internal val SAVE_AREA: Reads<ReadArea> = { value, at, found ->
    val unknown = (value as? Yaml.Mapping)?.entries.orEmpty().map { it.first }.filter { it !in AREA_KEYS }
    if (unknown.isEmpty()) READ_AREA(value, at, found) else LEFT_WHOLE(value, at, found)
}

/**
 * A save action's area as read, and the [feet] it reaches a foe it is aimed at: a cone's or line's length, an
 * emanation's radius, else its range.
 */
internal class ReadArea(val feet: Int, val area: Monster.SaveAction.Area)

/**
 * [this] area as the action called [named] prints it. Unsettling Visage catches only the creatures that
 * can see its user, which the data leaves out, so it is known by its name; this is the one place it is named.
 */
internal fun Monster.SaveAction.Area.printedAs(named: String): Monster.SaveAction.Area =
    if (this is Monster.SaveAction.Area.Emanation && named == UNSETTLING_VISAGE) copy(seeing = true) else this

private const val UNSETTLING_VISAGE = "Unsettling Visage"

private val READ_AREA: Reads<ReadArea> = Keys.map {
    val filled = required("area", FILLED)
    val fromItself = filled?.let { it.shape in FROM_ITSELF }
    val range = when (fromItself) {
        // A cone, a line or an emanation spreads from the monster itself; from a point away from it, it is told.
        true -> if (writtenText("range") != null) required("range", Values.oneOf(mapOf("self" to 0), setOf("touch"))) else null.also { notPlayed("range") }
        false -> required("range", SPELL_RANGE)
        null -> null
    }
    required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally", "any")))
    notPlayed("creatures", *KnownKeys.creatures)
    notPlayedWhenTrue("choice", "seen", *KnownKeys.creaturesWhenTrue)
    // An area told already says enough: its range is left unread.
    if (filled == null) leaveTheRest()
    val area = filled?.let {
        when (it.shape) {
            Shaped.Cone -> Monster.SaveAction.Area.Cone(it.size)
            Shaped.Line -> Monster.SaveAction.Area.Line(it.size, it.width ?: TOUCH)
            Shaped.Emanation -> Monster.SaveAction.Area.Emanation(it.size)
            Shaped.Sphere -> Monster.SaveAction.Area.Sphere(it.size)
            Shaped.Cube -> Monster.SaveAction.Area.Cube(it.size)
        }
    }
    val feet = if (fromItself == true) filled.size else range
    if (area != null && feet != null && allPlayed) ReadArea(feet, area) else null
}

// A targeting with a key no area reader knows of, told whole as an area, as every area was before one played.
private val LEFT_WHOLE: Reads<ReadArea> = Keys.map {
    leaveTheRest()
    tellWhole("area")
}

// The shapes a save action's area plays in.
private enum class Shaped { Cone, Line, Emanation, Sphere, Cube }

// Those of them that spread from the monster itself.
private val FROM_ITSELF = setOf(Shaped.Cone, Shaped.Line, Shaped.Emanation)

// An area's shape and size as written: its radius, length or side, and a line's width where written.
private class Filled(val shape: Shaped, val size: Int, val width: Int?)

private val FILLED: Reads<Filled> = Keys.map {
    val shape = required(
        "shape",
        Values.oneOf(
            mapOf("cone" to Shaped.Cone, "line" to Shaped.Line, "emanation" to Shaped.Emanation, "sphere" to Shaped.Sphere, "cube" to Shaped.Cube),
            setOf("wall", "ring"),
        ),
    )
    val size = required("radius", WHOLE_SQUARES)
    val width = if (shape == Shaped.Line) optional("width", WHOLE_SQUARES) else null.also { notPlayed("width") }
    if (shape != null && size != null && allPlayed) Filled(shape, size, width) else null
}

// A size on the grid: whole squares of 5 feet, at least one; any other number is told.
internal val WHOLE_SQUARES: Reads<Int> = { value, at, found ->
    NUMBER(value, at, found)?.let { number ->
        number.takeIf { it % TOUCH == 0.0 && it >= TOUCH && it <= Int.MAX_VALUE }?.toInt()
            ?: null.also { found.notPlayed += NotPlayedYet(at, at.substringAfterLast('.')) }
    }
}

// Every key an area reader reads.
private val AREA_KEYS = setOf("area", "range", "side", "creatures", "choice", "seen") + KnownKeys.creatures + KnownKeys.creaturesWhenTrue
