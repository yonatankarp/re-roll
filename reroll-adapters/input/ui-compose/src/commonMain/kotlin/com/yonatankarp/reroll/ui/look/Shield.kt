package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A figure of a sheet printed on a heater shield, as an ability is: vellum inside a rim of tooled leather, its sides
 * straight and then curving to a point at its foot, lifted off the page, holding its [label] above its [value], large,
 * and its [note] below, clear of the point. Read out as one.
 */
@Composable
fun Shield(label: String, value: String, note: String?, modifier: Modifier = Modifier) {
    val scheme = Palette
    Column(
        modifier.semantics(mergeDescendants = true) {}.testTag(SHIELD)
            // Its own shade, the shield's shape let down by its lift: the platform's shadow of a drawn shape falls as a box.
            .drawBehind { translate(top = Sizes.lift.toPx()) { drawOutline(Heater.createOutline(size, layoutDirection, this), scheme.shade) } }
            .background(Brush.verticalGradient(listOf(scheme.vellum, scheme.panel)), Heater)
            .border(Sizes.rule, scheme.leather, Heater)
            .padding(start = Sizes.line, end = Sizes.line, top = Sizes.near, bottom = POINT),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        Text(value, maxLines = 1, style = MaterialTheme.typography.headlineMedium, color = scheme.ink, textAlign = TextAlign.Center)
        note?.let { Text(it, maxLines = 1, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    }
}

/** A heater shield: a flat top, straight sides down to [SIDES] of its height, then two curves meeting in its point. */
private val Heater = GenericShape { size, _ ->
    val shoulder = size.height * SIDES
    lineTo(size.width, 0f)
    lineTo(size.width, shoulder)
    quadraticTo(size.width, size.height * BELLY, size.width / 2, size.height)
    quadraticTo(0f, size.height * BELLY, 0f, shoulder)
    close()
}

/** How far down a shield's sides run straight, and where its curves bend toward the point, as shares of its height. */
private const val SIDES = 0.55f
private const val BELLY = 0.88f

/** The room under a shield's words for its point. */
private val POINT = 22.dp

/** What a shield is found by, for tests. */
internal const val SHIELD = "shield"
