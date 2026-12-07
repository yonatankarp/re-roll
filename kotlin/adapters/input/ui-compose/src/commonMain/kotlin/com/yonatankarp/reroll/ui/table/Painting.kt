package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * The scene's painting, or the adventure's cover, filling its place and cut to it; where there is neither, a leather
 * plate with the adventure's title, as a book's cover is. Neither is read out: the page's heading names the adventure.
 */
@Composable
fun Painting(screen: PlayScreen, modifier: Modifier = Modifier) {
    val framed = modifier.clip(MaterialTheme.shapes.medium)
    when (val picture = screen.picture) {
        null -> Box(framed.testTag(PLATE).clearAndSetSemantics {}.background(Palette.leather).padding(Sizes.margin), contentAlignment = Alignment.Center) {
            Text(
                screen.adventure.title,
                style = MaterialTheme.typography.titleLarge,
                color = Palette.leatherInk,
                textAlign = TextAlign.Center,
            )
        }
        else -> Image(picture, null, framed.testTag(PAINTING).clearAndSetSemantics {}, contentScale = ContentScale.Crop)
    }
}

/** The tag the painting is found by in tests. */
const val PAINTING = "painting"

/** The tag the leather plate shown in place of a painting is found by in tests. */
const val PLATE = "plate"
