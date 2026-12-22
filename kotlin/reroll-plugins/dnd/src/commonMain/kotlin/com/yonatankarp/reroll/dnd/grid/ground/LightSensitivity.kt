package com.yonatankarp.reroll.dnd.grid.ground

/**
 * Disadvantage on the [rolls] a creature makes while it is in the [light] that harms it, as Sunlight Sensitivity gives
 * on attack rolls and ability checks while in sunlight.
 */
data class LightSensitivity(val light: Harmful, val rolls: Set<Roll>) {
    /** The light that hampers it: sunlight only, or any Bright Light. */
    enum class Harmful { Sunlight, Bright }

    /** A kind of roll it can hamper. */
    enum class Roll { Attacks, Saves, Checks }

    /** Whether it hampers [roll] made on a square in [light], in sunlight ([sunlit]) or not. */
    fun hampers(roll: Roll, light: Light, sunlit: Boolean): Boolean = roll in rolls && when (this.light) {
        Harmful.Sunlight -> sunlit
        Harmful.Bright -> light == Light.Bright
    }
}
