package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontStyle
import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing

// A pin's place is a percentage of the map's width and height.
private const val PERCENT = 100

// The shape a map is drawn in until its picture is read.
private const val UNREAD_RATIO = 1.5f

/**
 * The adventure's [map] in the journal: its [picture] with a pin a fingertip across at the place of each scene, a solid
 * mark where the party has been and a hollow ring where it has not, the [pinned] one ringed in gold; under it what the
 * pinned pin tells, the scene's title and that the party has been there, or only that it has not, so a place not yet
 * come to gives nothing of the story away; then what each mark means. A pin is pressed, tapped or taken by the keyboard
 * to [onPin].
 */
@Composable
internal fun MapPins(map: AdventureMap, picture: ImageBitmap?, pinned: AdventureMap.Pin?, onPin: (Scene.Id) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        val ratio = picture?.let { it.width.toFloat() / it.height } ?: UNREAD_RATIO
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(ratio).background(Palette.vellum).testTag(MAP_CHART)) {
            picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
            map.pins.forEachIndexed { at, pin ->
                MapPin(
                    pin,
                    at + 1,
                    pin == pinned,
                    Modifier.offset(maxWidth * pin.x / PERCENT - Sizes.fingertip / 2, maxHeight * pin.y / PERCENT - Sizes.fingertip / 2),
                    onPin,
                )
            }
        }
        Pinned(pinned)
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalAlignment = Alignment.CenterVertically) {
            Key(visited = true)
            Key(visited = false)
        }
    }
}

/** What the [pinned] pin tells: the scene's title and that the party has been there, or only that it has not. */
@Composable
private fun Pinned(pinned: AdventureMap.Pin?) {
    Column(Modifier.fillMaxWidth()) {
        when {
            pinned == null -> Text(CHOOSE_A_PIN, color = Palette.muted, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
            pinned.visited -> {
                Text(pinned.title, style = MaterialTheme.typography.titleSmall, color = Palette.ink)
                Text(BEEN_HERE, style = MaterialTheme.typography.bodyMedium, color = Palette.muted)
            }
            else -> Text(NOT_YET_VISITED, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
        }
    }
}

/** A mark of the map's key and the words for it. */
@Composable
private fun Key(visited: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
        Mark(visited, chosen = false)
        Text(if (visited) VISITED else NOT_YET_VISITED, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
    }
}

/**
 * The pin numbered [number] on the map, a fingertip across, read out by its title where the party has been there and by
 * its number where it has not.
 */
@Composable
private fun MapPin(pin: AdventureMap.Pin, number: Int, chosen: Boolean, modifier: Modifier, onPin: (Scene.Id) -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    Box(
        modifier.size(Sizes.fingertip).focusRing(focused, CircleShape, Palette.focus)
            .clickable(presses, null, role = Role.Button) { onPin(pin.scene) }
            .clearAndSetSemantics {
                contentDescription = spokenAs(pin, number)
                selected = chosen
            },
        contentAlignment = Alignment.Center,
    ) {
        Mark(pin.visited, chosen)
    }
}

/**
 * What the pin numbered [number] is read out as: its title where the party has been there, its number where it has not,
 * so a place not yet come to is never named.
 */
internal fun spokenAs(pin: AdventureMap.Pin, number: Int): String =
    if (pin.visited) "${pin.title}, $VISITED" else "Place $number, $NOT_YET_VISITED"

/** A solid mark where the party has been, a hollow ring where it has not; ringed in gold when [chosen]. */
@Composable
private fun Mark(visited: Boolean, chosen: Boolean) {
    Box(
        Modifier.size(Sizes.coin)
            .then(if (chosen) Modifier.border(Sizes.rule, Palette.gold, CircleShape) else Modifier)
            .padding(Sizes.rule)
            .background(if (visited) Palette.ink else Palette.parchment, CircleShape)
            .border(Sizes.rule, Palette.ink, CircleShape),
    )
}

/** The tag of the map's chart, its picture with the pins on it. */
internal const val MAP_CHART = "map-chart"

/** What the map says before a pin is chosen. */
internal const val CHOOSE_A_PIN = "Choose a pin to see the place."

/** What a pin of a scene the party has been to tells under its title. */
internal const val BEEN_HERE = "You have been here."

/** A pin of a scene the party has been to, in the map's key and read out. */
internal const val VISITED = "Visited"

/** What a pin of a scene the party has not been to tells, in place of its title. */
internal const val NOT_YET_VISITED = "Not yet visited"
