package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.movementTrack
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The head of a fight's actions: whose turn it is, by the [acting] fighter's name, and what the player's [turn] has left,
 * each of its marks a dot, filled while it is not spent and hollow once it is, and the movement left as a bar with the
 * system's words beside it, the share a walk pointed at would spend of it ([spending]) striped at its end; each mark
 * read out with whether it is spent, and the bar as its words. [Compact], as on a phone's sheet, the movement's words
 * stand beside the name with no bar, so the actions keep their room.
 */
@Composable
fun TurnHead(acting: Combat.Fighter, turn: Combat.Turn?, compact: Boolean, modifier: Modifier = Modifier, spending: Float? = null) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("${acting.name}$TURN", Modifier.weight(1f))
            turn?.movement?.takeIf { compact }?.let { Text(it.said, style = MaterialTheme.typography.bodyMedium, color = Palette.ink) }
        }
        turn?.let { left ->
            Row(horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
                left.marks.forEach { mark -> Mark(mark) }
            }
            left.movement?.takeUnless { compact }?.let { Movement(it, spending) }
        }
    }
}

@Composable
private fun Mark(mark: Combat.Turn.Mark) {
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = if (mark.spent) "${mark.said}, $SPENT" else mark.said },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dot = Modifier.size(Battle.turnMark)
        Box(if (mark.spent) dot.border(Battle.markLine, Palette.muted, CircleShape) else dot.background(Palette.edge, CircleShape))
        Text(mark.said, style = MaterialTheme.typography.bodyMedium, color = if (mark.spent) Palette.muted else Palette.ink)
    }
}

// The walk's share is striped at the end of what is left, the solid part what the walk would leave.
@Composable
private fun Movement(movement: Combat.Turn.Movement, spending: Float?) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = movement.said },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(Battle.movementBar).background(Palette.movementTrack, CircleShape)) {
            val kept = (movement.share - (spending ?: 0f)).coerceAtLeast(0f)
            // The movement is the player's own to spend: gold leaf.
            val edge = Palette.edge
            Box(Modifier.fillMaxWidth(kept).fillMaxHeight().background(edge, CircleShape))
            if (spending != null) {
                Canvas(Modifier.matchParentSize().testTag(SPENDING)) {
                    val gap = Battle.movementHatch.toPx()
                    val line = Battle.markLine.toPx()
                    clipRect(size.width * kept, 0f, size.width * movement.share, size.height) {
                        var along = 0f
                        while (along < size.width + size.height) {
                            drawLine(edge, Offset(along, 0f), Offset(along - size.height, size.height), line)
                            along += gap
                        }
                    }
                }
            }
        }
        Text(movement.said, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
    }
}

/** What follows the acting fighter's name in the head of a fight's actions. */
const val TURN = "'s turn"

/** The tag the stripes of the movement a walk would spend are found by in tests. */
const val SPENDING = "spending"

/** What a mark of the turn that is spent is read out with. */
const val SPENT = "spent"
