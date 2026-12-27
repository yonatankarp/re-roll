package com.yonatankarp.reroll.tools.architecture.tavern

/** A sealed hierarchy: the weather outside the tavern. */
sealed interface Weather {
    object Clear : Weather

    class Rain(val inches: Int) : Weather
}
