package com.yonatankarp.reroll.ui.dice

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

/** A turn of the die about its middle, as the three directions its own right, up and towards are turned to. */
internal class Turn private constructor(private val right: Vector, private val up: Vector, private val towards: Vector) {
    /** Where [point] of the die comes to under this turn. */
    fun of(point: Vector): Vector = right * point.x + up * point.y + towards * point.z

    /** [other] first, then this. */
    operator fun times(other: Turn) = Turn(of(other.right), of(other.up), of(other.towards))

    companion object {
        /** No turn at all. */
        val NONE = Turn(Vector(1f, 0f, 0f), Vector(0f, 1f, 0f), Vector.TOWARDS)

        /** A turn of [angle] radians about [axis], right-handed. */
        fun about(axis: Vector, angle: Float): Turn {
            val (x, y, z) = axis.unit
            val c = cos(angle)
            val s = sin(angle)
            val t = 1 - c
            return Turn(
                Vector(t * x * x + c, t * x * y + s * z, t * x * z - s * y),
                Vector(t * x * y - s * z, t * y * y + c, t * y * z + s * x),
                Vector(t * x * z + s * y, t * y * z - s * x, t * z * z + c),
            )
        }

        /** The shortest turn that brings the direction [from] round to [to]. */
        fun bringing(from: Vector, to: Vector): Turn {
            val a = from.unit
            val b = to.unit
            val axis = a cross b
            val cosine = (a dot b).coerceIn(-1f, 1f)
            return when {
                axis.length > ALIGNED -> about(axis, acos(cosine))
                cosine > 0 -> NONE
                // Turned right round, about any line across it.
                else -> about(if (abs(a.x) < HALF) Vector(1f, 0f, 0f) cross a else Vector(0f, 1f, 0f) cross a, acos(cosine))
            }
        }

        /** How near two directions lie before they are taken as one line. */
        private const val ALIGNED = 1e-5f

        private const val HALF = 0.5f
    }
}
