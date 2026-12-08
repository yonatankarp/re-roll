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
    fun sees(feet: Int, light: Light): Boolean = when (light) {
        Light.Bright, Light.Dim -> true
        Light.Dark -> blindsight.reaches(feet) || truesight.reaches(feet) || darkvision.reaches(feet)
    }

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
