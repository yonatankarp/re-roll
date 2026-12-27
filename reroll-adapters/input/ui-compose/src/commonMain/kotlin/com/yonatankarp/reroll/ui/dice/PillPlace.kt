package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/**
 * Where the dice's [pill] stands in a [frame]: the place nearest [first], on a grid [step] apart, inside the frame,
 * that covers none of what it must never cover ([never], such as the zoom buttons and the dice) nor what it had rather
 * not ([rather], such as the tokens); else the nearest that covers nothing it must never cover; else [first].
 */
internal fun pillAt(frame: Size, pill: Size, first: Offset, never: List<Rect>, rather: List<Rect>, step: Float): Offset {
    val places = placesIn(frame, pill, first, step)
    fun clearOf(covered: List<Rect>) = places.firstOrNull { at -> covered.none(Rect(at, pill)::overlaps) }
    return clearOf(never + rather) ?: clearOf(never) ?: first
}

/** The places a [pill] can stand inside a [frame], [step] apart along [first]'s rows and columns, the nearest it first. */
private fun placesIn(frame: Size, pill: Size, first: Offset, step: Float): List<Offset> {
    val across = (frame.width - pill.width).coerceAtLeast(0f)
    val down = (frame.height - pill.height).coerceAtLeast(0f)
    val xs = along(first.x.coerceIn(0f, across), across, step)
    val ys = along(first.y.coerceIn(0f, down), down, step)
    return ys.flatMap { y -> xs.map { x -> Offset(x, y) } }.sortedBy { (it - first).getDistanceSquared() }
}

/** The points from 0 to [end], [step] apart from [from] each way, [from] among them. */
private fun along(from: Float, end: Float, step: Float): List<Float> =
    generateSequence(from) { it - step }.takeWhile { it >= 0f }.toList() + generateSequence(from + step) { it + step }.takeWhile { it <= end }
