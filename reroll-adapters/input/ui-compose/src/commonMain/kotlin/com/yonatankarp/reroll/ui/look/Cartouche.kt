package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A figure of a sheet printed as a cartouche: a shape of vellum with its corners clipped, inside a rim of tooled
 * leather, lifted off the page, holding its [label] above its [value], large, and its [note] below. Read out as one.
 */
@Composable
fun Cartouche(label: String, value: String, note: String?, modifier: Modifier = Modifier) {
    val scheme = Palette
    Column(
        modifier.semantics(mergeDescendants = true) {}
            .shadow(Sizes.lift, Clipped, ambientColor = scheme.shade, spotColor = scheme.shade)
            .background(Brush.verticalGradient(listOf(scheme.vellum, scheme.panel)), Clipped)
            .border(Sizes.rule, scheme.leather, Clipped)
            .padding(horizontal = Sizes.near, vertical = Sizes.apart),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = scheme.ink, textAlign = TextAlign.Center)
        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    }
}

/** A cartouche's shape, its corners clipped. */
private val Clipped = CutCornerShape(10.dp)
