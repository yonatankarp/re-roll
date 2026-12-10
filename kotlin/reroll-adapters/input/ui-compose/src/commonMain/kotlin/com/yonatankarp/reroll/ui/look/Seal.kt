package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp

/**
 * A wax seal with the number-row [key] struck into it: the key that picks what it stands beside. With no key, as past
 * the keys there are, the seal's place is kept empty so a list's words stay in line.
 */
@Composable
fun Seal(key: String?, modifier: Modifier = Modifier) {
    if (key == null) {
        Box(modifier.size(Sizes.seal))
        return
    }
    val scheme = Palette
    val wax = Brush.radialGradient(
        0f to scheme.waxLight, WAX_MIDDLE to scheme.wax, 1f to scheme.waxDeep,
        center = Offset(SEAL_LIGHT_X, SEAL_LIGHT_Y), radius = SEAL_RADIUS,
    )
    Box(
        modifier.size(Sizes.seal).shadow(1.dp, CircleShape, ambientColor = scheme.shade, spotColor = scheme.shade).background(wax, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            key,
            style = MaterialTheme.typography.titleMedium.copy(color = scheme.accentInk, shadow = Shadow(scheme.waxDeep, Offset(0f, 1f))),
        )
    }
}

// The light falls on the wax from its upper left; the radius reaches past its far edge, so the shade gathers there.
private const val WAX_MIDDLE = 0.58f
private const val SEAL_LIGHT_X = 30f
private const val SEAL_LIGHT_Y = 24f
private const val SEAL_RADIUS = 60f
