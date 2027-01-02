package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** One of the three things a failed save that outlines a creature does, each while its caster keeps Concentration. */
internal sealed interface Outlining : Failure {
    /** Attack rolls against it have Advantage. */
    data object OpensToAttacks : Outlining

    /** It can't benefit from being Invisible. */
    data object Shows : Outlining

    /** It sheds [glow]. */
    data class Sheds(val glow: Glow.Shining) : Outlining
}

/** Whether these are all a failed save that outlines does: the three of them, each once, and nothing else. */
internal fun List<Failure>.outline(): Glow.Shining? =
    takeIf { it.size == 3 && Outlining.OpensToAttacks in it && Outlining.Shows in it }?.filterIsInstance<Outlining.Sheds>()?.singleOrNull()?.glow

/** Attack rolls against the creature have Advantage (`advantage`, `on: attacksAgainst`); any other Advantage is told. */
internal fun Keys.opened(): ((Lasts) -> Failure?)? {
    val on = required("on", Values.oneOf(mapOf("attacksAgainst" to Unit), setOf("attacks", "saves", "checks")))
    val other = tells {
        notPlayed(*KnownKeys.advantage)
        notPlayedWhenTrue(*KnownKeys.advantageWhenTrue)
    }
    return if (on != null && !other) whileConcentrating(Outlining.OpensToAttacks) else null
}

/** The creature can't benefit from being Invisible (`outlined`). */
internal fun Keys.shown(): ((Lasts) -> Failure?)? = whileConcentrating(Outlining.Shows)

/** The creature sheds light (`sheds`): `dim` light so many `feet` round it. Bright light is told. */
internal fun Keys.shedding(): ((Lasts) -> Failure?)? {
    val dim = required("light", Values.oneOf(mapOf("dim" to Unit), setOf("bright")))
    val feet = required("feet", Values.whole(least = 1))
    val other = tells { notPlayed("dimFeet", "sunlight") }
    return if (dim != null && feet != null && !other) whileConcentrating(Outlining.Sheds(Glow.Shining(0, feet))) else null
}

private fun whileConcentrating(does: Outlining): (Lasts) -> Failure? = { lasts -> does.takeIf { lasts is Lasts.Concentration } }
