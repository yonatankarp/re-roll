package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** Whom a spell reaches, as the rules play it. */
internal sealed interface Aim {
    /** Its caster alone. */
    data object Itself : Aim

    /**
     * Up to [count] creatures of one [side] within [feet], [kept] together where they must be, of one of the creature
     * [types] where it names any, only ones its caster can see where it is [seen], and for a spell that brings back the
     * dead, only allies that died fewer than [diedWithinRounds] rounds ago.
     */
    data class Creatures(
        val count: Int,
        val side: Spell.Side,
        val feet: Int,
        val kept: Spell.Resolution.Save.Together? = null,
        val types: Set<CreatureType> = emptySet(),
        val seen: Boolean = false,
        val diedWithinRounds: Int? = null,
    ) : Aim

    /**
     * Every creature in a sphere of [radius] feet round a point within [feet], or where [chosen] the foes of its
     * caster's choice in it, only ones it sees where [seen].
     */
    class Area(val radius: Int, val feet: Int, val seen: Boolean = false, val chosen: Boolean = true) : Aim

    /** Every creature in an [area] that starts at its caster, a cube, a cone or a line, offered while a foe stands within [feet]. */
    class FromItself(val area: Spell.Resolution.Save.Area, val feet: Int) : Aim

    /** Every creature but its caster in a cube [side] feet across round a point within [feet]. */
    class CubeAt(val side: Int, val feet: Int) : Aim

    /** Up to [count] foes of its caster's choice inside one cube [side] feet across round a point within [feet]. */
    data class ChosenInCube(val count: Int, val side: Int, val feet: Int) : Aim
}

/** The feet of a touch, and the least a spell reaches. */
internal const val TOUCH = 5

private val SIDES = mapOf("enemy" to Spell.Side.Foes, "ally" to Spell.Side.Allies)

private val SHAPES = setOf("cone", "cube", "line", "emanation", "wall", "ring")

private val SHAPES_FROM_ITSELF = SHAPES - setOf("cone", "cube", "line") + "sphere"

/**
 * A spell's targeting: itself, creatures of a side within a range (foes with `within` kept that near the first, or
 * with `withinEachOther` every two that near each other, with `creatureTypes` only creatures of those types, and with
 * `seen` only those its caster can see), every creature in a sphere round a point in range (with `choice`, the foes
 * of the caster's choice in it), every creature in a cube from the caster or round a point in range, in a cone or a line
 * from the caster, or up to `creatures` foes of the caster's choice in a cube round a point in range. Every other way of
 * picking creatures, any other area, a sphere or an area from the caster of every creature limited to those its caster
 * sees and a cube of the caster's choice with no count are told.
 */
