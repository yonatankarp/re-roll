package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/**
 * A person, as a medallion: a sunk disc in a brass rim, with the first letter of their [name] in it until portraits
 * exist, in the [letter] style's face, sized to the disc and not to the player's text size, so it never outgrows it.
 * It is not read out: the name beside it is.
 */
@Composable
fun Medallion(name: String, size: Dp, modifier: Modifier = Modifier, letter: TextStyle = MaterialTheme.typography.titleMedium) {
    val scheme = Palette
    Box(
        modifier.size(size).clearAndSetSemantics {}
            .border(Sizes.line, scheme.brassDeep, CircleShape)
            .padding(Sizes.line)
            .border(Sizes.rule, scheme.brass, CircleShape)
            .background(Brush.radialGradient(listOf(scheme.pageCentre, scheme.band)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val sized = with(LocalDensity.current) { (size * LETTER_SHARE).toSp() }
        Text(name.take(1), style = letter.copy(fontSize = sized, lineHeight = sized))
    }
}

/** How tall a medallion's letter is, of the medallion. */
private const val LETTER_SHARE = 0.5f
