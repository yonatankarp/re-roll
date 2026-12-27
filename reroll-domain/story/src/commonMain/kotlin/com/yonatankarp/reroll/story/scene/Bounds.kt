package com.yonatankarp.reroll.story.scene

/** The values a condition lets through: from a least, up to a most, or both. Each end is let through too. */
sealed interface Bounds {
    fun allows(value: Int): Boolean

    class AtLeast(private val least: Int) : Bounds {
        override fun allows(value: Int): Boolean = value >= least
    }

    class AtMost(private val most: Int) : Bounds {
        override fun allows(value: Int): Boolean = value <= most
    }

    class Between(private val least: Int, private val most: Int) : Bounds {
        override fun allows(value: Int): Boolean = value >= least && value <= most
    }
}
