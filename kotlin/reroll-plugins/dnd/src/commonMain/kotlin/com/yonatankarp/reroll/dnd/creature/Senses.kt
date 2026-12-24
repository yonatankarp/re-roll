package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.grid.ground.Light

/**
 * How far a creature sees without light, in feet, each 0 when it has none: [darkvision] sees Darkness as Dim Light,
 * [blindsight] sees whatever its range holds, light or none, Blinded or not, and [truesight] sees in Darkness and sees
 * the Invisible.
 */
data class Senses(val darkvision: Int, val blindsight: Int, val truesight: Int) {
    init {
        require(darkvision >= 0 && blindsight >= 0 && truesight >= 0) { "A sense reaches no less than 0 feet" }
    }

    /** Whether a creature with these senses sees a square [feet] away that has [light] on it. */
    fun sees(feet: Int, light: Light): Boolean = seenAs(feet, light) != null

    /**
     * The light a creature with these senses sees a square [feet] away in, that has [light] on it, or null when it
     * doesn't see the square: as Bright within Blindsight, and Darkness as Bright within Truesight, which sees in it;
     * otherwise a step brighter within Darkvision, Dim Light as Bright and Darkness as Dim.
     */
    fun seenAs(feet: Int, light: Light): Light? = when {
        light == Light.Bright || blindsight.reaches(feet) -> Light.Bright
        light == Light.Dark && truesight.reaches(feet) -> Light.Bright
        darkvision.reaches(feet) -> if (light == Light.Dim) Light.Bright else Light.Dim
        light == Light.Dim -> Light.Dim
        else -> null
    }

    /** The light a creature with these senses sees a square [feet] away in that magical Darkness falls on: as [seenAs] Darkness without Darkvision. */
    fun seenInMagicalDarkness(feet: Int): Light? = copy(darkvision = 0).seenAs(feet, Light.Dark)

    /** Whether Blindsight reaches [feet] away, where a Blinded creature still sees. */
    fun blindsightReaches(feet: Int): Boolean = blindsight.reaches(feet)

    /** Whether Blindsight or Truesight reaches an Invisible creature [feet] away. */
    fun seesInvisibleAt(feet: Int): Boolean = blindsight.reaches(feet) || truesight.reaches(feet)

    companion object {
        /** No sense beyond plain sight. */
        val NONE = Senses(0, 0, 0)
    }
}

private fun Int.reaches(feet: Int) = this > 0 && feet <= this
