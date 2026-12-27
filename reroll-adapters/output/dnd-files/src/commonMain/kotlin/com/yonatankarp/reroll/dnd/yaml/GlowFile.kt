package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

// The kinds of a spell's zone that shed light or darkness, as the rules play them.
private enum class Shade { Light, Dim, Darkness }

private val SHADES = mapOf("light" to Shade.Light, "dim" to Shade.Dim, "darkness" to Shade.Darkness)

/**
 * A spell's zone of light or darkness, as the rules play it: Bright Light `radius` feet round it and Dim Light `dim` feet
 * past that, Dim Light alone `radius` feet round it, or magical Darkness `radius` feet round it, from wherever its caster
 * stands where it `follows` it, held with Concentration or lasting minutes or until a moment. Any other zone is told
 * whole, as is every other key of one.
 */
internal fun Keys.glowing(): Part? {
    val shade = writtenText("zone")?.let(SHADES::get)
    if (shade == null) {
        leaveTheRest()
        return tellWhole("zone")
    }
    required("zone", Values.text)
    val radius = required("radius", Values.whole(least = 1))
    val dim = if (shade == Shade.Light) optional("dim", Values.whole(least = 0)) ?: 0 else 0
    val follows = optional("follows", Values.trueOrFalse) == true
    val lasts = required("duration", LASTS)
    val other = tells {
        notPlayed("damage", "perSlot", "choose", "escape", "walls", "dc", "part", "shape", "width", "wider")
        if (shade != Shade.Light) notPlayed("dim")
        notPlayedWhenTrue("bare", "ownerSees", "reveals", "decoy")
    }
    val lingers = when (lasts) {
        is Lasts.Concentration -> true
        is Lasts.Minutes, is Lasts.Until -> false
        Lasts.Instant, Lasts.Described, null -> null
    }
    if (lasts != null && lingers == null) tellAt("duration", "duration")
    val glow = radius?.let {
        when (shade) {
            Shade.Light -> Glow.Shining(it, dim)
            Shade.Dim -> Glow.Shining(0, it)
            Shade.Darkness -> Glow.Darkness(it)
        }
    }
    return glow?.takeIf { lingers != null && !other }?.let { Part.Glows(Automatic.Glows(it, follows, lingers == true)) }
}
