package com.yonatankarp.reroll.ui.moment

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.look.LocalStill
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A moment drawn above the choices, such as treasure found: its title, with its icon beside it, its lines one under
 * the other, and its footer under a rule. It is news, so a screen reader reads it out as it comes. It comes in each
 * time what it says changes: it rises into place as it fades in, its lines follow one by one, and a glint sweeps across
 * it once. Where the system asks for less motion ([LocalStill]), it is whole from the first frame, with no glint.
 */
@Composable
fun MomentCard(card: Card, modifier: Modifier = Modifier) {
    val whole = arrivalOf(card)
    val still = LocalStill.current
    val clock = remember(card) { Animatable(if (still) whole.toFloat() else 0f) }
    LaunchedEffect(card) { clock.animateTo(whole.toFloat(), tween(whole, easing = LinearEasing)) }
    val shape = MaterialTheme.shapes.medium
    val glow = Palette.glow
    val rise = with(LocalDensity.current) { Sizes.rise.toPx() }
    Surface(
        modifier.fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .graphicsLayer {
                val came = CARD_RISE.at(clock.value)
                alpha = came
                translationY = (1 - came) * rise
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                val swept = GLINT.at(clock.value)
                if (swept > 0f && swept < 1f) {
                    val from = size.width * (2 * swept - 1)
                    drawRect(
                        Brush.linearGradient(
                            0.35f to Color.Transparent, 0.5f to glow, 0.65f to Color.Transparent,
                            start = Offset(from, 0f), end = Offset(from + size.width, 0f),
                        ),
                    )
                }
            },
        shape = shape,
        color = Palette.panel,
        border = BorderStroke(Sizes.line, Palette.edge),
        shadowElevation = Sizes.cardLift,
    ) {
        Column {
            HorizontalDivider(thickness = Sizes.ring, color = Palette.accent)
            Column(Modifier.padding(Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
                    card.icon?.let { icon ->
                        when (icon) {
                            Card.Icon.Coin -> Coin()
                        }
                    }
                    Text(card.title, style = MaterialTheme.typography.headlineMedium)
                }
                card.lines.forEachIndexed { place, line ->
                    if (place > 0) HorizontalDivider(thickness = Sizes.line, color = Palette.gold)
                    Text(
                        line,
                        Modifier.graphicsLayer {
                            val came = lineArrival(place).at(clock.value)
                            alpha = came
                            translationY = (1 - came) * rise
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                card.footer?.let {
                    HorizontalDivider(thickness = Sizes.rule, color = Palette.gold)
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** A part of the card's coming in: it starts [delay] milliseconds after the card does and takes [length]. */
private data class Arrival(val delay: Int, val length: Int) {
    /** How far this part has come in, eased, from nothing to whole (1), [time] milliseconds after the card began to. */
    fun at(time: Float): Float = FastOutSlowInEasing.transform(((time - delay) / length).coerceIn(0f, 1f))

    val end: Int get() = delay + length
}

/** The card rising into place as it fades in. */
private val CARD_RISE = Arrival(0, 450)

/** The glint sweeping across the card once it has begun to rise. */
private val GLINT = Arrival(300, 900)

/** The card's line at [place] rising into place, each a little after the one above it. */
private fun lineArrival(place: Int) = Arrival(250 + place * 140, 350)

/** How long [card] takes to come in wholly, its last line and its glint included, in milliseconds. */
private fun arrivalOf(card: Card): Int = maxOf(CARD_RISE.end, GLINT.end, lineArrival(card.lines.size - 1).end)
