package com.yonatankarp.reroll.tools.architecture.tavern

import kotlin.jvm.JvmInline

/** An owner with a nested value class, its id, and a nested class it holds. */
class Tavern(val id: Id, val rooms: List<Room>) {
    @JvmInline
    value class Id(private val number: Int)

    class Room(val beds: Int)
}