internal val AIM: Reads<Aim> = { value, at, found ->
    val form = when (value) {
        is Yaml.Mapping -> when {
            value["self"] != null -> ITSELF
            value["area"] != null -> AREA
            else -> CREATURES
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> CREATURES
    }
    form(value, at, found)
}

/** The causes of death a raising of the dead is kept from: only old age, which nothing in play dies of. */
internal val NOT_DIED_OF = Values.list(Values.oneOf(mapOf("oldAge" to Unit)), atLeastOne = true)

private val ITSELF: Reads<Aim> = Keys.map {
    val itself = required("self", Values.trueOrFalse)
    if (itself == false) refuse("self", Problem.NotOneOf(listOf("true")))
    Aim.Itself.takeIf { itself == true }
}

private val CREATURES: Reads<Aim> = Keys.map {
    val count = required("creatures", Values.whole(least = 1))
    val feet = required("range", SPELL_RANGE)
    val sideWritten = required("side", Values.oneOf(SIDES, setOf("any")))
    // "Another creature": the caster's own side without the caster.
    val notSelf = optional("notSelf", Values.trueOrFalse) == true
    val side = if (notSelf && sideWritten == Spell.Side.Allies) Spell.Side.OtherAllies else sideWritten
    // Kept near the first only foes the caster picks, as Chain Lightning's bolts; near each other, as Cause Fear's.
    val near = optional("within", Values.whole(least = TOUCH))
    val eachOther = optional("withinEachOther", Values.whole(least = TOUCH))
    // Only creatures its caster can see, as a spell aimed at "a creature you can see".
    val seen = optional("seen", Values.trueOrFalse) == true
    val kept = near?.let(Spell.Resolution.Save.Together::NearTheFirst) ?: eachOther?.let(Spell.Resolution.Save.Together::WithinEachOther)
    // Only creatures of these types, as Hold Person's Humanoid; a type the rules don't know refuses the content.
    val types = optional("creatureTypes", Values.list(Values.oneOf(Words.creatureTypes), atLeastOne = true))
    // The dead: allies that died within some rounds, and only in the fight, so no hours after it; none dies of old age
    // in play, which is all a creature's cause of death may be kept from.
    val dead = optional("dead", Values.trueOrFalse) == true
    val rounds = if (dead) optional("diedWithinRounds", Values.whole(least = 1)) else null
    val hours = if (dead) optional("diedWithin", Values.whole(least = 0)) else null
    optional("notDiedOf", NOT_DIED_OF)
    val revives = rounds?.takeIf { side == Spell.Side.Allies && (hours == null || hours == 0) }
    val read = if (revives != null) arrayOf("diedWithinRounds", "diedWithin") else emptyArray()
    // One way of keeping them together, for foes alone.
    val apart = tells {
        if (near != null && side != Spell.Side.Foes) tellAt("within", "within")
        if (eachOther != null && (side != Spell.Side.Foes || near != null)) tellAt("withinEachOther", "withinEachOther")
    }
    val other = tells {
        notPlayed(*KnownKeys.creatures.without("within", "withinEachOther", "creatureTypes", *read))
        notPlayedWhenTrue(*KnownKeys.creaturesWhenTrue.without("dead"))
        if (dead && revives == null) tellAt("dead", "dead")
    }
    if (count != null && feet != null && side != null && !other && !apart) {
        Aim.Creatures(count, side, feet, kept, types.orEmpty().toSet(), seen, revives)
    } else {
        null
    }
}

private val AREA: Reads<Aim> = Keys.map {
    when {
        writtenText("range") == "self" -> fromItself()
        shapeWritten() == "cube" -> cubeAt()
        else -> sphere()
    }
}

// The shape its area is written with, if any.
private fun Keys.shapeWritten(): String? = when (val area = written("area")) {
    is Yaml.Mapping -> (area["shape"] as? Yaml.Text)?.text
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

// A cube round a point in range, which plays catching every creature in it, the caster's own side too.
private fun Keys.cubeAt(): Aim? {
    val side = required("area", CUBE)
    val feet = required("range", SPELL_RANGE)
    val foes = required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally")))
    val chosen = optional("choice", Values.trueOrFalse) == true
    // A count caps the foes of the caster's choice in it, as Slow's six.
    val count = optional("creatures", Values.whole(least = 1))
    if (count != null && !chosen) tellAt("creatures", "creatures")
    val other = tells {
        notPlayed("creatureTypes", "targetConditions", "afflicted")
        notPlayedWhenTrue("bloodied")
    }
    // The grid lays a cube out in whole squares.
    if (side != null && side % TOUCH != 0) tellAt("area.radius", "radius")
    return when {
        side == null || feet == null || foes == null || other || side % TOUCH != 0 -> null
        count != null -> if (chosen) Aim.ChosenInCube(count, side, feet) else null
        chosen -> tellWhole("area")
        else -> Aim.CubeAt(side, feet)
    }
}

// A sphere round a point in range, which plays catching every creature in it, or with `choice` only the foes of the
// caster's choice (with `seen`, those it sees).
private fun Keys.sphere(): Aim? {
    val radius = required("area", SPHERE)
    val feet = required("range", SPELL_RANGE)
    val foes = required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally")))
    val chosen = optional("choice", Values.trueOrFalse) == true
    // Only the creatures its caster can see are of its choice, as a volley at those "you can see" in it.
    val seen = optional("seen", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("creatures", "creatureTypes", "targetConditions", "afflicted")
        notPlayedWhenTrue("bloodied")
    }
    return when {
        radius == null || feet == null || foes == null || other -> null
        chosen -> Aim.Area(radius, feet, seen)
        // Every creature in it, seen or not, so a limit to those its caster sees is told.
        seen -> tellAt("seen", "seen")
        else -> Aim.Area(radius, feet, chosen = false)
    }
}

// A cube, a cone or a line from the caster, which plays catching every creature in it, the caster's own side too.
private fun Keys.fromItself(): Aim? {
    val aim = required("area", AREA_FROM_ITSELF)
    required("range", Values.oneOf(mapOf("self" to Unit)))
    val foes = required("side", Values.oneOf(mapOf("enemy" to Unit), setOf("ally")))
    val chosen = optional("choice", Values.trueOrFalse) == true
    val seen = optional("seen", Values.trueOrFalse) == true
    val other = tells {
        notPlayed("creatures", "creatureTypes", "targetConditions", "afflicted")
        notPlayedWhenTrue("bloodied")
    }
    return when {
        aim == null || foes == null || other -> null
        chosen -> tellWhole("area")
        // Every creature in it, seen or not, so a limit to those its caster sees is told.
        seen -> tellAt("seen", "seen")
        else -> aim
    }
}

// An area from the caster: a cone or a line in whole squares, its length its `radius`, a line as wide as its `width` or
// else 5 feet; or a cube.
// shortcut: what a spell does to things rather than creatures, Burning Hands setting loose objects alight and Cone of
// Cold leaving those it kills frozen as statues, is neither in the data nor played (weaker, and no number in a fight
// changes), upgrade when the battle map holds objects.
private val AREA_FROM_ITSELF: Reads<Aim.FromItself> = { value, at, found ->
    val form = when (((value as? Yaml.Mapping)?.get("shape") as? Yaml.Text)?.text) {
        "cone" -> CONE
        "line" -> LINE
        else -> CUBE_FROM_ITSELF
    }
    form(value, at, found)
}

private val CONE: Reads<Aim.FromItself> = Keys.map {
    required("shape", Values.oneOf(mapOf("cone" to Unit)))
    val length = required("radius", WHOLE_SQUARES)
    val wide = tells { notPlayed("width") }
    length?.takeIf { !wide }?.let { Aim.FromItself(Spell.Resolution.Save.Cone(it), it) }
}

private val LINE: Reads<Aim.FromItself> = Keys.map {
    required("shape", Values.oneOf(mapOf("line" to Unit)))
    val length = required("radius", WHOLE_SQUARES)
    val width = if (written("width") == null) TOUCH else optional("width", WHOLE_SQUARES)
    if (length != null && width != null) Aim.FromItself(Spell.Resolution.Save.Line(length, width), length) else null
}

private val CUBE_FROM_ITSELF: Reads<Aim.FromItself> = { value, at, found ->
    CUBE(value, at, found)?.let { Aim.FromItself(Spell.Resolution.Save.Cube(it), it) }
}

private val CUBE: Reads<Int> = Keys.map {
    val cube = required("shape", Values.oneOf(mapOf("cube" to Unit), SHAPES_FROM_ITSELF))
    val side = required("radius", NUMBER)
    val wide = tells { notPlayed("width") }
    val feet = side?.let(::feet)
    if (side != null && feet == null) tellAt("radius", "radius")
    feet?.takeIf { cube != null && !wide }
}

private val SPHERE: Reads<Int> = Keys.map {
    val sphere = required("shape", Values.oneOf(mapOf("sphere" to Unit), SHAPES))
    val radius = required("radius", NUMBER)
    val wide = tells { notPlayed("width") }
    val feet = radius?.let(::feet)
    if (radius != null && feet == null) tellAt("radius", "radius")
    feet?.takeIf { sphere != null && !wide }
}

/**
 * A range: a touch, or a number of feet, at least a touch's and whole. A range of the caster itself, as an area
 * spreads from, and a number the rules cannot measure on the grid, are told.
 */
internal val SPELL_RANGE: Reads<Int> = { value, at, found ->
    when (value) {
        is Yaml.Text -> Values.oneOf(mapOf("touch" to TOUCH), setOf("self"))(value, at, found)
        is Yaml.Number -> NUMBER(value, at, found)?.let { number ->
            feet(number) ?: null.also { found.notPlayed += NotPlayedYet(at, "range") }
        }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Number, value?.shape ?: Shape.Absent)) }
    }
}

// A whole number of feet, at least a touch's.
private fun feet(number: Double): Int? = number.takeIf { it % 1.0 == 0.0 && it >= TOUCH && it <= Int.MAX_VALUE }?.toInt()
