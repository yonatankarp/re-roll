package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

/**
 * A slider of the book under its [label], what it stands at printed beside the label ([printed]) and read out ([said]):
 * a flat track filled in the accent up to the thumb and in the track of what is off past it, the thumb ringed in the
 * panel's colour, and what stands at its [low] and [high] ends. It slides over [range] in [steps] marked steps between
 * its ends, or freely with none; the arrow keys move it [keyStep] at a time. Each move is sent up ([onChange]); where it
 * stands is [value], however that came to change. With the keyboard's focus the thumb wears the ring.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    keyStep: Float,
    printed: String,
    said: String,
    onChange: (Float) -> Unit,
    low: @Composable () -> Unit,
    high: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
) {
    val scheme = Palette
    val sliding = remember { MutableInteractionSource() }
    val focused by sliding.collectIsFocusedAsState()
    val state = remember(steps, range) { SliderState(value, steps, range) }
    // The slider stands where it is told, however that came to change.
    SideEffect { state.value = value }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            Text(printed, style = MaterialTheme.typography.bodyMedium, color = scheme.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            low()
            Slider(
                state = state,
                onValueChange = onChange,
                modifier = Modifier.weight(1f).height(Sizes.fingertip)
                    .onPreviewKeyEvent { event ->
                        val step = when (event.key) {
                            Key.DirectionRight, Key.DirectionUp -> keyStep
                            Key.DirectionLeft, Key.DirectionDown -> -keyStep
                            else -> 0f
                        }
                        if (step != 0f && event.type == KeyEventType.KeyDown) onChange((value + step).coerceIn(range))
                        step != 0f
                    }
                    .semantics {
                        contentDescription = label
                        stateDescription = said
                    },
                interactionSource = sliding,
                thumb = { _: SliderState ->
                    Box(
                        Modifier.size(THUMB).focusRing(focused, CircleShape, scheme.focus)
                            .background(scheme.accent, CircleShape).border(Sizes.rule, scheme.panel, CircleShape),
                    )
                },
                track = { state: SliderState ->
                    val share = (state.value - range.start) / (range.endInclusive - range.start)
                    val filled = scheme.accent
                    val empty = scheme.trackOff
                    Box(
                        Modifier.fillMaxWidth().height(TRACK).drawBehind {
                            val round = CornerRadius(size.height / 2)
                            drawRoundRect(empty, cornerRadius = round)
                            drawRoundRect(filled, size = Size(size.width * share, size.height), cornerRadius = round)
                        },
                    )
                },
            )
            high()
        }
    }
}

/** The thumb, as drawn; it is touched over a fingertip. */
private val THUMB = 24.dp

/** The track's thickness. */
private val TRACK = 4.dp
