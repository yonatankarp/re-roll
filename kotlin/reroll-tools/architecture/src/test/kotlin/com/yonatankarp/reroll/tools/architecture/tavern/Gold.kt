package com.yonatankarp.reroll.tools.architecture.tavern

class Gold(val weight: Int) : Coin, Comparable<Gold> {
    override fun compareTo(other: Gold): Int = weight.compareTo(other.weight)
}
