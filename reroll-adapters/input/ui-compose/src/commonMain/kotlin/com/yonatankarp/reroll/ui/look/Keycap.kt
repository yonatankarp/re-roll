package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription

/** A key as a keycap, a small slip of vellum: a [glyph] drawn on it, or else its [name]. It is not read out. */
@Composable
fun Keycap(glyph: Glyph? = null, name: String? = null, modifier: Modifier = Modifier) {
    val scheme = Palette
    val shape = MaterialTheme.shapes.small
    Box(
        modifier.clearAndSetSemantics {}
            .defaultMinSize(Sizes.keycap, Sizes.keycap)
            .background(Brush.verticalGradient(listOf(scheme.vellum, scheme.panel)), shape)
            .border(Sizes.line, scheme.edge, shape)
            .padding(horizontal = Sizes.near / 2),
        contentAlignment = Alignment.Center,
    ) {
        glyph?.let { Icon(it.vector, null, Modifier.size(Sizes.keyGlyph), tint = scheme.muted) }
        name?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/**
 * How the keys move between [moving] tiles or rows and what Return does to the one with the focus, [returning]:
 * "[←][→] move [↵] choose". A screen reader is told it in words, [said].
 */
@Composable
fun KeyHint(moving: List<Glyph>, returning: String, said: String, modifier: Modifier = Modifier) {
    // Phones and tablets name no key. The room the hint would take stays, so what stands beside it does not move.
    if (LocalKeyNames.current == null) {
        Spacer(modifier)
        return
    }
    Row(
        modifier.clearAndSetSemantics { contentDescription = said },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2)) { moving.forEach { Keycap(it) } }
        Text("move", style = MaterialTheme.typography.bodyMedium)
        Keycap(Glyph.Return)
        Text(returning, style = MaterialTheme.typography.bodyMedium)
    }
}
