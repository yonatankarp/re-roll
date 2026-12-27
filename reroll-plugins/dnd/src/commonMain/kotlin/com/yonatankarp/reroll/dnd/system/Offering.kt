package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * An option a decision offers, with [what] taking it does: the option is made from what it does, so whoever words or
 * answers it reads the two together, never by their place in a list.
 */
data class Offering<out T>(val what: T, val option: Option)
