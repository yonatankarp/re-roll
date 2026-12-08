package com.yonatankarp.reroll.dnd.system

/** What a successful saving throw leaves of the damage a failure would take: none of it, or half of it. */
internal enum class SavedDamage {
    None {
        override fun kept(rolled: Int): Int = 0

        override fun keptOnAverage(average: Double): Double = 0.0
    },
    Half {
        override fun kept(rolled: Int): Int = rolled / 2

        override fun keptOnAverage(average: Double): Double = average / 2
    },
    ;

    /** What is left of [rolled] damage, a half rounded down. */
    abstract fun kept(rolled: Int): Int

    /** What is left, on average, of [average] damage taken. */
    abstract fun keptOnAverage(average: Double): Double
}
