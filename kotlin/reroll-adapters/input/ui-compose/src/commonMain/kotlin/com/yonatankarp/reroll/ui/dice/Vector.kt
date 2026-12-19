package com.yonatankarp.reroll.ui.dice

import kotlin.math.sqrt

/** A point or a direction in the die's space: [x] to the right, [y] up, and [z] towards whoever looks at it. */
internal data class Vector(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vector) = Vector(x + other.x, y + other.y, z + other.z)

    operator fun times(by: Float) = Vector(x * by, y * by, z * by)

    infix fun dot(other: Vector): Float = x * other.x + y * other.y + z * other.z

    infix fun cross(other: Vector) = Vector(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)

    val length: Float get() = sqrt(this dot this)

    /** This direction, a step long. */
    val unit: Vector get() = this * (1 / length)

    companion object {
        /** Towards whoever looks at the die. */
        val TOWARDS = Vector(0f, 0f, 1f)
    }
}
