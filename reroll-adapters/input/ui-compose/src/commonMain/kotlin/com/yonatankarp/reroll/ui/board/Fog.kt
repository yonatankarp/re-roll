package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import kotlin.math.roundToInt

/**
 * This board's fog as a picture one pixel a square: clear where the party sees, sepia where it saw once, parchment where
 * it never saw; none where the board has no fog.
 */
internal fun Combat.Board.fogPicture(): ImageBitmap? {
    fog ?: return null
    val picture = ImageBitmap(columns, rows)
    val canvas = Canvas(picture)
    val paint = Paint()
    for (y in 0 until rows) {
        for (x in 0 until columns) {
            paint.color = when (sightOf(Combat.Square(x, y))) {
                // A new picture is clear throughout.
                Sight.Clear -> continue
                Sight.Remembered -> Battle.remembered
                Sight.Hidden -> Battle.unseen(x, y)
            }
            canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
        }
    }
    return picture
}

/** [fog], a picture one pixel a square, stretched over the board as [view] places it; its smoothing feathers the fog's edge across a square. */
internal fun DrawScope.drawFog(fog: ImageBitmap, view: Framing.View) {
    drawImage(
        fog,
        dstOffset = IntOffset(view.offset.x.roundToInt(), view.offset.y.roundToInt()),
        dstSize = IntSize((view.side * fog.width).roundToInt(), (view.side * fog.height).roundToInt()),
    )
}
