package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

/**
 * Numbers changed in small steps, such as ability scores: the title and the word under it, then each number on a
 * hairline, its label and note, its minus, its value and its plus, round buttons a fingertip across, the one pressed
 * giving its answer ([onPick]). With the keyboard on a row, the left and right arrows lower and raise its number and
 * the up and down arrows move between the rows. A sign with no answer, at the end of the number's range, is drawn in a
 * dashed ring and read out as not pressable, and keeps the focus it has, so a keyboard player who reaches the end is
 * not thrown off the row.
 */
@Composable
internal fun StepperRows(steppers: Creation.Steppers, onPick: (Option.Id) -> Unit) {
    Column(Modifier.fillMaxWidth().movedByArrows(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        GroupHead(steppers.title)
        Text(steppers.note, style = MaterialTheme.typography.bodyMedium)
        steppers.rows.forEach { row ->
            HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
            Row(
                Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
                    val sign = when (event.key) {
                        Key.DirectionLeft -> row.minus
                        Key.DirectionRight -> row.plus
                        else -> return@onPreviewKeyEvent false
                    }
                    // Held at the end of the range, the arrow stays on the row rather than walking off it.
                    if (event.type == KeyEventType.KeyDown) sign?.let(onPick)
                    true
                },
                horizontalArrangement = Arrangement.spacedBy(Sizes.near),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(row.label, style = MaterialTheme.typography.titleMedium)
                    row.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                Sign(Glyph.Minus, "$LOWER ${row.label}", row.minus, onPick)
                Text(
                    row.value, Modifier.widthIn(min = Sizes.stepperNumber),
                    style = MaterialTheme.typography.headlineMedium, color = Palette.ink, textAlign = TextAlign.Center,
                )
                Sign(Glyph.Plus, "$RAISE ${row.label}", row.plus, onPick)
            }
        }
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}

/**
 * A stepper's sign, a round button a fingertip across with its [glyph], read out as [description], giving [answer]
 * when pressed; with none, its ring is dashed and it is read out as not pressable.
 */
@Composable
private fun Sign(glyph: Glyph, description: String, answer: Option.Id?, onPick: (Option.Id) -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val focused by presses.collectIsFocusedAsState()
    val ring = Palette.edge
    val enabled = answer != null
    val press = {
        answer?.let(onPick)
        Unit
    }
    Box(
        Modifier.focusRing(focused, CircleShape, Palette.focus).size(Sizes.fingertip)
            .background(if (pressed && enabled) Palette.wash else Color.Transparent, CircleShape)
            .then(
                if (enabled) {
                    Modifier.border(Sizes.control, ring, CircleShape)
                } else {
                    Modifier.drawBehind {
                        val dashes = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx()))
                        val width = Sizes.control.toPx()
                        drawCircle(ring, radius = (size.minDimension - width) / 2, style = Stroke(width, pathEffect = dashes))
                    }
                },
            )
            .clickable(presses, indication = null, onClick = press)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
                onClick {
                    press()
                    enabled
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = if (enabled) Palette.ink else Palette.muted)
    }
}

/** The length of a dash, and of the gap after it, in the ring of a sign that cannot be pressed. */
private val DASH = Sizes.capGap

/** How the button that lowers a number is read out, before the number's label. */
internal const val LOWER = "Lower"

/** How the button that raises a number is read out, before the number's label. */
internal const val RAISE = "Raise"
