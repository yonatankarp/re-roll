package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** The ground a failed save's area roughens for as long as its caster keeps Concentration, [radius] feet round where it is aimed. */
internal class RoughZone(val radius: Int) : Failure

private val ZONES = setOf("darkness", "fog", "thorns", "light", "dim", "sunlight", "wall", "shade", "image", "haze")

/**
 * A failed save's zone as the rules play it: the spell's area ([ROUGH_GROUND]) round where it is aimed, held with
 * Concentration. Any other zone, and every other key of one, are told.
 */
internal fun Keys.roughZone(): RoughZone? {
    val area = required("zone", Values.oneOf(mapOf("area" to Unit), ZONES))
    val radius = required("radius", Values.whole(least = 0))
    val held = required("duration", LASTS)
    val other = tells {
        notPlayed(
            "damage", "perSlot", "choose", "escape", "walls", "dim", "dc", "part", "shape", "width", "wider",
        )
        notPlayedWhenTrue("follows", "bare", "ownerSees", "reveals", "decoy")
    }
    val concentrating = when (held) {
        is Lasts.Concentration -> true
        Lasts.Instant, is Lasts.Minutes, is Lasts.Until, Lasts.Described, null -> false
    }
    if (held != null && !concentrating) tellAt("duration", "duration")
    return radius?.takeIf { area != null && concentrating && !other }?.let(::RoughZone)
}

/**
 * A spell's area that zones leave, as the rules play it: Difficult Terrain on the ground for every creature. Any other
 * kind of ground and everything else an area does are told.
 */
internal val ROUGH_GROUND: Reads<Unit> = Keys.map {
    // An area without ground of its own, as one that acts on those in it, is told whole.
    val ground = if (has("terrain")) required("terrain", Values.oneOf(mapOf("ground" to Unit), setOf("ice"))) else tellWhole("area")
    val other = tells {
        notPlayed(
            "side", "creatureTypes", "exceptTypes", "when", "resolution", "conditions", "drifts", "moves", "moveWith",
            "holding", "foilsSpells", "cost", "places", "uses", "usesPerSlot", "burns", "cover", "deflects", "schedule",
            "usesAtLeast", "targets", "grants", "noSpells", "spellShield", "maxDamage", "layers",
        )
        notPlayedWhenTrue(
            "enters", "bloodied", "downed", "frightened", "magicWard", "shieldGrows", "headwind", "flying", "ground",
            "gathers", "appears", "whenMoved", "carries", "mostHurt", "usesMod", "softFalls", "clearsFog", "noHealing",
            "difficult", "barrier", "awake", "self", "disperses", "grappling",
        )
    }
    ground?.takeIf { !other }
}
