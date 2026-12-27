package com.yonatankarp.reroll.ui.dice

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.yonatankarp.reroll.ui.look.Dice
import kotlin.math.pow

/**
 * A die of [shape], a d20 unless another is given, drawn as a solid on a canvas, [thrown] of the way from its throw (0) to rest (1), where it shows [face]: its
 * faces turned towards the eye drawn back to front, each lit by how squarely it meets the light, the numbers on those
 * turned well towards the eye written upright on them, larger and stronger the more squarely they face it, the face it
 * rests on showing [written] in place of its own number. Coloured as [body] says.
 */
@Composable
internal fun Die(face: Int, thrown: Float, body: Dice.Body, modifier: Modifier = Modifier, shape: DieShape = DieShape.D20, written: Int = face) {
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography.titleLarge
    Canvas(modifier) {
        val turn = shape.tumbling(face, thrown)
        val scale = size.minDimension / 2 / shape.radius
        val middle = center

        // Drawn upright on the screen: the die's up is the screen's up.
        fun onScreen(point: Vector) = Offset(middle.x + point.x * scale, middle.y - point.y * scale)
        val seen = shape.faces.map { it to turn.of(it.normal) }.filter { (_, facing) -> facing.z > 0f }.sortedBy { (_, facing) -> facing.z }
        seen.forEach { (shown, facing) ->
            val corners = shown.corners.map { onScreen(turn.of(shape.corners[it])) }
            val outline = Path().apply {
                moveTo(corners[0].x, corners[0].y)
                corners.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(outline, lerp(body.shade, body.light, (facing dot LIGHT).coerceIn(0f, 1f)))
            drawPath(outline, body.edge, style = Stroke(size.minDimension * Dice.EDGE_SHARE))
            if (facing.z >= Dice.NUMBER_FROM) {
                // The face shown reads large; its neighbours, turned away, fall off fast.
                val squarely = facing.z.pow(Dice.NUMBER_FALL)
                val text = measurer.measure(
                    "${if (shown.number == face) written else shown.number}",
                    type.copy(color = body.numbers.copy(alpha = squarely), fontSize = (size.minDimension * Dice.NUMBER_SHARE * squarely).toSp()),
                )
                drawText(text, topLeft = onScreen(turn.of(shown.middle)) - Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }
    }
}

/** Where the light falls from: above, to the left and in front. */
private val LIGHT = Vector(-0.35f, 0.5f, 0.8f).unit
